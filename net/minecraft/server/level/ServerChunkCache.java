package net.minecraft.server.level;

import com.google.common.annotations.VisibleForTesting;
import com.mojang.datafixers.DataFixer;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.util.FileUtil;
import net.minecraft.util.Util;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.LocalMobCapCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.storage.ChunkScanAccess;
import net.minecraft.world.level.entity.ChunkStatusUpdateListener;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.slf4j.Logger;

public class ServerChunkCache extends ChunkSource {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final DistanceManager distanceManager;
  
  private final ServerLevel level;
  
  private final Thread mainThread;
  
  private final ThreadedLevelLightEngine lightEngine;
  
  private final MainThreadExecutor mainThreadProcessor;
  
  public final ChunkMap chunkMap;
  
  private final SavedDataStorage savedDataStorage;
  
  private final TicketStorage ticketStorage;
  
  private long lastInhabitedUpdate;
  
  private boolean spawnEnemies = true;
  
  private static final int CACHE_SIZE = 4;
  
  private final long[] lastChunkPos = new long[4];
  
  private final ChunkStatus[] lastChunkStatus = new ChunkStatus[4];
  
  private final ChunkAccess[] lastChunk = new ChunkAccess[4];
  
  private final List<LevelChunk> spawningChunks = new ObjectArrayList();
  
  private final Set<ChunkHolder> chunkHoldersToBroadcast = new ReferenceOpenHashSet();
  
  @VisibleForDebug
  private NaturalSpawner.SpawnState lastSpawnState;
  
  public ServerChunkCache(ServerLevel level, LevelStorageSource.LevelStorageAccess levelStorage, DataFixer fixerUpper, StructureTemplateManager structureTemplateManager, Executor executor, ChunkGenerator generator, int viewDistance, int simulationDistance, boolean syncWrites, ChunkStatusUpdateListener chunkStatusListener, Supplier<SavedDataStorage> overworldDataStorage) {
    this.level = level;
    this.mainThreadProcessor = new MainThreadExecutor(level);
    this.mainThread = Thread.currentThread();
    Path dataFolder = levelStorage.getDimensionPath(level.dimension()).resolve("data");
    try {
      FileUtil.createDirectoriesSafe(dataFolder);
    } catch (IOException e) {
      LOGGER.error("Failed to create dimension data storage directory", (Throwable)e);
    } 
    this.savedDataStorage = new SavedDataStorage(dataFolder, fixerUpper, level.registryAccess());
    this.ticketStorage = this.savedDataStorage.<TicketStorage>computeIfAbsent(TicketStorage.TYPE);
    this.chunkMap = new ChunkMap(level, levelStorage, fixerUpper, structureTemplateManager, executor, this.mainThreadProcessor, this, generator, chunkStatusListener, overworldDataStorage, this.ticketStorage, viewDistance, syncWrites);
    this.lightEngine = this.chunkMap.getLightEngine();
    this.distanceManager = this.chunkMap.getDistanceManager();
    this.distanceManager.updateSimulationDistance(simulationDistance);
    clearCache();
  }
  
  public ThreadedLevelLightEngine getLightEngine() {
    return this.lightEngine;
  }
  
  private ChunkHolder getVisibleChunkIfPresent(long key) {
    return this.chunkMap.getVisibleChunkIfPresent(key);
  }
  
  private void storeInCache(long pos, ChunkAccess chunk, ChunkStatus status) {
    for (int i = 3; i > 0; i--) {
      this.lastChunkPos[i] = this.lastChunkPos[i - 1];
      this.lastChunkStatus[i] = this.lastChunkStatus[i - 1];
      this.lastChunk[i] = this.lastChunk[i - 1];
    } 
    this.lastChunkPos[0] = pos;
    this.lastChunkStatus[0] = status;
    this.lastChunk[0] = chunk;
  }
  
