package net.minecraft.server.level;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Lists;
import com.mojang.datafixers.DataFixer;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.server.waypoints.ServerWaypointManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.CsvOutput;
import net.minecraft.util.Mth;
import net.minecraft.util.ProgressListener;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.debug.DebugSubscriptions;
import net.minecraft.util.debug.LevelDebugSynchronizers;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ReputationEventHandler;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raids;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.BlockEventData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.storage.EntityStorage;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.entity.EntityPersistentStorage;
import net.minecraft.world.level.entity.EntityTickList;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelCallback;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventDispatcher;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathTypeCache;
import net.minecraft.world.level.portal.PortalForcer;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapIndex;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.LevelTicks;
import net.minecraft.world.waypoints.WaypointTransmitter;
import org.slf4j.Logger;

public class ServerLevel extends Level implements WorldGenLevel, ServerEntityGetter {
  public static final BlockPos END_SPAWN_POINT = new BlockPos(100, 50, 0);
  
  public static final IntProvider RAIN_DELAY = UniformInt.of(12000, 180000);
  
  public static final IntProvider RAIN_DURATION = UniformInt.of(12000, 24000);
  
  private static final IntProvider THUNDER_DELAY = UniformInt.of(12000, 180000);
  
  public static final IntProvider THUNDER_DURATION = UniformInt.of(3600, 15600);
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int EMPTY_TIME_NO_TICK = 300;
  
  private static final int MAX_SCHEDULED_TICKS_PER_TICK = 65536;
  
  private final List<ServerPlayer> players = Lists.newArrayList();
  
  private final ServerChunkCache chunkSource;
  
  private final MinecraftServer server;
  
  private final ServerLevelData serverLevelData;
  
  private final EntityTickList entityTickList = new EntityTickList();
  
  private final ServerWaypointManager waypointManager;
  
  private EnvironmentAttributeSystem environmentAttributes;
  
  private final PersistentEntitySectionManager<Entity> entityManager;
  
  private final GameEventDispatcher gameEventDispatcher;
  
  public boolean noSave;
  
  private final SleepStatus sleepStatus;
  
  private int emptyTime;
  
  private final PortalForcer portalForcer;
  
  private final LevelTicks<Block> blockTicks = new LevelTicks<>(this::isPositionTickingWithEntitiesLoaded);
  
  private final LevelTicks<Fluid> fluidTicks = new LevelTicks<>(this::isPositionTickingWithEntitiesLoaded);
  
  private final PathTypeCache pathTypesByPosCache = new PathTypeCache();
  
  private final Set<Mob> navigatingMobs = new ObjectOpenHashSet();
  
  private volatile boolean isUpdatingNavigations;
  
  protected final Raids raids;
  
  private final ObjectLinkedOpenHashSet<BlockEventData> blockEvents = new ObjectLinkedOpenHashSet();
  
  private final List<BlockEventData> blockEventsToReschedule = new ArrayList<>(64);
  
  private boolean handlingTick;
  
  private final List<CustomSpawner> customSpawners;
  
  private EnderDragonFight dragonFight;
  
  private final Int2ObjectMap<EnderDragonPart> dragonParts = new Int2ObjectOpenHashMap();
  
  private final StructureManager structureManager;
  
  private final StructureCheck structureCheck;
  
  private final boolean tickTime;
  
  private final LevelDebugSynchronizers debugSynchronizers = new LevelDebugSynchronizers(this);
  
  public ServerLevel(MinecraftServer server, Executor executor, LevelStorageSource.LevelStorageAccess levelStorage, ServerLevelData levelData, ResourceKey<Level> dimension, LevelStem levelStem, boolean isDebug, long biomeZoomSeed, List<CustomSpawner> customSpawners, boolean tickTime) {
    super(levelData, dimension, server.registryAccess(), levelStem.type(), false, isDebug, biomeZoomSeed, server.getMaxChainedNeighborUpdates());
    this.tickTime = tickTime;
    this.server = server;
    this.customSpawners = customSpawners;
    this.serverLevelData = levelData;
    ChunkGenerator generator = levelStem.generator();
    boolean syncWrites = server.forceSynchronousWrites();
    DataFixer fixerUpper = server.getFixerUpper();
    EntityPersistentStorage<Entity> entityStorage = new EntityStorage(new SimpleRegionStorage(new RegionStorageInfo(levelStorage.getLevelId(), dimension, "entities"), levelStorage.getDimensionPath(dimension).resolve("entities"), fixerUpper, syncWrites, DataFixTypes.ENTITY_CHUNK), this, server);
    this.entityManager = new PersistentEntitySectionManager<>(Entity.class, new EntityCallbacks(), entityStorage);
    Objects.requireNonNull(this.entityManager);
    this.chunkSource = new ServerChunkCache(this, levelStorage, fixerUpper, server.getStructureManager(), executor, generator, server.getPlayerList().getViewDistance(), server.getPlayerList().getSimulationDistance(), syncWrites, this.entityManager::updateChunkStatus, () -> server.overworld().getDataStorage());
    this.chunkSource.getGeneratorState().ensureStructuresGenerated();
    this.portalForcer = new PortalForcer(this);
    if (canHaveWeather())
      prepareWeather(server.getWeatherData()); 
    this.raids = getDataStorage().<Raids>computeIfAbsent(Raids.TYPE);
    if (!server.isSingleplayer())
      levelData.setGameType(server.getDefaultGameType()); 
    WorldGenSettings worldGenSettings = server.getWorldGenSettings();
    WorldOptions options = worldGenSettings.options();
    long seed = options.seed();
    this.structureCheck = new StructureCheck(this.chunkSource.chunkScanner(), registryAccess(), server.getStructureManager(), dimension, generator, this.chunkSource.randomState(), this, generator.getBiomeSource(), seed, fixerUpper);
    this.structureManager = new StructureManager(this, options, this.structureCheck);
    if (dimensionType().hasEnderDragonFight()) {
      this.dragonFight = getDataStorage().<EnderDragonFight>computeIfAbsent(EnderDragonFight.TYPE);
      this.dragonFight.init(this, seed, BlockPos.ZERO);
    } 
    this.sleepStatus = new SleepStatus();
    this.gameEventDispatcher = new GameEventDispatcher(this);
    this.waypointManager = new ServerWaypointManager();
    this
      
      .environmentAttributes = EnvironmentAttributeSystem.builder().addDefaultLayers(this).build();
    updateSkyBrightness();
  }
  
  @Deprecated
  @VisibleForTesting
  public void setDragonFight(EnderDragonFight fight) {
    this.dragonFight = fight;
  }
  
  public Holder<Biome> getUncachedNoiseBiome(int quartX, int quartY, int quartZ) {
    return getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(quartX, quartY, quartZ, getChunkSource().randomState().sampler());
  }
  
  public StructureManager structureManager() {
    return this.structureManager;
  }
  
  public ServerClockManager clockManager() {
    return this.server.clockManager();
  }
  
  public EnvironmentAttributeSystem environmentAttributes() {
    return this.environmentAttributes;
  }
  
  @Deprecated
  @VisibleForTesting
  public EnvironmentAttributeSystem setEnvironmentAttributes(EnvironmentAttributeSystem environmentAttributes) {
    EnvironmentAttributeSystem previous = this.environmentAttributes;
    this.environmentAttributes = environmentAttributes;
    return previous;
  }
  
