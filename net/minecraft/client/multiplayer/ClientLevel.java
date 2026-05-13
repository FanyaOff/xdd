package net.minecraft.client.multiplayer;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Queues;
import com.google.common.collect.Sets;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.function.BooleanSupplier;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.SharedConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.ClientClockManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintCache;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.particle.FireworkParticles;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.EndFlashState;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.resources.sounds.DirectionalSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Cursor3D;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.profiling.Zone;
import net.minecraft.util.profiling.jfr.JvmProfiler;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTickList;
import net.minecraft.world.level.entity.LevelCallback;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.entity.TransientEntitySectionManager;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import org.slf4j.Logger;

public class ClientLevel extends Level implements BlockAndTintGetter, CacheSlot.Cleaner<ClientLevel> {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final Component DEFAULT_QUIT_MESSAGE = Component.translatable("multiplayer.status.quitting");
  
  private static final double FLUID_PARTICLE_SPAWN_OFFSET = 0.05D;
  
  private static final int NORMAL_LIGHT_UPDATES_PER_FRAME = 10;
  
  private static final int LIGHT_UPDATE_QUEUE_SIZE_THRESHOLD = 1000;
  
  private static final float RAIN_PARTICLES_PER_BLOCK = 0.225F;
  
  private static final int RAIN_RADIUS = 10;
  
  private final EntityTickList tickingEntities = new EntityTickList();
  
  private final TransientEntitySectionManager<Entity> entityStorage = new TransientEntitySectionManager<>(Entity.class, new EntityCallbacks());
  
  private final ClientPacketListener connection;
  
  private final LevelExtractor levelExtractor;
  
  private final LevelEventHandler levelEventHandler;
  
  private final ClientLevelData clientLevelData;
  
  private final TickRateManager tickRateManager;
  
  private final EndFlashState endFlashState;
  
  private final Minecraft minecraft = Minecraft.getInstance();
  
  private final List<AbstractClientPlayer> players = Lists.newArrayList();
  
  private final List<EnderDragonPart> dragonParts = Lists.newArrayList();
  
  private final Map<MapId, MapItemSavedData> mapData = Maps.newHashMap();
  
  private int skyFlashTime;
  
  private int rainSoundTime;
  
  private final Object2ObjectArrayMap<ColorResolver, BlockTintCache> tintCaches;
  
  private final ClientChunkCache chunkSource;
  
  private final Deque<Runnable> lightUpdateQueue;
  
  private int serverSimulationDistance;
  
  private final BlockStatePredictionHandler blockStatePredictionHandler;
  
  private final Set<BlockEntity> globallyRenderedBlockEntities;
  
  private final ClientExplosionTracker explosionTracker;
  
  private final WorldBorder worldBorder;
  
  private final EnvironmentAttributeSystem environmentAttributes;
  
  private final Int2ObjectMap<BlockDestructionProgress> destroyingBlocks;
  
  private final Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress;
  
  private final int seaLevel;
  
  public void handleBlockChangedAck(int sequence) {
    if (SharedConstants.DEBUG_BLOCK_BREAK)
      LOGGER.debug("ACK {}", Integer.valueOf(sequence)); 
    this.blockStatePredictionHandler.endPredictionsUpTo(sequence, this);
  }
  
  public void onBlockEntityAdded(BlockEntity blockEntity) {
    BlockEntityRenderer<BlockEntity, ?> renderer = this.minecraft.getBlockEntityRenderDispatcher().getRenderer(blockEntity);
    if (renderer != null && renderer.shouldRenderOffScreen())
      this.globallyRenderedBlockEntities.add(blockEntity); 
  }
  
  public Set<BlockEntity> getGloballyRenderedBlockEntities() {
    return this.globallyRenderedBlockEntities;
  }
  
  public void setServerVerifiedBlockState(BlockPos pos, BlockState blockState, int updateFlag) {
    if (!this.blockStatePredictionHandler.updateKnownServerState(pos, blockState))
      super.setBlock(pos, blockState, updateFlag, 512); 
  }
  
  public void syncBlockState(BlockPos pos, BlockState state, Vec3 playerPos) {
    BlockState oldState = getBlockState(pos);
    if (oldState != state) {
      setBlock(pos, state, 19);
      Player player = this.minecraft.player;
      if (playerPos != null && this == player.level() && player.isColliding(pos, state))
        player.absSnapTo(playerPos.x, playerPos.y, playerPos.z); 
    } 
  }
  
  BlockStatePredictionHandler getBlockStatePredictionHandler() {
    return this.blockStatePredictionHandler;
  }
  
  public boolean setBlock(BlockPos pos, BlockState blockState, int updateFlags, int updateLimit) {
    if (this.blockStatePredictionHandler.isPredicting()) {
      BlockState oldState = getBlockState(pos);
      boolean success = super.setBlock(pos, blockState, updateFlags, updateLimit);
      if (success)
        this.blockStatePredictionHandler.retainKnownServerState(pos, oldState, this.minecraft.player); 
      return success;
    } 
    return super.setBlock(pos, blockState, updateFlags, updateLimit);
  }
  
  private static final Set<Item> MARKER_PARTICLE_ITEMS = Set.of(Items.BARRIER, Items.LIGHT);
  