  public ChunkAccess getChunk(int x, int z, ChunkStatus targetStatus, boolean loadOrGenerate) {
    if (Thread.currentThread() != this.mainThread)
      return CompletableFuture.<ChunkAccess>supplyAsync(() -> getChunk(x, z, targetStatus, loadOrGenerate), this.mainThreadProcessor).join(); 
    ProfilerFiller profiler = Profiler.get();
    profiler.incrementCounter("getChunk");
    long pos = ChunkPos.pack(x, z);
    for (int i = 0; i < 4; i++) {
      if (pos == this.lastChunkPos[i] && targetStatus == this.lastChunkStatus[i]) {
        ChunkAccess chunkAccess = this.lastChunk[i];
        if (chunkAccess != null || !loadOrGenerate)
          return chunkAccess; 
      } 
    } 
    profiler.incrementCounter("getChunkCacheMiss");
    CompletableFuture<ChunkResult<ChunkAccess>> serverFuture = getChunkFutureMainThread(x, z, targetStatus, loadOrGenerate);
    Objects.requireNonNull(serverFuture);
    this.mainThreadProcessor.managedBlock(serverFuture::isDone);
    ChunkResult<ChunkAccess> chunkResult = serverFuture.join();
    ChunkAccess chunk = chunkResult.orElse(null);
    if (chunk == null && 
      loadOrGenerate)
      throw (IllegalStateException)Util.pauseInIde(new IllegalStateException("Chunk not there when requested: " + chunkResult.getError())); 
    storeInCache(pos, chunk, targetStatus);
    return chunk;
  }
  
  public LevelChunk getChunkNow(int x, int z) {
    if (Thread.currentThread() != this.mainThread)
      return null; 
    Profiler.get().incrementCounter("getChunkNow");
    long pos = ChunkPos.pack(x, z);
    for (int i = 0; i < 4; i++) {
      if (pos == this.lastChunkPos[i] && this.lastChunkStatus[i] == ChunkStatus.FULL) {
        ChunkAccess chunkAccess = this.lastChunk[i];
        LevelChunk levelChunk = (LevelChunk)chunkAccess;
        return (chunkAccess instanceof LevelChunk) ? levelChunk : null;
      } 
    } 
    ChunkHolder chunkHolder = getVisibleChunkIfPresent(pos);
    if (chunkHolder == null)
      return null; 
    ChunkAccess chunk = chunkHolder.getChunkIfPresent(ChunkStatus.FULL);
    if (chunk != null) {
      storeInCache(pos, chunk, ChunkStatus.FULL);
      if (chunk instanceof LevelChunk) {
        LevelChunk levelChunk = (LevelChunk)chunk;
        return levelChunk;
      } 
    } 
    return null;
  }
  
  private void clearCache() {
    Arrays.fill(this.lastChunkPos, ChunkPos.INVALID_CHUNK_POS);
    Arrays.fill(this.lastChunkStatus, null);
    Arrays.fill(this.lastChunk, null);
  }
  
  public CompletableFuture<ChunkResult<ChunkAccess>> getChunkFuture(int x, int z, ChunkStatus targetStatus, boolean loadOrGenerate) {
    CompletableFuture<ChunkResult<ChunkAccess>> serverFuture;
    boolean isMainThread = (Thread.currentThread() == this.mainThread);
    if (isMainThread) {
      serverFuture = getChunkFutureMainThread(x, z, targetStatus, loadOrGenerate);
      Objects.requireNonNull(serverFuture);
      this.mainThreadProcessor.managedBlock(serverFuture::isDone);
    } else {
      serverFuture = CompletableFuture.supplyAsync(() -> getChunkFutureMainThread(x, z, targetStatus, loadOrGenerate), this.mainThreadProcessor).thenCompose(chunk -> chunk);
    } 
    return serverFuture;
  }
  
  private CompletableFuture<ChunkResult<ChunkAccess>> getChunkFutureMainThread(int x, int z, ChunkStatus targetStatus, boolean loadOrGenerate) {
    ChunkPos pos = new ChunkPos(x, z);
    long key = pos.pack();
    int targetTicketLevel = ChunkLevel.byStatus(targetStatus);
    ChunkHolder chunkHolder = getVisibleChunkIfPresent(key);
    if (loadOrGenerate) {
      addTicket(new Ticket(TicketType.UNKNOWN, targetTicketLevel), pos);
      if (chunkAbsent(chunkHolder, targetTicketLevel)) {
        ProfilerFiller profiler = Profiler.get();
        profiler.push("chunkLoad");
        runDistanceManagerUpdates();
        chunkHolder = getVisibleChunkIfPresent(key);
        profiler.pop();
        if (chunkAbsent(chunkHolder, targetTicketLevel))
          throw (IllegalStateException)Util.pauseInIde(new IllegalStateException("No chunk holder after ticket has been added")); 
      } 
    } 
    if (chunkAbsent(chunkHolder, targetTicketLevel))
      return GenerationChunkHolder.UNLOADED_CHUNK_FUTURE; 
    return chunkHolder.scheduleChunkGenerationTask(targetStatus, this.chunkMap);
  }
  