  public void tick(BooleanSupplier haveTime) {
    ProfilerFiller profiler = Profiler.get();
    this.handlingTick = true;
    environmentAttributes().invalidateTickCache();
    TickRateManager tickRateManager = tickRateManager();
    boolean runs = tickRateManager.runsNormally();
    if (runs) {
      profiler.push("world border");
      getWorldBorder().tick();
      profiler.popPush("weather");
      advanceWeatherCycle();
      profiler.pop();
    } 
    int percentage = getGameRules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE);
    if (this.sleepStatus.areEnoughSleeping(percentage) && this.sleepStatus.areEnoughDeepSleeping(percentage, this.players)) {
      Optional<Holder<WorldClock>> defaultClock = dimensionType().defaultClock();
      if (getGameRules().get(GameRules.ADVANCE_TIME) && defaultClock.isPresent())
        this.server.clockManager().moveToTimeMarker(defaultClock.get(), ClockTimeMarkers.WAKE_UP_FROM_SLEEP); 
      wakeUpAllPlayers();
      if (getGameRules().get(GameRules.ADVANCE_WEATHER) && isRaining())
        resetWeatherCycle(); 
    } 
    updateSkyBrightness();
    if (runs)
      tickTime(); 
    profiler.push("tickPending");
    if (!isDebug() && runs) {
      long tick = getGameTime();
      profiler.push("blockTicks");
      this.blockTicks.tick(tick, 65536, this::tickBlock);
      profiler.popPush("fluidTicks");
      this.fluidTicks.tick(tick, 65536, this::tickFluid);
      profiler.pop();
    } 
    profiler.popPush("raid");
    if (runs)
      this.raids.tick(this); 
    profiler.popPush("chunkSource");
    getChunkSource().tick(haveTime, true);
    profiler.popPush("blockEvents");
    if (runs)
      runBlockEvents(); 
    this.handlingTick = false;
    profiler.pop();
    boolean isActive = this.chunkSource.hasActiveTickets();
    if (isActive)
      resetEmptyTime(); 
    if (runs)
      this.emptyTime++; 
    if (this.emptyTime < 300) {
      profiler.push("entities");
      if (this.dragonFight != null && runs) {
        profiler.push("dragonFight");
        this.dragonFight.tick();
        profiler.pop();
      } 
      this.entityTickList.forEach(entity -> {
            if (entity.isRemoved())
              return; 
            if (tickRateManager.isEntityFrozen(entity))
              return; 
            profiler.push("checkDespawn");
            entity.checkDespawn();
            profiler.pop();
            if (!(entity instanceof ServerPlayer) && 
              
              !this.chunkSource.chunkMap.getDistanceManager().inEntityTickingRange(entity.chunkPosition().pack()))
              return; 
            Entity vehicle = entity.getVehicle();
            if (vehicle != null)
              if (vehicle.isRemoved() || !vehicle.hasPassenger(entity)) {
                entity.stopRiding();
              } else {
                return;
              }  
            profiler.push("tick");
            guardEntityTick(this::tickNonPassenger, entity);
            profiler.pop();
          });
      profiler.popPush("blockEntities");
      tickBlockEntities();
      profiler.pop();
    } 
    profiler.push("entityManagement");
    this.entityManager.tick();
    profiler.pop();
    profiler.push("debugSynchronizers");
    if (this.debugSynchronizers.hasAnySubscriberFor(DebugSubscriptions.NEIGHBOR_UPDATES)) {
      this.neighborUpdater.setDebugListener(blockPos -> 
          this.debugSynchronizers.broadcastEventToTracking(blockPos, DebugSubscriptions.NEIGHBOR_UPDATES, blockPos));
    } else {
      this.neighborUpdater.setDebugListener(null);
    } 
    this.debugSynchronizers.tick(this.server.debugSubscribers());
    profiler.pop();
  }
  
  public boolean shouldTickBlocksAt(long chunkPos) {
    return this.chunkSource.chunkMap.getDistanceManager().inBlockTickingRange(chunkPos);
  }
  
  protected void tickTime() {
    if (!this.tickTime)
      return; 
    long time = this.levelData.getGameTime() + 1L;
    this.serverLevelData.setGameTime(time);
    Profiler.get().push("scheduledFunctions");
    this.server.getScheduledEvents().tick(this.server, time);
    Profiler.get().pop();
  }
  
  public void tickCustomSpawners(boolean spawnEnemies) {
    for (CustomSpawner spawner : this.customSpawners)
      spawner.tick(this, spawnEnemies); 
  }
  
  private void wakeUpAllPlayers() {
    this.sleepStatus.removeAllSleepers();
    ((List)this.players.stream().filter(LivingEntity::isSleeping).collect(Collectors.toList())).forEach(player -> 
        player.stopSleepInBed(false, false));
  }
  
  public void tickChunk(LevelChunk chunk, int tickSpeed) {
    ChunkPos chunkPos = chunk.getPos();
    int minX = chunkPos.getMinBlockX();
    int minZ = chunkPos.getMinBlockZ();
    ProfilerFiller profiler = Profiler.get();
    profiler.push("iceandsnow");
    for (int i = 0; i < tickSpeed; i++) {
      if (this.random.nextInt(48) == 0)
        tickPrecipitation(getBlockRandomPos(minX, 0, minZ, 15)); 
    } 
    profiler.popPush("tickBlocks");
    if (tickSpeed > 0) {
      LevelChunkSection[] sections = chunk.getSections();
      for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
        LevelChunkSection section = sections[sectionIndex];
        if (section.isRandomlyTicking()) {
          int sectionY = chunk.getSectionYFromSectionIndex(sectionIndex);
          int minYInSection = SectionPos.sectionToBlockCoord(sectionY);
          for (int j = 0; j < tickSpeed; j++) {
            BlockPos pos = getBlockRandomPos(minX, minYInSection, minZ, 15);
            profiler.push("randomTick");
            BlockState blockState = section.getBlockState(pos.getX() - minX, pos.getY() - minYInSection, pos.getZ() - minZ);
            if (blockState.isRandomlyTicking())
              blockState.randomTick(this, pos, this.random); 
            FluidState fluidState = blockState.getFluidState();
            if (fluidState.isRandomlyTicking())
              fluidState.randomTick(this, pos, this.random); 
            profiler.pop();
          } 
        } 
      } 
    } 
    profiler.pop();
  }
  
  public void tickThunder(LevelChunk chunk) {
    ChunkPos chunkPos = chunk.getPos();
    boolean raining = isRaining();
    int minX = chunkPos.getMinBlockX();
    int minZ = chunkPos.getMinBlockZ();
    ProfilerFiller profiler = Profiler.get();
    profiler.push("thunder");
    if (raining && isThundering() && this.random.nextInt(100000) == 0) {
      BlockPos pos = findLightningTargetAround(getBlockRandomPos(minX, 0, minZ, 15));
      if (isRainingAt(pos)) {
        DifficultyInstance difficulty = getCurrentDifficultyAt(pos);
        boolean isTrap = (getGameRules().get(GameRules.SPAWN_MOBS) && this.random.nextDouble() < (double)difficulty.getEffectiveDifficulty() * 0.01D && !getBlockState(pos.below()).is(BlockTags.LIGHTNING_RODS));
        if (isTrap) {
          SkeletonHorse horse = EntityTypes.SKELETON_HORSE.create(this, EntitySpawnReason.EVENT);
          if (horse != null) {
            horse.setTrap(true);
            horse.setAge(0);
            horse.setPos((double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
            addFreshEntity(horse);
          } 
        } 
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(this, EntitySpawnReason.EVENT);
        if (bolt != null) {
          bolt.snapTo(Vec3.atBottomCenterOf(pos));
          bolt.setVisualOnly(isTrap);
          addFreshEntity(bolt);
        } 
      } 
    } 
    profiler.pop();
  }
  
  @VisibleForTesting
  public void tickPrecipitation(BlockPos pos) {
    BlockPos topPos = getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
    BlockPos belowPos = topPos.below();
    Biome biome = getBiome(topPos).value();
    if (biome.shouldFreeze(this, belowPos))
      setBlockAndUpdate(belowPos, Blocks.ICE.defaultBlockState()); 
    if (isRaining()) {
      int maxHeight = getGameRules().get(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT);
      if (maxHeight > 0 && biome.shouldSnow(this, topPos)) {
        BlockState state = getBlockState(topPos);
        if (state.is(Blocks.SNOW)) {
          int currentLayers = (Integer)state.getValue(SnowLayerBlock.LAYERS);
          if (currentLayers < Math.min(maxHeight, 8)) {
            BlockState newState = state.setValue(SnowLayerBlock.LAYERS, Integer.valueOf(currentLayers + 1));
            Block.pushEntitiesUp(state, newState, this, topPos);
            setBlockAndUpdate(topPos, newState);
          } 
        } else {
          setBlockAndUpdate(topPos, Blocks.SNOW.defaultBlockState());
        } 
      } 
      Biome.Precipitation precipitation = biome.getPrecipitationAt(belowPos, getSeaLevel());
      if (precipitation != Biome.Precipitation.NONE) {
        BlockState belowState = getBlockState(belowPos);
        belowState.getBlock().handlePrecipitation(belowState, this, belowPos, precipitation);
      } 
    } 
  }
  
  private Optional<BlockPos> findLightningRod(BlockPos center) {
    Optional<BlockPos> nearbyLightningRod = getPoiManager().findClosest(p -> 
        p.is(PoiTypes.LIGHTNING_ROD), lightningRodPos -> 
        (lightningRodPos.getY() == getHeight(Heightmap.Types.WORLD_SURFACE, lightningRodPos.getX(), lightningRodPos.getZ()) - 1), center, 128, PoiManager.Occupancy.ANY);
    return nearbyLightningRod.map(blockPos -> blockPos.above(1));
  }
  
  protected BlockPos findLightningTargetAround(BlockPos pos) {
    BlockPos center = getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos);
    Optional<BlockPos> lightningRodTarget = findLightningRod(center);
    if (lightningRodTarget.isPresent())
      return lightningRodTarget.get(); 
    AABB search = AABB.encapsulatingFullBlocks(center, center.atY(getMaxY() + 1)).inflate(3.0D);
    List<LivingEntity> entities = getEntitiesOfClass(LivingEntity.class, search, input -> (input.isAlive() && canSeeSky(input.blockPosition())));
    if (!entities.isEmpty())
      return entities.get(this.random.nextInt(entities.size())).blockPosition(); 
    if (center.getY() == getMinY() - 1)
      center = center.above(2); 
    return center;
  }
  
  public boolean isHandlingTick() {
    return this.handlingTick;
  }
  
  public boolean canSleepThroughNights() {
    return (getGameRules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE) <= 100);
  }
  
  private void announceSleepStatus() {
    Component message;
    if (!canSleepThroughNights())
      return; 
    if (getServer().isSingleplayer() && !getServer().isPublished())
      return; 
    int percentage = getGameRules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE);
    if (this.sleepStatus.areEnoughSleeping(percentage)) {
      message = Component.translatable("sleep.skipping_night");
    } else {
      message = Component.translatable("sleep.players_sleeping", new Object[] { this.sleepStatus.amountSleeping(), this.sleepStatus.sleepersNeeded(percentage) });
    } 
    for (ServerPlayer player : this.players)
      player.sendOverlayMessage(message); 
  }
  
  public void updateSleepingPlayerList() {
    if (!this.players.isEmpty() && this.sleepStatus.update(this.players))
      announceSleepStatus(); 
  }
  
  public ServerScoreboard getScoreboard() {
    return this.server.getScoreboard();
  }
  
  public ServerWaypointManager getWaypointManager() {
    return this.waypointManager;
  }
  
  public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
    long localTime = 0L;
    float moonBrightness = 0.0F;
    ChunkAccess chunk = getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.FULL, false);
    if (chunk != null) {
      localTime = chunk.getInhabitedTime();
      moonBrightness = getMoonBrightness(pos);
    } 
    return new DifficultyInstance(getDifficulty(), getOverworldClockTime(), localTime, moonBrightness);
  }
  
  public float getMoonBrightness(BlockPos pos) {
    MoonPhase moonPhase = this.environmentAttributes.<MoonPhase>getValue(EnvironmentAttributes.MOON_PHASE, pos);
    return DimensionType.MOON_BRIGHTNESS_PER_PHASE[moonPhase.index()];
  }
  
  private void prepareWeather(WeatherData weatherData) {
    if (weatherData.isRaining()) {
      this.rainLevel = 1.0F;
      if (weatherData.isThundering())
        this.thunderLevel = 1.0F; 
    } 
  }
  
  private void advanceWeatherCycle() {
    boolean wasRaining = isRaining();
    if (canHaveWeather()) {
      WeatherData weatherData = getWeatherData();
      if (getGameRules().get(GameRules.ADVANCE_WEATHER)) {
        int clearWeatherTime = weatherData.getClearWeatherTime();
        int thunderTime = weatherData.getThunderTime();
        int rainTime = weatherData.getRainTime();
        boolean thundering = weatherData.isThundering();
        boolean raining = weatherData.isRaining();
        if (clearWeatherTime > 0) {
          clearWeatherTime--;
          thunderTime = thundering ? 0 : 1;
          rainTime = raining ? 0 : 1;
          thundering = false;
          raining = false;
        } else {
          if (thunderTime > 0) {
            thunderTime--;
            if (thunderTime == 0)
              thundering = !thundering; 
          } else if (thundering) {
            thunderTime = THUNDER_DURATION.sample(this.random);
          } else {
            thunderTime = THUNDER_DELAY.sample(this.random);
          } 
          if (rainTime > 0) {
            rainTime--;
            if (rainTime == 0)
              raining = !raining; 
          } else if (raining) {
            rainTime = RAIN_DURATION.sample(this.random);
          } else {
            rainTime = RAIN_DELAY.sample(this.random);
          } 
        } 
        weatherData.setThunderTime(thunderTime);
        weatherData.setRainTime(rainTime);
        weatherData.setClearWeatherTime(clearWeatherTime);
        weatherData.setThundering(thundering);
        weatherData.setRaining(raining);
      } 
      this.oThunderLevel = this.thunderLevel;
      if (weatherData.isThundering()) {
        this.thunderLevel += 0.01F;
      } else {
        this.thunderLevel -= 0.01F;
      } 
      this.thunderLevel = Mth.clamp(this.thunderLevel, 0.0F, 1.0F);
      this.oRainLevel = this.rainLevel;
      if (weatherData.isRaining()) {
        this.rainLevel += 0.01F;
      } else {
        this.rainLevel -= 0.01F;
      } 
      this.rainLevel = Mth.clamp(this.rainLevel, 0.0F, 1.0F);
    } 
    if (this.oRainLevel != this.rainLevel)
      this.server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, this.rainLevel), dimension()); 
    if (this.oThunderLevel != this.thunderLevel)
      this.server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, this.thunderLevel), dimension()); 
    if (wasRaining != isRaining()) {
      if (wasRaining) {
        this.server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.STOP_RAINING, 0.0F));
      } else {
        this.server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.START_RAINING, 0.0F));
      } 
      this.server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, this.rainLevel));
      this.server.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, this.thunderLevel));
    } 
  }
  
  @VisibleForTesting
  public void resetWeatherCycle() {
    WeatherData weatherData = getWeatherData();
    weatherData.setRainTime(0);
    weatherData.setRaining(false);
    weatherData.setThunderTime(0);
    weatherData.setThundering(false);
  }
  
  public void resetEmptyTime() {
    this.emptyTime = 0;
  }
  
  private void tickFluid(BlockPos pos, Fluid type) {
    BlockState blockState = getBlockState(pos);
    FluidState fluidState = blockState.getFluidState();
    if (fluidState.is(type))
      fluidState.tick(this, pos, blockState); 
  }
  
  private void tickBlock(BlockPos pos, Block type) {
    BlockState state = getBlockState(pos);
    if (state.is(type))
      state.tick(this, pos, this.random); 
  }
  
  public void tickNonPassenger(Entity entity) {
    entity.setOldPosAndRot();
    ProfilerFiller profiler = Profiler.get();
    entity.tickCount++;
    Objects.requireNonNull(entity.typeHolder());
    profiler.push(entity.typeHolder()::getRegisteredName);
    profiler.incrementCounter("tickNonPassenger");
    entity.tick();
    profiler.pop();
    for (Entity passenger : entity.getPassengers())
      tickPassenger(entity, passenger); 
  }
  
  private void tickPassenger(Entity vehicle, Entity entity) {
    if (entity.isRemoved() || entity.getVehicle() != vehicle) {
      entity.stopRiding();
      return;
    } 
    if (!(entity instanceof Player) && !this.entityTickList.contains(entity))
      return; 
    entity.setOldPosAndRot();
    entity.tickCount++;
    ProfilerFiller profiler = Profiler.get();
    Objects.requireNonNull(entity.typeHolder());
    profiler.push(entity.typeHolder()::getRegisteredName);
    profiler.incrementCounter("tickPassenger");
    entity.rideTick();
    profiler.pop();
    for (Entity passenger : entity.getPassengers())
      tickPassenger(entity, passenger); 
  }
  
  public void updateNeighboursOnBlockSet(BlockPos pos, BlockState oldState) {
    BlockState blockState = getBlockState(pos);
    Block newBlock = blockState.getBlock();
    boolean blockChanged = !oldState.is(newBlock);
    if (blockChanged)
      oldState.affectNeighborsAfterRemoval(this, pos, false); 
    updateNeighborsAt(pos, blockState.getBlock());
    if (blockState.hasAnalogOutputSignal())
      updateNeighbourForOutputSignal(pos, newBlock); 
  }
  
  public boolean mayInteract(Entity entity, BlockPos pos) {
    if (entity instanceof Player) {
      Player player = (Player)entity;
      return (!this.server.isUnderSpawnProtection(this, pos, player) && getWorldBorder().isWithinBounds(pos));
    } 
  }
  
  public void save(ProgressListener progressListener, boolean flush, boolean noSave) {
    ServerChunkCache chunkSource = getChunkSource();
    if (noSave)
      return; 
    if (progressListener != null)
      progressListener.progressStartNoAbort(Component.translatable("menu.savingLevel")); 
    saveLevelData(flush);
    if (progressListener != null)
      progressListener.progressStage(Component.translatable("menu.savingChunks")); 
    chunkSource.save(flush);
    if (flush) {
      this.entityManager.saveAll();
    } else {
      this.entityManager.autoSave();
    } 
  }
  
  private void saveLevelData(boolean sync) {
    SavedDataStorage savedDataStorage = getChunkSource().getDataStorage();
    if (sync) {
      savedDataStorage.saveAndJoin();
    } else {
      savedDataStorage.scheduleSave();
    } 
  }
  
  public <T extends Entity> List<? extends T> getEntities(EntityTypeTest<Entity, T> type, Predicate<? super T> selector) {
    List<T> result = Lists.newArrayList();
    getEntities(type, selector, result);
    return result;
  }
  
  public <T extends Entity> void getEntities(EntityTypeTest<Entity, T> type, Predicate<? super T> selector, List<? super T> result) {
    getEntities(type, selector, result, Integer.MAX_VALUE);
  }
  
  public <T extends Entity> void getEntities(EntityTypeTest<Entity, T> type, Predicate<? super T> selector, List<? super T> result, int maxResults) {
    getEntities().get((EntityTypeTest)type, entity -> {
          if (selector.test(entity)) {
            result.add(entity);
            if (result.size() >= maxResults)
              return AbortableIterationConsumer.Continuation.ABORT; 
          } 
          return AbortableIterationConsumer.Continuation.CONTINUE;
        });
  }
  
  public List<? extends EnderDragon> getDragons() {
    return getEntities(EntityTypes.ENDER_DRAGON, LivingEntity::isAlive);
  }
  
  public List<ServerPlayer> getPlayers(Predicate<? super ServerPlayer> selector) {
    return getPlayers(selector, Integer.MAX_VALUE);
  }
  
  public List<ServerPlayer> getPlayers(Predicate<? super ServerPlayer> selector, int maxResults) {
    List<ServerPlayer> result = Lists.newArrayList();
    for (ServerPlayer player : this.players) {
      if (selector.test(player)) {
        result.add(player);
        if (result.size() >= maxResults)
          return result; 
      } 
    } 
    return result;
  }
  
  public ServerPlayer getRandomPlayer() {
    List<ServerPlayer> players = getPlayers(LivingEntity::isAlive);
    if (players.isEmpty())
      return null; 
    return players.get(this.random.nextInt(players.size()));
  }
  
  public boolean addFreshEntity(Entity entity) {
    return addEntity(entity);
  }
  
  public boolean addWithUUID(Entity entity) {
    return addEntity(entity);
  }
  
  public void addDuringTeleport(Entity entity) {
    if (entity instanceof ServerPlayer) {
      ServerPlayer player = (ServerPlayer)entity;
      addPlayer(player);
    } else {
      addEntity(entity);
    } 
  }
  
  public void addNewPlayer(ServerPlayer player) {
    addPlayer(player);
  }
  
  public void addRespawnedPlayer(ServerPlayer player) {
    addPlayer(player);
  }
  
  private void addPlayer(ServerPlayer player) {
    Entity existing = getEntity(player.getUUID());
    if (existing != null) {
      LOGGER.warn("Force-added player with duplicate UUID {}", player.getUUID());
      existing.unRide();
      removePlayerImmediately((ServerPlayer)existing, Entity.RemovalReason.DISCARDED);
    } 
    this.entityManager.addNewEntity(player);
  }
  
  private boolean addEntity(Entity entity) {
    if (entity.isRemoved()) {
      LOGGER.warn("Tried to add entity {} but it was marked as removed already", entity.typeHolder().getRegisteredName());
      return false;
    } 
    return this.entityManager.addNewEntity(entity);
  }
  
  public boolean tryAddFreshEntityWithPassengers(Entity entity) {
    Objects.requireNonNull(this.entityManager);
    if (entity.getSelfAndPassengers().map(Entity::getUUID).anyMatch(this.entityManager::isLoaded))
      return false; 
    addFreshEntityWithPassengers(entity);
    return true;
  }
  
  public void unload(LevelChunk levelChunk) {
    levelChunk.clearAllBlockEntities();
    levelChunk.unregisterTickContainerFromLevel(this);
    this.debugSynchronizers.dropChunk(levelChunk.getPos());
  }
  
  public void removePlayerImmediately(ServerPlayer player, Entity.RemovalReason reason) {
    player.remove(reason);
  }
  
  public void destroyBlockProgress(int id, BlockPos blockPos, int progress) {
    for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
      if (player.level() != this || player.getId() == id)
        continue; 
      double xd = (double)blockPos.getX() - player.getX();
      double yd = (double)blockPos.getY() - player.getY();
      double zd = (double)blockPos.getZ() - player.getZ();
      if (xd * xd + yd * yd + zd * zd < 1024.0D)
        player.connection.send(new ClientboundBlockDestructionPacket(id, blockPos, progress)); 
    } 
  }
  
  public void playSeededSound(Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
    Player player = (Player)except;
    this.server.getPlayerList().broadcast((except instanceof Player) ? player : null, x, y, z, (double)sound.value().getRange(volume), dimension(), new ClientboundSoundPacket(sound, source, x, y, z, volume, pitch, seed));
  }
  
  public void playSeededSound(Entity except, Entity sourceEntity, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
    Player player = (Player)except;
    this.server.getPlayerList().broadcast((except instanceof Player) ? player : null, sourceEntity.getX(), sourceEntity.getY(), sourceEntity.getZ(), (double)sound.value().getRange(volume), dimension(), new ClientboundSoundEntityPacket(sound, source, sourceEntity, volume, pitch, seed));
  }
  
  public void globalLevelEvent(int type, BlockPos pos, int data) {
    if (getGameRules().get(GameRules.GLOBAL_SOUND_EVENTS)) {
      this.server.getPlayerList().getPlayers().forEach(player -> {
            Vec3 soundPos;
            if (player.level() == this) {
              Vec3 centerOfBlock = Vec3.atCenterOf(pos);
              if (player.distanceToSqr(centerOfBlock) < (double)Mth.square(32)) {
                soundPos = centerOfBlock;
              } else {
                Vec3 directionToEvent = centerOfBlock.subtract(player.position()).normalize();
                soundPos = player.position().add(directionToEvent.scale(32.0D));
              } 
            } else {
              soundPos = player.position();
            } 
            player.connection.send(new ClientboundLevelEventPacket(type, BlockPos.containing(soundPos), data, true));
          });
    } else {
      levelEvent(null, type, pos, data);
    } 
  }
  
  public void levelEvent(Entity source, int type, BlockPos pos, int data) {
    Player player = (Player)source;
    this.server.getPlayerList().broadcast((source instanceof Player) ? player : null, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), 64.0D, dimension(), new ClientboundLevelEventPacket(type, pos, data, false));
  }
  
  public int getLogicalHeight() {
    return dimensionType().logicalHeight();
  }
  
  public void gameEvent(Holder<GameEvent> gameEvent, Vec3 position, GameEvent.Context context) {
    this.gameEventDispatcher.post(gameEvent, position, context);
  }
  
  public void sendBlockUpdated(BlockPos pos, BlockState old, BlockState current, int updateFlags) {
    if (this.isUpdatingNavigations) {
      String message = "recursive call to sendBlockUpdated";
      Util.logAndPauseIfInIde("recursive call to sendBlockUpdated", new IllegalStateException("recursive call to sendBlockUpdated"));
    } 
    getChunkSource().blockChanged(pos);
    this.pathTypesByPosCache.invalidate(pos);
    VoxelShape oldShape = old.getCollisionShape(this, pos);
    VoxelShape newShape = current.getCollisionShape(this, pos);
    if (!Shapes.joinIsNotEmpty(oldShape, newShape, BooleanOp.NOT_SAME))
      return; 
    ObjectArrayList<PathNavigation> objectArrayList = new ObjectArrayList();
    for (Mob navigatingMob : this.navigatingMobs) {
      PathNavigation pathNavigation = navigatingMob.getNavigation();
      if (pathNavigation.shouldRecomputePath(pos))
        objectArrayList.add(pathNavigation); 
    } 
    try {
      this.isUpdatingNavigations = true;
      for (PathNavigation navigation : objectArrayList)
        navigation.recomputePath(); 
    } finally {
      this.isUpdatingNavigations = false;
    } 
  }
  
  public void updateNeighborsAt(BlockPos pos, Block sourceBlock) {
    updateNeighborsAt(pos, sourceBlock, ExperimentalRedstoneUtils.initialOrientation(this, null, null));
  }
  
  public void updateNeighborsAt(BlockPos pos, Block sourceBlock, Orientation orientation) {
    this.neighborUpdater.updateNeighborsAtExceptFromFacing(pos, sourceBlock, null, orientation);
  }
  
  public void updateNeighborsAtExceptFromFacing(BlockPos pos, Block blockObject, Direction skipDirection, Orientation orientation) {
    this.neighborUpdater.updateNeighborsAtExceptFromFacing(pos, blockObject, skipDirection, orientation);
  }
  
  public void neighborChanged(BlockPos pos, Block changedBlock, Orientation orientation) {
    this.neighborUpdater.neighborChanged(pos, changedBlock, orientation);
  }
  
  public void neighborChanged(BlockState state, BlockPos pos, Block changedBlock, Orientation orientation, boolean movedByPiston) {
    this.neighborUpdater.neighborChanged(state, pos, changedBlock, orientation, movedByPiston);
  }
  
  public void broadcastEntityEvent(Entity entity, byte event) {
    getChunkSource().sendToTrackingPlayersAndSelf(entity, new ClientboundEntityEventPacket(entity, event));
  }
  
  public void broadcastDamageEvent(Entity entity, DamageSource source) {
    getChunkSource().sendToTrackingPlayersAndSelf(entity, new ClientboundDamageEventPacket(entity, source));
  }
  
  public ServerChunkCache getChunkSource() {
    return this.chunkSource;
  }
  
  public void explode(Entity source, DamageSource damageSource, ExplosionDamageCalculator damageCalculator, double x, double y, double z, float r, boolean fire, Level.ExplosionInteraction interactionType, ParticleOptions smallExplosionParticles, ParticleOptions largeExplosionParticles, WeightedList<ExplosionParticleInfo> blockParticles, Holder<SoundEvent> explosionSound) {
    assert false : "Decompilation failed at line #1186 -> offsets [0, 118]";
    assert false : "Decompilation failed at line #1187 -> offsets [54]";
    assert false : "Decompilation failed at line #1188 -> offsets [60]";
    assert false : "Decompilation failed at line #1189 -> offsets [70]";
    assert false : "Decompilation failed at line #1190 -> offsets [89]";
    assert false : "Decompilation failed at line #1191 -> offsets [99]";
    assert false : "Decompilation failed at line #1192 -> offsets [105]";
    assert false : "Decompilation failed at line #1193 -> offsets [115]";
    assert false : "Decompilation failed at line #1196 -> offsets [120]";
    assert false : "Decompilation failed at line #1197 -> offsets [135]";
    assert false : "Decompilation failed at line #1198 -> offsets [156]";
    assert false : "Decompilation failed at line #1200 -> offsets [163]";
    assert false : "Decompilation failed at line #1202 -> offsets [180]";
    assert false : "Decompilation failed at line #1203 -> offsets [213]";
    assert false : "Decompilation failed at line #1204 -> offsets [227]";
    assert false : "Decompilation failed at line #1205 -> offsets [247]";
    assert false : "Decompilation failed at line #1207 -> offsets [276]";
    assert false : "Decompilation failed at line #1208 -> offsets [279]";
  }
  
  private Explosion.BlockInteraction getDestroyType(GameRule<Boolean> gameRule) {
    return getGameRules().get(gameRule) ? Explosion.BlockInteraction.DESTROY_WITH_DECAY : Explosion.BlockInteraction.DESTROY;
  }
  
  public void blockEvent(BlockPos pos, Block block, int b0, int b1) {
    this.blockEvents.add(new BlockEventData(pos, block, b0, b1));
  }
  
  private void runBlockEvents() {
    this.blockEventsToReschedule.clear();
    while (!this.blockEvents.isEmpty()) {
      BlockEventData eventData = (BlockEventData)this.blockEvents.removeFirst();
      if (shouldTickBlocksAt(eventData.pos())) {
        if (doBlockEvent(eventData))
          this.server.getPlayerList().broadcast(null, (double)eventData.pos().getX(), (double)eventData.pos().getY(), (double)eventData.pos().getZ(), 64.0D, dimension(), new ClientboundBlockEventPacket(eventData.pos(), eventData.block(), eventData.paramA(), eventData.paramB())); 
        continue;
      } 
      this.blockEventsToReschedule.add(eventData);
    } 
    this.blockEvents.addAll(this.blockEventsToReschedule);
  }
  
  private boolean doBlockEvent(BlockEventData eventData) {
    BlockState state = getBlockState(eventData.pos());
    if (state.is(eventData.block()))
      return state.triggerEvent(this, eventData.pos(), eventData.paramA(), eventData.paramB()); 
    return false;
  }
  
  public LevelTicks<Block> getBlockTicks() {
    return this.blockTicks;
  }
  
  public LevelTicks<Fluid> getFluidTicks() {
    return this.fluidTicks;
  }
  
  public MinecraftServer getServer() {
    return this.server;
  }
  
  public PortalForcer getPortalForcer() {
    return this.portalForcer;
  }
  
  public StructureTemplateManager getStructureManager() {
    return this.server.getStructureManager();
  }
  
  public <T extends ParticleOptions> int sendParticles(T particle, double x, double y, double z, int count, double xDist, double yDist, double zDist, double speed) {
    return sendParticles(particle, false, false, x, y, z, count, xDist, yDist, zDist, speed);
  }
  
  public <T extends ParticleOptions> int sendParticles(T particle, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, int count, double xDist, double yDist, double zDist, double speed) {
    ClientboundLevelParticlesPacket packet = new ClientboundLevelParticlesPacket(particle, overrideLimiter, alwaysShow, x, y, z, (float)xDist, (float)yDist, (float)zDist, (float)speed, count);
    int result = 0;
    for (int i = 0; i < this.players.size(); i++) {
      ServerPlayer player = this.players.get(i);
      if (sendParticles(player, overrideLimiter, x, y, z, packet))
        result++; 
    } 
    return result;
  }
  
  public <T extends ParticleOptions> boolean sendParticles(ServerPlayer player, T particle, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, int count, double xDist, double yDist, double zDist, double speed) {
    Packet<?> packet = new ClientboundLevelParticlesPacket(particle, overrideLimiter, alwaysShow, x, y, z, (float)xDist, (float)yDist, (float)zDist, (float)speed, count);
    return sendParticles(player, overrideLimiter, x, y, z, packet);
  }
  
  private boolean sendParticles(ServerPlayer player, boolean overrideLimiter, double x, double y, double z, Packet<?> packet) {
    if (player.level() != this)
      return false; 
    BlockPos pos = player.blockPosition();
    if (pos.closerToCenterThan(new Vec3(x, y, z), overrideLimiter ? 512.0D : 32.0D)) {
      player.connection.send(packet);
      return true;
    } 
    return false;
  }
  
  public Entity getEntity(int id) {
    return getEntities().get(id);
  }
  
  public Entity getEntityInAnyDimension(UUID uuid) {
    Entity entity = getEntity(uuid);
    if (entity != null)
      return entity; 
    for (ServerLevel otherLevel : getServer().getAllLevels()) {
      if (otherLevel == this)
        continue; 
      Entity otherEntity = otherLevel.getEntity(uuid);
      if (otherEntity != null)
        return otherEntity; 
    } 
    return null;
  }
  
  public Player getPlayerInAnyDimension(UUID uuid) {
    return getServer().getPlayerList().getPlayer(uuid);
  }
  
  @Deprecated
  public Entity getEntityOrPart(int id) {
    Entity entity = getEntities().get(id);
    if (entity != null)
      return entity; 
    return (Entity)this.dragonParts.get(id);
  }
  
  public Collection<EnderDragonPart> dragonParts() {
    return (Collection<EnderDragonPart>)this.dragonParts.values();
  }
  
  public BlockPos findNearestMapStructure(TagKey<Structure> structureTag, BlockPos origin, int maxSearchRadius, boolean createReference) {
    Optional<HolderSet.Named<Structure>> tag = registryAccess().<Structure>lookupOrThrow(Registries.STRUCTURE).get(structureTag);
    if (tag.isEmpty())
      return null; 
    Pair<BlockPos, Holder<Structure>> result = getChunkSource().getGenerator().findNearestMapStructure(this, tag.get(), origin, maxSearchRadius, createReference);
    return (result != null) ? (BlockPos)result.getFirst() : null;
  }
  
  public Pair<BlockPos, Holder<Biome>> findClosestBiome3d(Predicate<Holder<Biome>> biomeTest, BlockPos origin, int maxSearchRadius, int sampleResolutionHorizontal, int sampleResolutionVertical) {
    return getChunkSource().getGenerator().getBiomeSource().findClosestBiome3d(origin, maxSearchRadius, sampleResolutionHorizontal, sampleResolutionVertical, biomeTest, getChunkSource().randomState().sampler(), this);
  }
  
  public WorldBorder getWorldBorder() {
    WorldBorder worldBorder = getDataStorage().<WorldBorder>computeIfAbsent(WorldBorder.TYPE);
    worldBorder.applyInitialSettings(this.levelData.getGameTime());
    return worldBorder;
  }
  
  public RecipeManager recipeAccess() {
    return this.server.getRecipeManager();
  }
  
  public TickRateManager tickRateManager() {
    return this.server.tickRateManager();
  }
  
  public boolean noSave() {
    return this.noSave;
  }
  
  public SavedDataStorage getDataStorage() {
    return getChunkSource().getDataStorage();
  }
  
  public MapItemSavedData getMapData(MapId id) {
    return getServer().getDataStorage().<MapItemSavedData>get(MapItemSavedData.type(id));
  }
  
  public void setMapData(MapId id, MapItemSavedData data) {
    getServer().getDataStorage().set(MapItemSavedData.type(id), data);
  }
  
  public MapId getFreeMapId() {
    return getServer().getDataStorage().<MapIndex>computeIfAbsent(MapIndex.TYPE).getNextMapId();
  }
  
  public void setRespawnData(LevelData.RespawnData respawnData) {
    getServer().setRespawnData(respawnData);
  }
  
  public LevelData.RespawnData getRespawnData() {
    return getServer().getRespawnData();
  }
  
  public LongSet getForceLoadedChunks() {
    return this.chunkSource.getForceLoadedChunks();
  }
  
  public boolean setChunkForced(int chunkX, int chunkZ, boolean forced) {
    boolean updated = this.chunkSource.updateChunkForced(new ChunkPos(chunkX, chunkZ), forced);
    if (forced && updated)
      getChunk(chunkX, chunkZ); 
    return updated;
  }
  
  public List<ServerPlayer> players() {
    return this.players;
  }
  
  public void updatePOIOnBlockStateChange(BlockPos pos, BlockState oldState, BlockState newState) {
    Optional<Holder<PoiType>> oldType = PoiTypes.forState(oldState);
    Optional<Holder<PoiType>> newType = PoiTypes.forState(newState);
    if (Objects.equals(oldType, newType))
      return; 
    BlockPos immutable = pos.immutable();
    oldType.ifPresent(poiType -> getServer().execute(() -> {
            getPoiManager().remove(immutable);
            this.debugSynchronizers.dropPoi(immutable);
          }));
    newType.ifPresent(poiType -> getServer().execute(() -> {
            PoiRecord record = getPoiManager().add(immutable, poiType);
            if (record != null)
              this.debugSynchronizers.registerPoi(record); 
          }));
  }
  
  public PoiManager getPoiManager() {
    return getChunkSource().getPoiManager();
  }
  
  public boolean isVillage(BlockPos pos) {
    return isCloseToVillage(pos, 1);
  }
  
  public boolean isVillage(SectionPos sectionPos) {
    return isVillage(sectionPos.center());
  }
  
  public boolean isCloseToVillage(BlockPos pos, int sectionDistance) {
    if (sectionDistance > 6)
      return false; 
    return (sectionsToVillage(SectionPos.of(pos)) <= sectionDistance);
  }
  
  public int sectionsToVillage(SectionPos pos) {
    return getPoiManager().sectionsToVillage(pos);
  }
  
  public Raids getRaids() {
    return this.raids;
  }
  
  public Raid getRaidAt(BlockPos pos) {
    return this.raids.getNearbyRaid(pos, 9216);
  }
  
  public boolean isRaided(BlockPos pos) {
    return (getRaidAt(pos) != null);
  }
  
  public void onReputationEvent(ReputationEventType type, Entity source, ReputationEventHandler target) {
    target.onReputationEventFrom(type, source);
  }
  
  public void saveDebugReport(Path rootDir) throws IOException {
    ChunkMap chunkMap = (getChunkSource()).chunkMap;
    try (Writer output = Files.newBufferedWriter(rootDir.resolve("stats.txt"))) {
      output.write(String.format(Locale.ROOT, "spawning_chunks: %d\n", chunkMap.getDistanceManager().getNaturalSpawnChunkCount()));
      NaturalSpawner.SpawnState lastSpawnState = getChunkSource().getLastSpawnState();
      if (lastSpawnState != null)
        for (ObjectIterator<Object2IntMap.Entry<MobCategory>> objectIterator = lastSpawnState.getMobCategoryCounts().object2IntEntrySet().iterator(); objectIterator.hasNext(); ) {
          Object2IntMap.Entry<MobCategory> entry = objectIterator.next();
          output.write(String.format(Locale.ROOT, "spawn_count.%s: %d\n", ((MobCategory)entry.getKey()).getName(), entry.getIntValue()));
        }  
      output.write(String.format(Locale.ROOT, "entities: %s\n", this.entityManager.gatherStats()));
      output.write(String.format(Locale.ROOT, "block_entity_tickers: %d\n", this.blockEntityTickers.size()));
      output.write(String.format(Locale.ROOT, "block_ticks: %d\n", getBlockTicks().count()));
      output.write(String.format(Locale.ROOT, "fluid_ticks: %d\n", getFluidTicks().count()));
      output.write("distance_manager: " + chunkMap.getDistanceManager().getDebugStatus() + "\n");
      output.write(String.format(Locale.ROOT, "pending_tasks: %d\n", getChunkSource().getPendingTasksCount()));
    } 
    CrashReport test = new CrashReport("Level dump", new Exception("dummy"));
    fillReportDetails(test);
    try (Writer output = Files.newBufferedWriter(rootDir.resolve("example_crash.txt"))) {
      writer1.write(test.getFriendlyReport(ReportType.TEST));
    } 
    Path chunks = rootDir.resolve("chunks.csv");
    try (Writer output = Files.newBufferedWriter(chunks)) {
      chunkMap.dumpChunks(writer2);
    } 
    Path entityChunks = rootDir.resolve("entity_chunks.csv");
    try (Writer output = Files.newBufferedWriter(entityChunks)) {
      this.entityManager.dumpSections(writer3);
    } 
    Path entities = rootDir.resolve("entities.csv");
    try (Writer output = Files.newBufferedWriter(entities)) {
      dumpEntities(writer4, getEntities().getAll());
    } 
    Path blockEntities = rootDir.resolve("block_entities.csv");
    try (Writer output = Files.newBufferedWriter(blockEntities)) {
      dumpBlockEntityTickers(writer5);
    } 
  }
  
  private static void dumpEntities(Writer output, Iterable<Entity> entities) throws IOException {
    CsvOutput csvOutput = CsvOutput.builder()
      .addColumn("x")
      .addColumn("y")
      .addColumn("z")
      .addColumn("uuid")
      .addColumn("type")
      .addColumn("alive")
      .addColumn("display_name")
      .addColumn("custom_name")
      .build(output);
    for (Entity entity : entities) {
      Component customName = entity.getCustomName();
      Component displayName = entity.getDisplayName();
      csvOutput.writeRow(
          entity.getX(), 
          entity.getY(), 
          entity.getZ(), 
          entity.getUUID(), 
          entity.typeHolder().getRegisteredName(), 
          entity.isAlive(), 
          displayName.getString(), 
          (customName != null) ? customName.getString() : null);
    } 
  }
  
  private void dumpBlockEntityTickers(Writer output) throws IOException {
    CsvOutput csvOutput = CsvOutput.builder()
      .addColumn("x")
      .addColumn("y")
      .addColumn("z")
      .addColumn("type")
      .build(output);
    for (TickingBlockEntity ticker : this.blockEntityTickers) {
      BlockPos blockPos = ticker.getPos();
      csvOutput.writeRow(
          blockPos.getX(), 
          blockPos.getY(), 
          blockPos.getZ(), 
          ticker.getType());
    } 
  }
  
  @VisibleForTesting
  public void clearBlockEvents(BoundingBox bb) {
    this.blockEvents.removeIf(e -> bb.isInside(e.pos()));
  }
  
  public Iterable<Entity> getAllEntities() {
    return getEntities().getAll();
  }
  
  public String toString() {
    return "ServerLevel[" + this.serverLevelData.getLevelName() + "]";
  }
  
  public boolean isFlat() {
    return this.server.getWorldData().isFlatWorld();
  }
  
  public long getSeed() {
    return this.server.getWorldGenSettings().options().seed();
  }
  
  public EnderDragonFight getDragonFight() {
    return this.dragonFight;
  }
  
  public WeatherData getWeatherData() {
    return this.server.getWeatherData();
  }
  
  public ServerLevel getLevel() {
    return this;
  }
  
  @VisibleForTesting
  public String getWatchdogStats() {
    return String.format(Locale.ROOT, "players: %s, entities: %s [%s], block_entities: %d [%s], block_ticks: %d, fluid_ticks: %d, chunk_source: %s", 
        this.players.size(), 
        this.entityManager.gatherStats(), 
        getTypeCount(this.entityManager.getEntityGetter().getAll(), e -> e.typeHolder().getRegisteredName()), 
        this.blockEntityTickers.size(), 
        getTypeCount(this.blockEntityTickers, TickingBlockEntity::getType), 
        getBlockTicks().count(), 
        getFluidTicks().count(), 
        gatherChunkSourceStats());
  }
  
  private static <T> String getTypeCount(Iterable<T> values, Function<T, String> typeGetter) {
    try {
      Object2IntOpenHashMap<String> countByType = new Object2IntOpenHashMap();
      for (T e : (Iterable<T>)values) {
        String type = typeGetter.apply(e);
        countByType.addTo(type, 1);
      } 
      Comparator<Object2IntMap.Entry<String>> compareByCount = Comparator.comparingInt(Object2IntMap.Entry::getIntValue);
      return (String)countByType.object2IntEntrySet().stream()
        .sorted(compareByCount.reversed())
        .limit(5L)
        .map(e -> (String)e.getKey() + ":" + (String)e.getKey())
        .collect(Collectors.joining(","));
    } catch (Exception e) {
      return "";
    } 
  }
  
  protected LevelEntityGetter<Entity> getEntities() {
    return this.entityManager.getEntityGetter();
  }
  
  public void addLegacyChunkEntities(Stream<Entity> loaded) {
    this.entityManager.addLegacyChunkEntities(loaded);
  }
  
  public void addWorldGenChunkEntities(Stream<Entity> loaded) {
    this.entityManager.addWorldGenChunkEntities(loaded);
  }
  
  public void startTickingChunk(LevelChunk levelChunk) {
    levelChunk.unpackTicks(getGameTime());
  }
  
  public void onStructureStartsAvailable(ChunkAccess chunk) {
    this.server.execute(() -> this.structureCheck.onStructureLoad(chunk.getPos(), chunk.getAllStarts()));
  }
  
  public PathTypeCache getPathTypeCache() {
    return this.pathTypesByPosCache;
  }
  
  public void waitForEntities(ChunkPos centerChunk, int radius) {
    List<ChunkPos> chunks = ChunkPos.rangeClosed(centerChunk, radius).toList();
    this.server.managedBlock(() -> {
          this.entityManager.processPendingLoads();
          for (ChunkPos chunk : (Iterable<ChunkPos>)chunks) {
            if (!areEntitiesLoaded(chunk.pack()))
              return false; 
          } 
          return true;
        });
  }
  
  public boolean isSpawningMonsters() {
    return (getGameRules().get(GameRules.SPAWN_MOBS) && getGameRules().get(GameRules.SPAWN_MONSTERS));
  }
  
  private final class EntityCallbacks implements LevelCallback<Entity> {
    public void onCreated(Entity entity) {
      if (entity instanceof WaypointTransmitter) {
        WaypointTransmitter waypoint = (WaypointTransmitter)entity;
        if (waypoint.isTransmittingWaypoint())
          ServerLevel.this.getWaypointManager().trackWaypoint(waypoint); 
      } 
    }
    
    public void onDestroyed(Entity entity) {
      if (entity instanceof WaypointTransmitter) {
        WaypointTransmitter waypoint = (WaypointTransmitter)entity;
        ServerLevel.this.getWaypointManager().untrackWaypoint(waypoint);
      } 
      ServerLevel.this.getScoreboard().entityRemoved(entity);
    }
    
    public void onTickingStart(Entity entity) {
      ServerLevel.this.entityTickList.add(entity);
    }
    
    public void onTickingEnd(Entity entity) {
      ServerLevel.this.entityTickList.remove(entity);
    }
    
    public void onTrackingStart(Entity entity) {
      ServerLevel.this.getChunkSource().addEntity(entity);
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        ServerLevel.this.players.add(player);
        if (player.isReceivingWaypoints())
          ServerLevel.this.getWaypointManager().addPlayer(player); 
        ServerLevel.this.updateSleepingPlayerList();
      } 
      if (entity instanceof WaypointTransmitter) {
        WaypointTransmitter waypoint = (WaypointTransmitter)entity;
        if (waypoint.isTransmittingWaypoint())
          ServerLevel.this.getWaypointManager().trackWaypoint(waypoint); 
      } 
      if (entity instanceof Mob) {
        Mob mob = (Mob)entity;
        if (ServerLevel.this.isUpdatingNavigations) {
          String message = "onTrackingStart called during navigation iteration";
          Util.logAndPauseIfInIde("onTrackingStart called during navigation iteration", new IllegalStateException("onTrackingStart called during navigation iteration"));
        } 
        ServerLevel.this.navigatingMobs.add(mob);
      } 
      if (entity instanceof EnderDragon) {
        EnderDragon dragon = (EnderDragon)entity;
        for (EnderDragonPart subEntity : dragon.getSubEntities())
          ServerLevel.this.dragonParts.put(subEntity.getId(), subEntity); 
      } 
      entity.updateDynamicGameEventListener(DynamicGameEventListener::add);
    }
    
    public void onTrackingEnd(Entity entity) {
      ServerLevel.this.getChunkSource().removeEntity(entity);
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        ServerLevel.this.players.remove(player);
        ServerLevel.this.getWaypointManager().removePlayer(player);
        ServerLevel.this.updateSleepingPlayerList();
      } 
      if (entity instanceof Mob) {
        Mob mob = (Mob)entity;
        if (ServerLevel.this.isUpdatingNavigations) {
          String message = "onTrackingStart called during navigation iteration";
          Util.logAndPauseIfInIde("onTrackingStart called during navigation iteration", new IllegalStateException("onTrackingStart called during navigation iteration"));
        } 
        ServerLevel.this.navigatingMobs.remove(mob);
      } 
      if (entity instanceof EnderDragon) {
        EnderDragon dragon = (EnderDragon)entity;
        for (EnderDragonPart subEntity : dragon.getSubEntities())
          ServerLevel.this.dragonParts.remove(subEntity.getId()); 
      } 
      entity.updateDynamicGameEventListener(DynamicGameEventListener::remove);
      ServerLevel.this.debugSynchronizers.dropEntity(entity);
    }
    
    public void onSectionChange(Entity entity) {
      entity.updateDynamicGameEventListener(DynamicGameEventListener::move);
    }
  }
  
  public void close() throws IOException {
    super.close();
    this.entityManager.close();
  }
  
  public String gatherChunkSourceStats() {
    return "Chunks[S] W: " + this.chunkSource.gatherStats() + " E: " + this.entityManager.gatherStats();
  }
  
  public boolean areEntitiesLoaded(long chunkKey) {
    return this.entityManager.areEntitiesLoaded(chunkKey);
  }
  
  public boolean isPositionTickingWithEntitiesLoaded(long key) {
    return (areEntitiesLoaded(key) && this.chunkSource.isPositionTicking(key));
  }
  
  public boolean isPositionEntityTicking(BlockPos pos) {
    return (this.entityManager.canPositionTick(pos) && this.chunkSource.chunkMap.getDistanceManager().inEntityTickingRange(ChunkPos.pack(pos)));
  }
  
  public boolean areEntitiesActuallyLoadedAndTicking(ChunkPos pos) {
    return (this.entityManager.isTicking(pos) && this.entityManager.areEntitiesLoaded(pos.pack()));
  }
  
  public boolean anyPlayerCloseEnoughForSpawning(BlockPos pos) {
    return anyPlayerCloseEnoughForSpawning(ChunkPos.containing(pos));
  }
  
  public boolean anyPlayerCloseEnoughForSpawning(ChunkPos pos) {
    return this.chunkSource.chunkMap.anyPlayerCloseEnoughForSpawning(pos);
  }
  
  public boolean canSpreadFireAround(BlockPos pos) {
    int spreadRadius = getGameRules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
    return (spreadRadius == -1 || this.chunkSource.chunkMap.anyPlayerCloseEnoughTo(pos, spreadRadius));
  }
  
  public boolean canSpawnEntitiesInChunk(ChunkPos pos) {
    return (this.entityManager.canPositionTick(pos) && 
      getWorldBorder().isWithinBounds(pos));
  }
  
  public FeatureFlagSet enabledFeatures() {
    return this.server.getWorldData().enabledFeatures();
  }
  
  public PotionBrewing potionBrewing() {
    return this.server.potionBrewing();
  }
  
  public FuelValues fuelValues() {
    return this.server.fuelValues();
  }
  
  public GameRules getGameRules() {
    return this.server.getGameRules();
  }
  
  public CrashReportCategory fillReportDetails(CrashReport report) {
    CrashReportCategory category = super.fillReportDetails(report);
    WeatherData weatherData = getWeatherData();
    category.setDetail("Loaded entity count", (CrashReportDetail<String>)(() -> String.valueOf(this.entityManager.count())));
    category.setDetail("Server weather", (CrashReportDetail<String>)(() -> String.format(Locale.ROOT, "Rain time: %d (now: %b), thunder time: %d (now: %b)", weatherData.getRainTime(), isRaining(), weatherData.getThunderTime(), isThundering())));
    return category;
  }
  
  public int getSeaLevel() {
    return this.chunkSource.getGenerator().getSeaLevel();
  }
  
  public void onBlockEntityAdded(BlockEntity blockEntity) {
    super.onBlockEntityAdded(blockEntity);
    this.debugSynchronizers.registerBlockEntity(blockEntity);
  }
  
  public LevelDebugSynchronizers debugSynchronizers() {
    return this.debugSynchronizers;
  }
  
  public boolean isAllowedToEnterPortal(Level toLevel) {
    if (toLevel.dimension() == Level.NETHER)
      return getGameRules().get(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS); 
    return true;
  }
  
  public boolean isPvpAllowed() {
    return getGameRules().get(GameRules.PVP);
  }
  
  public boolean isCommandBlockEnabled() {
    return getGameRules().get(GameRules.COMMAND_BLOCKS_WORK);
  }
  
  public boolean isSpawnerBlockEnabled() {
    return getGameRules().get(GameRules.SPAWNER_BLOCKS_WORK);
  }
}