  public ClientLevel(ClientPacketListener connection, ClientLevelData levelData, ResourceKey<Level> dimension, Holder<DimensionType> dimensionType, int serverChunkRadius, int serverSimulationDistance, LevelExtractor levelExtractor, boolean isDebug, long biomeZoomSeed, int seaLevel) {
    super(levelData, dimension, connection.registryAccess(), dimensionType, true, isDebug, biomeZoomSeed, 1000000);
    this.tintCaches = Util.<Object2ObjectArrayMap<ColorResolver, BlockTintCache>>make(new Object2ObjectArrayMap(3), cache -> {
          cache.put(BiomeColors.GRASS_COLOR_RESOLVER, new BlockTintCache(pos -> calculateBlockTint(pos, BiomeColors.GRASS_COLOR_RESOLVER)));
          cache.put(BiomeColors.FOLIAGE_COLOR_RESOLVER, new BlockTintCache(pos -> calculateBlockTint(pos, BiomeColors.FOLIAGE_COLOR_RESOLVER)));
          cache.put(BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER, new BlockTintCache(pos -> calculateBlockTint(pos, BiomeColors.DRY_FOLIAGE_COLOR_RESOLVER)));
          cache.put(BiomeColors.WATER_COLOR_RESOLVER, new BlockTintCache(pos -> calculateBlockTint(pos, BiomeColors.WATER_COLOR_RESOLVER)));
        });
    this.lightUpdateQueue = Queues.newArrayDeque();
    this.blockStatePredictionHandler = new BlockStatePredictionHandler();
    this.globallyRenderedBlockEntities = new ReferenceOpenHashSet();
    this.explosionTracker = new ClientExplosionTracker();
    this.worldBorder = new WorldBorder();
    this.destroyingBlocks = new Int2ObjectOpenHashMap();
    this.destructionProgress = new Long2ObjectOpenHashMap();
    this.connection = connection;
    this.chunkSource = new ClientChunkCache(this, serverChunkRadius);
    this.tickRateManager = new TickRateManager();
    this.clientLevelData = levelData;
    this.levelExtractor = levelExtractor;
    this.seaLevel = seaLevel;
    this.levelEventHandler = new LevelEventHandler(this.minecraft, this);
    this.endFlashState = dimensionType.value().hasEndFlashes() ? new EndFlashState() : null;
    setRespawnData(LevelData.RespawnData.of(dimension, new BlockPos(8, 64, 8), 0.0F, 0.0F));
    this.serverSimulationDistance = serverSimulationDistance;
    this.environmentAttributes = addEnvironmentAttributeLayers(EnvironmentAttributeSystem.builder()).build();
    updateSkyBrightness();
  }
  