  private boolean chunkAbsent(ChunkHolder chunkHolder, int targetTicketLevel) {
    return (chunkHolder == null || chunkHolder.getTicketLevel() > targetTicketLevel);
  }
  
  public boolean hasChunk(int x, int z) {
    ChunkHolder chunkHolder = getVisibleChunkIfPresent(new ChunkPos(x, z).pack());
    int targetTicketLevel = ChunkLevel.byStatus(ChunkStatus.FULL);
    return !chunkAbsent(chunkHolder, targetTicketLevel);
  }
  
  public LightChunk getChunkForLighting(int x, int z) {
    long key = ChunkPos.pack(x, z);
    ChunkHolder chunkHolder = getVisibleChunkIfPresent(key);
    if (chunkHolder == null)
      return null; 
    return chunkHolder.getChunkIfPresentUnchecked(ChunkStatus.INITIALIZE_LIGHT.getParent());
  }
  
  public Level getLevel() {
    return this.level;
  }
  
  public boolean pollTask() {
    return this.mainThreadProcessor.pollTask();
  }
  
  boolean runDistanceManagerUpdates() {
    boolean updated = this.distanceManager.runAllUpdates(this.chunkMap);
    boolean promoted = this.chunkMap.promoteChunkMap();
    this.chunkMap.runGenerationTasks();
    if (updated || promoted) {
      clearCache();
      return true;
    } 
    return false;
  }
  
  public boolean isPositionTicking(long chunkKey) {
    if (!this.level.shouldTickBlocksAt(chunkKey))
      return false; 
    ChunkHolder holder = getVisibleChunkIfPresent(chunkKey);
    if (holder == null)
      return false; 
    return holder.getTickingChunkFuture().getNow(ChunkHolder.UNLOADED_LEVEL_CHUNK).isSuccess();
  }
  
  public void save(boolean flushStorage) {
    runDistanceManagerUpdates();
    this.chunkMap.saveAllChunks(flushStorage);
  }
  
  public void close() throws IOException {
    save(true);
    this.savedDataStorage.close();
    this.lightEngine.close();
    this.chunkMap.close();
  }
  
  public void tick(BooleanSupplier haveTime, boolean tickChunks) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("purge");
    if (this.level.tickRateManager().runsNormally() || !tickChunks)
      this.ticketStorage.purgeStaleTickets(this.chunkMap); 
    runDistanceManagerUpdates();
    profiler.popPush("chunks");
    if (tickChunks) {
      tickChunks();
      this.chunkMap.tick();
    } 
    profiler.popPush("unload");
    this.chunkMap.tick(haveTime);
    profiler.pop();
    clearCache();
  }
  
  private void tickChunks() {
    long time = this.level.getGameTime();
    long timeDiff = time - this.lastInhabitedUpdate;
    this.lastInhabitedUpdate = time;
    if (this.level.isDebug())
      return; 
    ProfilerFiller profiler = Profiler.get();
    profiler.push("pollingChunks");
    if (this.level.tickRateManager().runsNormally()) {
      profiler.push("tickingChunks");
      tickChunks(profiler, timeDiff);
      profiler.pop();
    } 
    broadcastChangedChunks(profiler);
    profiler.pop();
  }
  
  private void broadcastChangedChunks(ProfilerFiller profiler) {
    profiler.push("broadcast");
    for (ChunkHolder chunkHolder : this.chunkHoldersToBroadcast) {
      LevelChunk chunk = chunkHolder.getTickingChunk();
      if (chunk != null)
        chunkHolder.broadcastChanges(chunk); 
    } 
    this.chunkHoldersToBroadcast.clear();
    profiler.pop();
  }
  
  private void tickChunks(ProfilerFiller profiler, long timeDiff) {
    List<MobCategory> spawningCategories;
    profiler.push("naturalSpawnCount");
    int chunkCount = this.distanceManager.getNaturalSpawnChunkCount();
    NaturalSpawner.SpawnState spawnCookie = NaturalSpawner.createState(chunkCount, this.level.getAllEntities(), this::getFullChunk, new LocalMobCapCalculator(this.chunkMap));
    this.lastSpawnState = spawnCookie;
    boolean doMobSpawning = this.level.getGameRules().get(GameRules.SPAWN_MOBS);
    int tickSpeed = this.level.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
    if (doMobSpawning) {
      boolean spawnPersistent = (this.level.getGameTime() % 400L == 0L);
      spawningCategories = NaturalSpawner.getFilteredSpawningCategories(spawnCookie, this.spawnEnemies, spawnPersistent);
    } else {
      spawningCategories = List.of();
    } 
    List<LevelChunk> spawningChunks = this.spawningChunks;
    try {
      profiler.popPush("filteringSpawningChunks");
      this.chunkMap.collectSpawningChunks(spawningChunks);
      profiler.popPush("shuffleSpawningChunks");
      Util.shuffle(spawningChunks, this.level.getRandom());
      profiler.popPush("tickSpawningChunks");
      for (LevelChunk chunk : spawningChunks)
        tickSpawningChunk(chunk, timeDiff, spawningCategories, spawnCookie); 
    } finally {
      spawningChunks.clear();
    } 
    profiler.popPush("tickTickingChunks");
    this.chunkMap.forEachBlockTickingChunk(chunk -> this.level.tickChunk(chunk, tickSpeed));
    if (doMobSpawning) {
      profiler.popPush("customSpawners");
      this.level.tickCustomSpawners(this.spawnEnemies);
    } 
    profiler.pop();
  }
  
  private void tickSpawningChunk(LevelChunk chunk, long timeDiff, List<MobCategory> spawningCategories, NaturalSpawner.SpawnState spawnCookie) {
    ChunkPos chunkPos = chunk.getPos();
    chunk.incrementInhabitedTime(timeDiff);
    if (this.distanceManager.inEntityTickingRange(chunkPos.pack()))
      this.level.tickThunder(chunk); 
    if (spawningCategories.isEmpty())
      return; 
    if (this.level.canSpawnEntitiesInChunk(chunkPos))
      NaturalSpawner.spawnForChunk(this.level, chunk, spawnCookie, spawningCategories); 
  }
  
  private void getFullChunk(long chunkKey, Consumer<LevelChunk> output) {
    ChunkHolder chunkHolder = getVisibleChunkIfPresent(chunkKey);
    if (chunkHolder != null)
      chunkHolder.getFullChunkFuture().getNow(ChunkHolder.UNLOADED_LEVEL_CHUNK).ifSuccess(output); 
  }
  
  public String gatherStats() {
    return Integer.toString(getLoadedChunksCount());
  }
  
  @VisibleForTesting
  public int getPendingTasksCount() {
    return this.mainThreadProcessor.getPendingTasksCount();
  }
  
  public ChunkGenerator getGenerator() {
    return this.chunkMap.generator();
  }
  
  public ChunkGeneratorStructureState getGeneratorState() {
    return this.chunkMap.generatorState();
  }
  
  public RandomState randomState() {
    return this.chunkMap.randomState();
  }
  
  public int getLoadedChunksCount() {
    return this.chunkMap.size();
  }
  
  public void blockChanged(BlockPos pos) {
    int xc = SectionPos.blockToSectionCoord(pos.getX());
    int zc = SectionPos.blockToSectionCoord(pos.getZ());
    ChunkHolder chunk = getVisibleChunkIfPresent(ChunkPos.pack(xc, zc));
    if (chunk != null && chunk.blockChanged(pos))
      this.chunkHoldersToBroadcast.add(chunk); 
  }
  
  public void onLightUpdate(LightLayer layer, SectionPos pos) {
    this.mainThreadProcessor.execute(() -> {
          ChunkHolder chunk = getVisibleChunkIfPresent(pos.chunk().pack());
          if (chunk != null && chunk.sectionLightChanged(layer, pos.y()))
            this.chunkHoldersToBroadcast.add(chunk); 
        });
  }
  
  public boolean hasActiveTickets() {
    return this.ticketStorage.shouldKeepDimensionActive();
  }
  
  public void addTicket(Ticket ticket, ChunkPos pos) {
    this.ticketStorage.addTicket(ticket, pos);
  }
  
  public CompletableFuture<?> addTicketAndLoadWithRadius(TicketType type, ChunkPos pos, int radius) {
    if (!type.doesLoad())
      throw new IllegalStateException("Ticket type " + String.valueOf(type) + " does not trigger chunk loading"); 
    if (type.canExpireIfUnloaded())
      throw new IllegalStateException("Ticket type " + String.valueOf(type) + " can expire before it loads, cannot fetch asynchronously"); 
    addTicketWithRadius(type, pos, radius);
    runDistanceManagerUpdates();
    ChunkHolder chunkHolder = getVisibleChunkIfPresent(pos.pack());
    Objects.requireNonNull(chunkHolder, "No chunk was scheduled for loading");
    return this.chunkMap.getChunkRangeFuture(chunkHolder, radius, distance -> ChunkStatus.FULL);
  }
  
  public void addTicketWithRadius(TicketType type, ChunkPos pos, int radius) {
    this.ticketStorage.addTicketWithRadius(type, pos, radius);
  }
  
  public void removeTicketWithRadius(TicketType type, ChunkPos pos, int radius) {
    this.ticketStorage.removeTicketWithRadius(type, pos, radius);
  }
  
  public boolean updateChunkForced(ChunkPos pos, boolean forced) {
    return this.ticketStorage.updateChunkForced(pos, forced);
  }
  
  public LongSet getForceLoadedChunks() {
    return this.ticketStorage.getForceLoadedChunks();
  }
  
  public void move(ServerPlayer player) {
    if (!player.isRemoved()) {
      this.chunkMap.move(player);
      if (player.isReceivingWaypoints())
        this.level.getWaypointManager().updatePlayer(player); 
    } 
  }
  
  public void removeEntity(Entity entity) {
    this.chunkMap.removeEntity(entity);
  }
  
  public void addEntity(Entity entity) {
    this.chunkMap.addEntity(entity);
  }
  
  public void sendToTrackingPlayersAndSelf(Entity entity, Packet<? super ClientGamePacketListener> packet) {
    this.chunkMap.sendToTrackingPlayersAndSelf(entity, packet);
  }
  
  public void sendToTrackingPlayers(Entity entity, Packet<? super ClientGamePacketListener> packet) {
    this.chunkMap.sendToTrackingPlayers(entity, packet);
  }
  
  public void setViewDistance(int newDistance) {
    this.chunkMap.setServerViewDistance(newDistance);
  }
  
  public void setSimulationDistance(int simulationDistance) {
    this.distanceManager.updateSimulationDistance(simulationDistance);
  }
  
  public void setSpawnSettings(boolean spawnEnemies) {
    this.spawnEnemies = spawnEnemies;
  }
  
  public String getChunkDebugData(ChunkPos pos) {
    return this.chunkMap.getChunkDebugData(pos);
  }
  
  public SavedDataStorage getDataStorage() {
    return this.savedDataStorage;
  }
  
  public PoiManager getPoiManager() {
    return this.chunkMap.getPoiManager();
  }
  
  public ChunkScanAccess chunkScanner() {
    return this.chunkMap.chunkScanner();
  }
  
  @VisibleForDebug
  public NaturalSpawner.SpawnState getLastSpawnState() {
    return this.lastSpawnState;
  }
  
  public void deactivateTicketsOnClosing() {
    this.ticketStorage.deactivateTicketsOnClosing();
  }
  
  public void onChunkReadyToSend(ChunkHolder chunk) {
    if (chunk.hasChangesToBroadcast())
      this.chunkHoldersToBroadcast.add(chunk); 
  }
  
  private final class MainThreadExecutor extends BlockableEventLoop<Runnable> {
    private MainThreadExecutor(Level level) {
      super("Chunk source main thread executor for " + String.valueOf(level.dimension().identifier()), false);
    }
    
    public Runnable wrapRunnable(Runnable runnable) {
      return runnable;
    }
    
    protected boolean shouldRun(Runnable task) {
      return true;
    }
    
    protected boolean scheduleExecutables() {
      return true;
    }
    
    protected Thread getRunningThread() {
      return ServerChunkCache.this.mainThread;
    }
    
    protected void doRunTask(Runnable task) {
      Profiler.get().incrementCounter("runTask");
      super.doRunTask(task);
    }
    
    protected boolean pollTask() {
      if (ServerChunkCache.this.runDistanceManagerUpdates())
        return true; 
      ServerChunkCache.this.lightEngine.tryScheduleUpdate();
      return super.pollTask();
    }
  }
}