  private EnvironmentAttributeSystem.Builder addEnvironmentAttributeLayers(EnvironmentAttributeSystem.Builder environmentAttributes) {
    environmentAttributes.addDefaultLayers(this);
    int flashColor = ARGB.color(204, 204, 255);
    environmentAttributes.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (skyColor, cacheTickId) -> {
          if (getSkyFlashTime() > 0)
            return ARGB.srgbLerp(0.22F, skyColor.intValue(), flashColor); 
          return skyColor;
        });
    environmentAttributes.addTimeBasedLayer(EnvironmentAttributes.SKY_LIGHT_FACTOR, (skyFactor, cacheTickId) -> 
        (getSkyFlashTime() > 0) ? 1.0F : skyFactor);
    return environmentAttributes;
  }
  
  public void queueLightUpdate(Runnable update) {
    this.lightUpdateQueue.add(update);
  }
  
  public void pollLightUpdates() {
    int size = this.lightUpdateQueue.size();
    int lightUpdatesPerFrame = (size < 1000) ? Math.max(10, size / 10) : size;
    for (int i = 0; i < lightUpdatesPerFrame; i++) {
      Runnable update = this.lightUpdateQueue.poll();
      if (update != null) {
        update.run();
      } else {
        break;
      } 
    } 
  }
  
  public EndFlashState endFlashState() {
    return this.endFlashState;
  }
  
  public void tick(BooleanSupplier haveTime) {
    updateSkyBrightness();
    if (tickRateManager().runsNormally()) {
      getWorldBorder().tick();
      tickTime();
      tickWeatherEffects();
      removeBlockBreakingProgress();
    } 
    if (this.skyFlashTime > 0)
      setSkyFlashTime(this.skyFlashTime - 1); 
    if (this.endFlashState != null) {
      this.endFlashState.tick(getDefaultClockTime());
      if (this.endFlashState.flashStartedThisTick() && !(this.minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.WinScreen))
        this.minecraft.getSoundManager().playDelayed(new DirectionalSoundInstance(SoundEvents.WEATHER_END_FLASH, SoundSource.WEATHER, this.random, this.minecraft.gameRenderer.mainCamera(), this.endFlashState.getXAngle(), this.endFlashState.getYAngle()), 30); 
    } 
    this.explosionTracker.tick(this);
    try (Zone ignored = Profiler.get().zone("blocks")) {
      this.chunkSource.tick(haveTime, true);
    } 
    JvmProfiler.INSTANCE.onClientTick(this.minecraft.getFps());
    environmentAttributes().invalidateTickCache();
  }
  
  public void tickWeatherEffects() {
    ParticleStatus particleStatus = this.minecraft.options.particles().get();
    int weatherRadius = this.minecraft.options.weatherRadius().get();
    float rainLevel = getRainLevel(1.0F);
    if (rainLevel <= 0.0F)
      return; 
    RandomSource random = RandomSource.createThreadLocalInstance(getGameTime() * 312987231L);
    BlockPos cameraPosition = BlockPos.containing(this.minecraft.gameRenderer.mainCamera().position());
    BlockPos rainParticlePosition = null;
    int weatherDiameter = 2 * weatherRadius + 1;
    int weatherArea = weatherDiameter * weatherDiameter;
    int rainParticles = (int)(0.225F * (float)weatherArea * rainLevel * rainLevel) / ((particleStatus == ParticleStatus.DECREASED) ? 2 : 1);
    for (int ii = 0; ii < rainParticles; ii++) {
      int x = random.nextInt(weatherDiameter) - weatherRadius;
      int z = random.nextInt(weatherDiameter) - weatherRadius;
      BlockPos heightmapPosition = getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, cameraPosition.offset(x, 0, z));
      if (heightmapPosition.getY() > getMinY() && heightmapPosition.getY() <= cameraPosition.getY() + 10 && heightmapPosition.getY() >= cameraPosition.getY() - 10)
        if (getPrecipitationAt(heightmapPosition) == Biome.Precipitation.RAIN) {
          rainParticlePosition = heightmapPosition.below();
          if (particleStatus == ParticleStatus.MINIMAL)
            break; 
          double blockX = random.nextDouble();
          double blockZ = random.nextDouble();
          BlockState block = getBlockState(rainParticlePosition);
          FluidState fluid = getFluidState(rainParticlePosition);
          VoxelShape blockShape = block.getCollisionShape(this, rainParticlePosition);
          double blockTop = blockShape.max(Direction.Axis.Y, blockX, blockZ);
          double fluidTop = (double)fluid.getHeight(this, rainParticlePosition);
          double particleY = Math.max(blockTop, fluidTop);
          ParticleOptions particleType = (fluid.is(FluidTags.LAVA) || block.is(Blocks.MAGMA_BLOCK) || CampfireBlock.isLitCampfire(block)) ? ParticleTypes.SMOKE : ParticleTypes.RAIN;
          addParticle(particleType, (double)rainParticlePosition.getX() + blockX, (double)rainParticlePosition.getY() + particleY, (double)rainParticlePosition.getZ() + blockZ, 0.0D, 0.0D, 0.0D);
        }  
    } 
    if (rainParticlePosition != null && random.nextInt(3) < this.rainSoundTime++) {
      this.rainSoundTime = 0;
      if (rainParticlePosition.getY() > cameraPosition.getY() + 1 && getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, cameraPosition).getY() > Mth.floor((float)cameraPosition.getY())) {
        playLocalSound(rainParticlePosition, SoundEvents.WEATHER_RAIN_ABOVE, SoundSource.WEATHER, 0.1F, 0.5F, false);
      } else {
        playLocalSound(rainParticlePosition, SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 0.2F, 1.0F, false);
      } 
    } 
  }
  
  public Biome.Precipitation getPrecipitationAt(BlockPos pos) {
    if (!this.chunkSource.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())))
      return Biome.Precipitation.NONE; 
    Biome biome = getBiome(pos).value();
    return biome.getPrecipitationAt(pos, getSeaLevel());
  }
  
  private void removeBlockBreakingProgress() {
    long gameTime = getGameTime();
    if (gameTime % 20L != 0L)
      return; 
    ObjectIterator<BlockDestructionProgress> objectIterator = this.destroyingBlocks.values().iterator();
    while (objectIterator.hasNext()) {
      BlockDestructionProgress block = objectIterator.next();
      long updatedRenderTick = block.getUpdatedRenderTick();
      if (gameTime - updatedRenderTick > 400L) {
        objectIterator.remove();
        removeProgress(block);
      } 
    } 
  }
  
  private void removeProgress(BlockDestructionProgress block) {
    long pos = block.getPos().asLong();
    Set<BlockDestructionProgress> progresses = (Set<BlockDestructionProgress>)this.destructionProgress.get(pos);
    progresses.remove(block);
    if (progresses.isEmpty())
      this.destructionProgress.remove(pos); 
  }
  
  public Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress() {
    return this.destructionProgress;
  }
  
  private void tickTime() {
    long gameTime = this.clientLevelData.getGameTime() + 1L;
    this.clientLevelData.setGameTime(gameTime);
    clockManager().tick(gameTime);
  }
  
  public void setTimeFromServer(long gameTime) {
    this.clientLevelData.setGameTime(gameTime);
  }
  
  public Iterable<Entity> entitiesForRendering() {
    return getEntities().getAll();
  }
  
  public void tickEntities() {
    this.tickingEntities.forEach(entity -> {
          if (entity.isRemoved() || entity.isPassenger() || this.tickRateManager.isEntityFrozen(entity))
            return; 
          guardEntityTick(this::tickNonPassenger, entity);
        });
  }
  
  public boolean isTickingEntity(Entity entity) {
    return this.tickingEntities.contains(entity);
  }
  
  public boolean shouldTickDeath(Entity entity) {
    return (entity.chunkPosition().getChessboardDistance(this.minecraft.player.chunkPosition()) <= this.serverSimulationDistance);
  }
  
  public void tickNonPassenger(Entity entity) {
    entity.setOldPosAndRot();
    entity.tickCount++;
    Objects.requireNonNull(entity.typeHolder());
    Profiler.get().push(entity.typeHolder()::getRegisteredName);
    entity.tick();
    Profiler.get().pop();
    for (Entity passenger : entity.getPassengers())
      tickPassenger(entity, passenger); 
  }
  
  private void tickPassenger(Entity vehicle, Entity entity) {
    if (entity.isRemoved() || entity.getVehicle() != vehicle) {
      entity.stopRiding();
      return;
    } 
    if (!(entity instanceof Player) && !this.tickingEntities.contains(entity))
      return; 
    entity.setOldPosAndRot();
    entity.tickCount++;
    entity.rideTick();
    for (Entity passenger : entity.getPassengers())
      tickPassenger(entity, passenger); 
  }
  
  public void update() {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("populateLightUpdates");
    pollLightUpdates();
    profiler.popPush("runLightUpdates");
    getChunkSource().getLightEngine().runLightUpdates();
    profiler.pop();
  }
  
  public void unload(LevelChunk levelChunk) {
    levelChunk.clearAllBlockEntities();
    this.chunkSource.getLightEngine().setLightEnabled(levelChunk.getPos(), false);
    this.entityStorage.stopTicking(levelChunk.getPos());
  }
  
  public void onChunkLoaded(ChunkPos pos) {
    this.tintCaches.forEach((resolver, cache) -> cache.invalidateForChunk(pos.x(), pos.z()));
    this.entityStorage.startTicking(pos);
  }
  
  public void clearTintCaches() {
    this.tintCaches.forEach((resolver, cache) -> cache.invalidateAll());
  }
  
  public boolean hasChunk(int chunkX, int chunkZ) {
    return true;
  }
  
  public int getEntityCount() {
    return this.entityStorage.count();
  }
  
  public void addEntity(Entity entity) {
    removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
    this.entityStorage.addEntity(entity);
  }
  
  public void removeEntity(int id, Entity.RemovalReason reason) {
    Entity entity = getEntities().get(id);
    if (entity != null) {
      entity.setRemoved(reason);
      entity.onClientRemoval();
    } 
  }
  
  public List<Entity> getPushableEntities(Entity pusher, AABB boundingBox) {
    LocalPlayer player = this.minecraft.player;
    if (player != null && player != pusher && 
      
      player.getBoundingBox().intersects(boundingBox) && 
      EntitySelector.pushableBy(pusher).test(player))
      return List.of(player); 
    return List.of();
  }
  
  public Entity getEntity(int id) {
    return getEntities().get(id);
  }
  
  public void disconnect(Component message) {
    this.connection.getConnection().disconnect(message);
    this.minecraft.getPlayerSocialManager().getPresenceHandler().tryUpdatePresence();
  }
  
  public void animateTick(int xt, int yt, int zt) {
    int r = 32;
    RandomSource animateRandom = RandomSource.createThreadLocalInstance();
    Block markerParticleTarget = getMarkerParticleTarget();
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int i = 0; i < 667; i++) {
      doAnimateTick(xt, yt, zt, 16, animateRandom, markerParticleTarget, pos);
      doAnimateTick(xt, yt, zt, 32, animateRandom, markerParticleTarget, pos);
    } 
  }
  
  private Block getMarkerParticleTarget() {
    if (this.minecraft.gameMode.getPlayerMode() == GameType.CREATIVE) {
      ItemStack carriedItemStack = this.minecraft.player.getMainHandItem();
      Item carriedItem = carriedItemStack.getItem();
      if (MARKER_PARTICLE_ITEMS.contains(carriedItem) && carriedItem instanceof BlockItem) {
        BlockItem blockItem = (BlockItem)carriedItem;
        return blockItem.getBlock();
      } 
    } 
    return null;
  }
  
  public void doAnimateTick(int xt, int yt, int zt, int r, RandomSource animateRandom, Block markerParticleTarget, BlockPos.MutableBlockPos pos) {
    int x = xt + this.random.nextInt(r) - this.random.nextInt(r);
    int y = yt + this.random.nextInt(r) - this.random.nextInt(r);
    int z = zt + this.random.nextInt(r) - this.random.nextInt(r);
    pos.set(x, y, z);
    BlockState state = getBlockState(pos);
    state.getBlock().animateTick(state, this, pos, animateRandom);
    FluidState fluidState = getFluidState(pos);
    if (!fluidState.isEmpty()) {
      fluidState.animateTick(this, pos, animateRandom);
      ParticleOptions dripParticle = fluidState.getDripParticle();
      if (dripParticle != null && this.random.nextInt(10) == 0) {
        boolean hasWatertightBottom = state.isFaceSturdy(this, pos, Direction.DOWN);
        BlockPos below = pos.below();
        trySpawnDripParticles(below, getBlockState(below), dripParticle, hasWatertightBottom);
      } 
    } 
    if (markerParticleTarget == state.getBlock())
      addParticle(new BlockParticleOption(ParticleTypes.BLOCK_MARKER, state), (double)x + 0.5D, (double)y + 0.5D, (double)z + 0.5D, 0.0D, 0.0D, 0.0D); 
    if (!state.isCollisionShapeFullBlock(this, pos))
      for (AmbientParticle particle : environmentAttributes().<List<AmbientParticle>>getValue(EnvironmentAttributes.AMBIENT_PARTICLES, pos)) {
        if (particle.canSpawn(this.random))
          addParticle(particle.particle(), (double)pos.getX() + this.random.nextDouble(), (double)pos.getY() + this.random.nextDouble(), (double)pos.getZ() + this.random.nextDouble(), 0.0D, 0.0D, 0.0D); 
      }  
  }
  
  private void trySpawnDripParticles(BlockPos pos, BlockState state, ParticleOptions dripParticle, boolean isTopSolid) {
    if (!state.getFluidState().isEmpty())
      return; 
    VoxelShape collisionShape = state.getCollisionShape(this, pos);
    double topSideHeight = collisionShape.max(Direction.Axis.Y);
    if (topSideHeight < 1.0D) {
      if (isTopSolid)
        spawnFluidParticle((double)pos.getX(), (double)(pos.getX() + 1), (double)pos.getZ(), (double)(pos.getZ() + 1), (double)(pos.getY() + 1) - 0.05D, dripParticle); 
    } else if (!state.is(BlockTags.IMPERMEABLE)) {
      double bottomSideHeight = collisionShape.min(Direction.Axis.Y);
      if (bottomSideHeight > 0.0D) {
        spawnParticle(pos, dripParticle, collisionShape, (double)pos.getY() + bottomSideHeight - 0.05D);
      } else {
        BlockPos below = pos.below();
        BlockState belowState = getBlockState(below);
        VoxelShape belowShape = belowState.getCollisionShape(this, below);
        double belowTopSideHeight = belowShape.max(Direction.Axis.Y);
        if (belowTopSideHeight < 1.0D && belowState.getFluidState().isEmpty())
          spawnParticle(pos, dripParticle, collisionShape, (double)pos.getY() - 0.05D); 
      } 
    } 
  }
  
  private void spawnParticle(BlockPos pos, ParticleOptions dripParticle, VoxelShape dripShape, double height) {
    spawnFluidParticle((double)pos.getX() + dripShape.min(Direction.Axis.X), 
        (double)pos.getX() + dripShape.max(Direction.Axis.X), 
        (double)pos.getZ() + dripShape.min(Direction.Axis.Z), 
        (double)pos.getZ() + dripShape.max(Direction.Axis.Z), height, dripParticle);
  }
  
  private void spawnFluidParticle(double x1, double x2, double z1, double z2, double y, ParticleOptions dripParticle) {
    addParticle(dripParticle, Mth.lerp(this.random.nextDouble(), x1, x2), y, Mth.lerp(this.random.nextDouble(), z1, z2), 0.0D, 0.0D, 0.0D);
  }
  
  public CrashReportCategory fillReportDetails(CrashReport report) {
    CrashReportCategory category = super.fillReportDetails(report);
    category.setDetail("Server brand", (CrashReportDetail<String>)(() -> this.minecraft.player.connection.serverBrand()));
    category.setDetail("Server type", (CrashReportDetail<String>)(() -> (this.minecraft.getSingleplayerServer() == null) ? "Non-integrated multiplayer server" : "Integrated singleplayer server"));
    category.setDetail("Tracked entity count", (CrashReportDetail<String>)(() -> String.valueOf(getEntityCount())));
    category.setDetail("Client weather", (CrashReportDetail<String>)(() -> String.format(Locale.ROOT, "Raining: %b, thundering: %b", isRaining(), isThundering())));
    return category;
  }
  
  public void playSeededSound(Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
    if (except == this.minecraft.player)
      playSound(x, y, z, sound.value(), source, volume, pitch, false, seed); 
  }
  
  public void playSeededSound(Entity except, Entity sourceEntity, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
    if (except == this.minecraft.player)
      this.minecraft.getSoundManager().play(new EntityBoundSoundInstance(sound.value(), source, volume, pitch, sourceEntity, seed)); 
  }
  
  public void playLocalSound(Entity sourceEntity, SoundEvent sound, SoundSource source, float volume, float pitch) {
    this.minecraft.getSoundManager().play(new EntityBoundSoundInstance(sound, source, volume, pitch, sourceEntity, this.random.nextLong()));
  }
  
  public void playPlayerSound(SoundEvent sound, SoundSource source, float volume, float pitch) {
    if (this.minecraft.player != null)
      this.minecraft.getSoundManager().play(new EntityBoundSoundInstance(sound, source, volume, pitch, this.minecraft.player, this.random.nextLong())); 
  }
  
  public void playLocalSound(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay) {
    playSound(x, y, z, sound, source, volume, pitch, distanceDelay, this.random.nextLong());
  }
  
  private void playSound(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay, long seed) {
    double distanceToSqr = this.minecraft.gameRenderer.mainCamera().position().distanceToSqr(x, y, z);
    SimpleSoundInstance instance = new SimpleSoundInstance(sound, source, volume, pitch, RandomSource.create(seed), x, y, z);
    if (distanceDelay && distanceToSqr > 100.0D) {
      double delayInSeconds = Math.sqrt(distanceToSqr) / 40.0D;
      this.minecraft.getSoundManager().playDelayed(instance, (int)(delayInSeconds * 20.0D));
    } else {
      this.minecraft.getSoundManager().play(instance);
    } 
  }
  
  public void createFireworks(double x, double y, double z, double xd, double yd, double zd, List<FireworkExplosion> explosions) {
    if (explosions.isEmpty()) {
      for (int i = 0; i < this.random.nextInt(3) + 2; i++)
        addParticle(ParticleTypes.POOF, x, y, z, this.random.nextGaussian() * 0.05D, 0.005D, this.random.nextGaussian() * 0.05D); 
    } else {
      this.minecraft.particleEngine.add(new FireworkParticles.Starter(this, x, y, z, xd, yd, zd, this.minecraft.particleEngine, explosions));
    } 
  }
  
  public void sendPacketToServer(Packet<?> packet) {
    this.connection.send(packet);
  }
  
  public WorldBorder getWorldBorder() {
    return this.worldBorder;
  }
  
  public RecipeAccess recipeAccess() {
    return this.connection.recipes();
  }
  
  public TickRateManager tickRateManager() {
    return this.tickRateManager;
  }
  
  public ClientClockManager clockManager() {
    return this.connection.clockManager();
  }
  
  public EnvironmentAttributeSystem environmentAttributes() {
    return this.environmentAttributes;
  }
  
  public LevelTickAccess<Block> getBlockTicks() {
    return BlackholeTickAccess.emptyLevelList();
  }
  
  public LevelTickAccess<Fluid> getFluidTicks() {
    return BlackholeTickAccess.emptyLevelList();
  }
  
  public ClientChunkCache getChunkSource() {
    return this.chunkSource;
  }
  
  public MapItemSavedData getMapData(MapId id) {
    return this.mapData.get(id);
  }
  
  public void overrideMapData(MapId id, MapItemSavedData data) {
    this.mapData.put(id, data);
  }
  
  public Scoreboard getScoreboard() {
    return this.connection.scoreboard();
  }
  
  public void sendBlockUpdated(BlockPos pos, BlockState old, BlockState current, int updateFlags) {
    this.levelExtractor.blockChanged(pos, updateFlags);
  }
  
  public void setBlocksDirty(BlockPos pos, BlockState oldState, BlockState newState) {
    this.levelExtractor.setBlockDirty(pos, oldState, newState);
  }
  
  public void setSectionDirtyWithNeighbors(int chunkX, int chunkY, int chunkZ) {
    this.levelExtractor.setSectionDirtyWithNeighbors(chunkX, chunkY, chunkZ);
  }
  
  public void setSectionRangeDirty(int minSectionX, int minSectionY, int minSectionZ, int maxSectionX, int maxSectionY, int maxSectionZ) {
    this.levelExtractor.setSectionRangeDirty(minSectionX, minSectionY, minSectionZ, maxSectionX, maxSectionY, maxSectionZ);
  }
  
  public void destroyBlockProgress(int id, BlockPos pos, int progress) {
    if (progress < 0 || progress >= 10) {
      BlockDestructionProgress removed = (BlockDestructionProgress)this.destroyingBlocks.remove(id);
      if (removed != null)
        removeProgress(removed); 
    } else {
      BlockDestructionProgress entry = (BlockDestructionProgress)this.destroyingBlocks.get(id);
      if (entry != null)
        removeProgress(entry); 
      if (entry == null || entry.getPos().getX() != pos.getX() || entry.getPos().getY() != pos.getY() || entry.getPos().getZ() != pos.getZ()) {
        entry = new BlockDestructionProgress(id, pos);
        this.destroyingBlocks.put(id, entry);
      } 
      entry.setProgress(progress);
      entry.updateTick(getGameTime());
      ((SortedSet<BlockDestructionProgress>)this.destructionProgress.computeIfAbsent(entry.getPos().asLong(), k -> Sets.newTreeSet())).add(entry);
    } 
  }
  
  public void globalLevelEvent(int type, BlockPos pos, int data) {
    this.levelEventHandler.globalLevelEvent(type, pos, data);
  }
  
  public void levelEvent(Entity source, int type, BlockPos pos, int data) {
    try {
      this.levelEventHandler.levelEvent(type, pos, data);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Playing level event");
      CrashReportCategory category = report.addCategory("Level event being played");
      category.setDetail("Block coordinates", CrashReportCategory.formatLocation(this, pos));
      category.setDetail("Event source", source);
      category.setDetail("Event type", Integer.valueOf(type));
      category.setDetail("Event data", Integer.valueOf(data));
      throw new ReportedException(report);
    } 
  }
  
  public void addParticle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {
    doAddParticle(particle, particle.getType().getOverrideLimiter(), false, x, y, z, xd, yd, zd);
  }
  
  public void addParticle(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, double xd, double yd, double zd) {
    doAddParticle(particle, (particle.getType().getOverrideLimiter() || overrideLimiter), alwaysShow, x, y, z, xd, yd, zd);
  }
  
  public void addAlwaysVisibleParticle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {
    doAddParticle(particle, false, true, x, y, z, xd, yd, zd);
  }
  
  public void addAlwaysVisibleParticle(ParticleOptions particle, boolean overrideLimiter, double x, double y, double z, double xd, double yd, double zd) {
    doAddParticle(particle, (particle.getType().getOverrideLimiter() || overrideLimiter), true, x, y, z, xd, yd, zd);
  }
  
  private void doAddParticle(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShowParticles, double x, double y, double z, double xd, double yd, double zd) {
    try {
      Camera camera = this.minecraft.gameRenderer.mainCamera();
      ParticleStatus particleLevel = calculateParticleLevel(alwaysShowParticles);
      if (overrideLimiter) {
        this.minecraft.particleEngine.createParticle(particle, x, y, z, xd, yd, zd);
        return;
      } 
      if (camera.position().distanceToSqr(x, y, z) > 1024.0D)
        return; 
      if (particleLevel == ParticleStatus.MINIMAL)
        return; 
      this.minecraft.particleEngine.createParticle(particle, x, y, z, xd, yd, zd);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Exception while adding particle");
      CrashReportCategory category = report.addCategory("Particle being added");
      category.setDetail("ID", BuiltInRegistries.PARTICLE_TYPE.getKey(particle.getType()));
      category.setDetail("Parameters", (CrashReportDetail<String>)(() -> ParticleTypes.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), particle).toString()));
      category.setDetail("Position", (CrashReportDetail<String>)(() -> CrashReportCategory.formatLocation((LevelHeightAccessor)this, x, y, z)));
      throw new ReportedException(report);
    } 
  }
  
  private ParticleStatus calculateParticleLevel(boolean alwaysShowParticles) {
    ParticleStatus particleLevel = this.minecraft.options.particles().get();
    if (alwaysShowParticles && particleLevel == ParticleStatus.MINIMAL)
      if (this.random.nextInt(10) == 0)
        particleLevel = ParticleStatus.DECREASED;  
    if (particleLevel == ParticleStatus.DECREASED)
      if (this.random.nextInt(3) == 0)
        particleLevel = ParticleStatus.MINIMAL;  
    return particleLevel;
  }
  
  public List<AbstractClientPlayer> players() {
    return this.players;
  }
  
  public List<EnderDragonPart> dragonParts() {
    return this.dragonParts;
  }
  
  public Holder<Biome> getUncachedNoiseBiome(int quartX, int quartY, int quartZ) {
    return registryAccess().<Biome>lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
  }
  
  private int getSkyFlashTime() {
    return this.minecraft.options.hideLightningFlash().get() ? 0 : this.skyFlashTime;
  }
  
  public void setSkyFlashTime(int skyFlashTime) {
    this.skyFlashTime = skyFlashTime;
  }
  
  public CardinalLighting cardinalLighting() {
    return dimensionType().cardinalLightType().get();
  }
  
  public int getBlockTint(BlockPos pos, ColorResolver resolver) {
    BlockTintCache cache = (BlockTintCache)this.tintCaches.get(resolver);
    return cache.getColor(pos);
  }
  
  public int calculateBlockTint(BlockPos pos, ColorResolver colorResolver) {
    int dist = (Minecraft.getInstance()).options.biomeBlendRadius().get();
    if (dist == 0)
      return colorResolver.getColor(getBiome(pos).value(), (double)pos.getX(), (double)pos.getZ()); 
    int count = (dist * 2 + 1) * (dist * 2 + 1);
    int totalRed = 0;
    int totalGreen = 0;
    int totalBlue = 0;
    Cursor3D cursor = new Cursor3D(pos.getX() - dist, pos.getY(), pos.getZ() - dist, pos.getX() + dist, pos.getY(), pos.getZ() + dist);
    BlockPos.MutableBlockPos nextPos = new BlockPos.MutableBlockPos();
    while (cursor.advance()) {
      nextPos.set(cursor.nextX(), cursor.nextY(), cursor.nextZ());
      int color = colorResolver.getColor(getBiome(nextPos).value(), (double)nextPos.getX(), (double)nextPos.getZ());
      totalRed += ARGB.red(color);
      totalGreen += ARGB.green(color);
      totalBlue += ARGB.blue(color);
    } 
    return ARGB.color(totalRed / count, totalGreen / count, totalBlue / count);
  }
  
  public void setRespawnData(LevelData.RespawnData respawnData) {
    this.levelData.setSpawn(getWorldBorderAdjustedRespawnData(respawnData));
  }
  
  public LevelData.RespawnData getRespawnData() {
    return this.levelData.getRespawnData();
  }
  
  public String toString() {
    return "ClientLevel";
  }
  
  public ClientLevelData getLevelData() {
    return this.clientLevelData;
  }
  
  public void gameEvent(Holder<GameEvent> gameEvent, Vec3 pos, GameEvent.Context context) {}
  
  protected Map<MapId, MapItemSavedData> getAllMapData() {
    return (Map<MapId, MapItemSavedData>)ImmutableMap.copyOf(this.mapData);
  }
  
  protected void addMapData(Map<MapId, MapItemSavedData> mapData) {
    this.mapData.putAll(mapData);
  }
  
  public static class ClientLevelData implements WritableLevelData {
    private final boolean hardcore;
    
    private final boolean isFlat;
    
    private LevelData.RespawnData respawnData;
    
    private long gameTime;
    
    private Difficulty difficulty;
    
    private boolean difficultyLocked;
    
    public ClientLevelData(Difficulty difficulty, boolean hardcore, boolean isFlat) {
      this.difficulty = difficulty;
      this.hardcore = hardcore;
      this.isFlat = isFlat;
    }
    
    public LevelData.RespawnData getRespawnData() {
      return this.respawnData;
    }
    
    public long getGameTime() {
      return this.gameTime;
    }
    
    public void setGameTime(long time) {
      this.gameTime = time;
    }
    
    public void setSpawn(LevelData.RespawnData respawnData) {
      this.respawnData = respawnData;
    }
    
    public boolean isHardcore() {
      return this.hardcore;
    }
    
    public Difficulty getDifficulty() {
      return this.difficulty;
    }
    
    public boolean isDifficultyLocked() {
      return this.difficultyLocked;
    }
    
    public void fillCrashReportCategory(CrashReportCategory category, LevelHeightAccessor levelHeightAccessor) {
      WritableLevelData.super.fillCrashReportCategory(category, levelHeightAccessor);
    }
    
    public void setDifficulty(Difficulty difficulty) {
      this.difficulty = difficulty;
    }
    
    public void setDifficultyLocked(boolean locked) {
      this.difficultyLocked = locked;
    }
    
    public double getHorizonHeight(LevelHeightAccessor level) {
      if (this.isFlat)
        return (double)level.getMinY(); 
      return 63.0D;
    }
    
    public float voidDarknessOnsetRange() {
      if (this.isFlat)
        return 1.0F; 
      return 32.0F;
    }
  }
  
  protected LevelEntityGetter<Entity> getEntities() {
    return this.entityStorage.getEntityGetter();
  }
  
  private final class EntityCallbacks implements LevelCallback<Entity> {
    public void onCreated(Entity entity) {}
    
    public void onDestroyed(Entity entity) {}
    
    public void onTickingStart(Entity entity) {
      ClientLevel.this.tickingEntities.add(entity);
    }
    
    public void onTickingEnd(Entity entity) {
      ClientLevel.this.tickingEntities.remove(entity);
    }
    
    public void onTrackingStart(Entity entity) {
      assert false : "Decompilation failed at line #1129 -> offsets [0]";
      assert false : "Decompilation failed at line #1130 -> offsets [44]";
      assert false : "Decompilation failed at line #1131 -> offsets [68]";
      assert false : "Decompilation failed at line #1135 -> offsets [98]";
    }
    
    public void onTrackingEnd(Entity entity) {
      assert false : "Decompilation failed at line #1139 -> offsets [0]";
      assert false : "Decompilation failed at line #1140 -> offsets [4]";
      assert false : "Decompilation failed at line #1141 -> offsets [48]";
      assert false : "Decompilation failed at line #1142 -> offsets [72]";
      assert false : "Decompilation failed at line #1146 -> offsets [102]";
    }
    
    public void onSectionChange(Entity entity) {}
  }
  
  public String gatherChunkSourceStats() {
    return "Chunks[C] W: " + this.chunkSource.gatherStats() + " E: " + this.entityStorage.gatherStats();
  }
  
  public void addDestroyBlockEffect(BlockPos pos, BlockState blockState) {
    if (blockState.isAir() || !blockState.shouldSpawnTerrainParticles())
      return; 
    VoxelShape shape = blockState.getShape(this, pos);
    double density = 0.25D;
    shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
          double widthX = Math.min(1.0D, x2 - x1);
          double widthY = Math.min(1.0D, y2 - y1);
          double widthZ = Math.min(1.0D, z2 - z1);
          int countX = Math.max(2, Mth.ceil(widthX / 0.25D));
          int countY = Math.max(2, Mth.ceil(widthY / 0.25D));
          int countZ = Math.max(2, Mth.ceil(widthZ / 0.25D));
          for (int xx = 0; xx < countX; xx++) {
            for (int yy = 0; yy < countY; yy++) {
              for (int zz = 0; zz < countZ; zz++) {
                double relX = ((double)xx + 0.5D) / (double)countX;
                double relY = ((double)yy + 0.5D) / (double)countY;
                double relZ = ((double)zz + 0.5D) / (double)countZ;
                double x = relX * widthX + x1;
                double y = relY * widthY + y1;
                double z = relZ * widthZ + z1;
                this.minecraft.particleEngine.add(new TerrainParticle(this, (double)pos.getX() + x, (double)pos.getY() + y, (double)pos.getZ() + z, relX - 0.5D, relY - 0.5D, relZ - 0.5D, blockState, pos));
              } 
            } 
          } 
        });
  }
  
  public void addBreakingBlockEffect(BlockPos pos, Direction direction) {
    BlockState blockState = getBlockState(pos);
    if (blockState.getRenderShape() == RenderShape.INVISIBLE || !blockState.shouldSpawnTerrainParticles())
      return; 
    int x = pos.getX();
    int y = pos.getY();
    int z = pos.getZ();
    float r = 0.1F;
    AABB shape = blockState.getShape(this, pos).bounds();
    double xp = (double)x + this.random.nextDouble() * (shape.maxX - shape.minX - 0.20000000298023224D) + 0.10000000149011612D + shape.minX;
    double yp = (double)y + this.random.nextDouble() * (shape.maxY - shape.minY - 0.20000000298023224D) + 0.10000000149011612D + shape.minY;
    double zp = (double)z + this.random.nextDouble() * (shape.maxZ - shape.minZ - 0.20000000298023224D) + 0.10000000149011612D + shape.minZ;
    if (direction == Direction.DOWN)
      yp = (double)y + shape.minY - 0.10000000149011612D; 
    if (direction == Direction.UP)
      yp = (double)y + shape.maxY + 0.10000000149011612D; 
    if (direction == Direction.NORTH)
      zp = (double)z + shape.minZ - 0.10000000149011612D; 
    if (direction == Direction.SOUTH)
      zp = (double)z + shape.maxZ + 0.10000000149011612D; 
    if (direction == Direction.WEST)
      xp = (double)x + shape.minX - 0.10000000149011612D; 
    if (direction == Direction.EAST)
      xp = (double)x + shape.maxX + 0.10000000149011612D; 
    this.minecraft.particleEngine.add(new TerrainParticle(this, xp, yp, zp, 0.0D, 0.0D, 0.0D, blockState, pos).setPower(0.2F).scale(0.6F));
  }
  
  public void setServerSimulationDistance(int serverSimulationDistance) {
    this.serverSimulationDistance = serverSimulationDistance;
  }
  
  public int getServerSimulationDistance() {
    return this.serverSimulationDistance;
  }
  
  public FeatureFlagSet enabledFeatures() {
    return this.connection.enabledFeatures();
  }
  
  public PotionBrewing potionBrewing() {
    return this.connection.potionBrewing();
  }
  
  public FuelValues fuelValues() {
    return this.connection.fuelValues();
  }
  
  public void explode(Entity source, DamageSource damageSource, ExplosionDamageCalculator damageCalculator, double x, double y, double z, float r, boolean fire, Level.ExplosionInteraction interactionType, ParticleOptions smallExplosionParticles, ParticleOptions largeExplosionParticles, WeightedList<ExplosionParticleInfo> secondaryParticles, Holder<SoundEvent> explosionSound) {}
  
  public int getSeaLevel() {
    return this.seaLevel;
  }
  
  public int getClientLeafTintColor(BlockPos pos) {
    BlockState state = getBlockState(pos);
    BlockTintSource tintSource = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
    return (tintSource != null) ? tintSource.colorInWorld(state, this, pos) : -1;
  }
  
  public void registerForCleaning(CacheSlot<ClientLevel, ?> slot) {
    this.connection.registerForCleaning(slot);
  }
  
  public void trackExplosionEffects(Vec3 center, float radius, int blockCount, WeightedList<ExplosionParticleInfo> blockParticles) {
    this.explosionTracker.track(center, radius, blockCount, blockParticles);
  }
}
