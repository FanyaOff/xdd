package net.minecraft.world.level;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.CollectingNeighborUpdater;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import org.apache.commons.lang3.mutable.MutableBoolean;

public abstract class Level implements LevelAccessor, AutoCloseable {
  public static final Codec<ResourceKey<Level>> RESOURCE_KEY_CODEC = ResourceKey.codec(Registries.DIMENSION);
  
  public static final ResourceKey<Level> OVERWORLD = ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("overworld"));
  
  public static final ResourceKey<Level> NETHER = ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("the_nether"));
  
  public static final ResourceKey<Level> END = ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("the_end"));
  
  public static final int MAX_LEVEL_SIZE = 30000000;
  
  public static final int ACROSS_THE_WHOLE_WORLD = 60000000;
  
  public static final int LONG_PARTICLE_CLIP_RANGE = 512;
  
  public static final int SHORT_PARTICLE_CLIP_RANGE = 32;
  
  public static final int MAX_BRIGHTNESS = 15;
  
  public static final int MAX_ENTITY_SPAWN_Y = 20000000;
  
  public static final int MIN_ENTITY_SPAWN_Y = -20000000;
  
  private static final WeightedList<ExplosionParticleInfo> DEFAULT_EXPLOSION_BLOCK_PARTICLES = WeightedList.<ExplosionParticleInfo>builder()
    .add(new ExplosionParticleInfo(ParticleTypes.POOF, 0.5F, 1.0F))
    .add(new ExplosionParticleInfo(ParticleTypes.SMOKE, 1.0F, 1.0F))
    .build();
  
  protected final List<TickingBlockEntity> blockEntityTickers = Lists.newArrayList();
  
  protected final CollectingNeighborUpdater neighborUpdater;
  
  private final List<TickingBlockEntity> pendingBlockEntityTickers = Lists.newArrayList();
  
  private boolean tickingBlockEntities;
  
  private final Thread thread;
  
  private final boolean isDebug;
  
  private int skyDarken;
  
  protected int randValue = RandomSource.createThreadLocalInstance().nextInt();
  
  protected final int addend = 1013904223;
  
  protected float oRainLevel;
  
  protected float rainLevel;
  
  protected float oThunderLevel;
  
  protected float thunderLevel;
  
  protected final RandomSource random = RandomSource.create();
  
  @Deprecated
  private final RandomSource soundSeedGenerator = RandomSource.createThreadSafe();
  
  private final Holder<DimensionType> dimensionTypeRegistration;
  
  protected final WritableLevelData levelData;
  
  private final boolean isClientSide;
  
  private final BiomeManager biomeManager;
  
  private final ResourceKey<Level> dimension;
  
  private final RegistryAccess registryAccess;
  
  private final DamageSources damageSources;
  
  private final PalettedContainerFactory palettedContainerFactory;
  
  private long subTickCount;
  
  protected Level(WritableLevelData levelData, ResourceKey<Level> dimension, RegistryAccess registryAccess, Holder<DimensionType> dimensionTypeRegistration, boolean isClientSide, boolean isDebug, long biomeZoomSeed, int maxChainedNeighborUpdates) {
    this.levelData = levelData;
    this.dimensionTypeRegistration = dimensionTypeRegistration;
    this.dimension = dimension;
    this.isClientSide = isClientSide;
    this.thread = Thread.currentThread();
    this.biomeManager = new BiomeManager(this, biomeZoomSeed);
    this.isDebug = isDebug;
    this.neighborUpdater = new CollectingNeighborUpdater(this, maxChainedNeighborUpdates);
    this.registryAccess = registryAccess;
    this.palettedContainerFactory = PalettedContainerFactory.create(registryAccess);
    this.damageSources = new DamageSources(registryAccess);
  }
  
  public boolean isClientSide() {
    return this.isClientSide;
  }
  
  public MinecraftServer getServer() {
    return null;
  }
  
  public boolean isInWorldBounds(BlockPos pos) {
    return (isInsideBuildHeight(pos) && isInWorldBoundsHorizontal(pos));
  }
  
  public boolean isInValidBounds(BlockPos pos) {
    return (isInsideBuildHeight(pos) && isInValidBoundsHorizontal(pos));
  }
  
  public static boolean isInSpawnableBounds(BlockPos pos) {
    return (!isOutsideSpawnableHeight(pos.getY()) && isInWorldBoundsHorizontal(pos));
  }
  
  private static boolean isInWorldBoundsHorizontal(BlockPos pos) {
    return (pos.getX() >= -30000000 && pos.getZ() >= -30000000 && pos.getX() < 30000000 && pos.getZ() < 30000000);
  }
  
  private static boolean isInValidBoundsHorizontal(BlockPos pos) {
    int chunkX = SectionPos.blockToSectionCoord(pos.getX());
    int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
    return ChunkPos.isValid(chunkX, chunkZ);
  }
  
  private static boolean isOutsideSpawnableHeight(int y) {
    return (y < -20000000 || y >= 20000000);
  }
  
  public LevelChunk getChunkAt(BlockPos pos) {
    return getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
  }
  
  public LevelChunk getChunk(int chunkX, int chunkZ) {
    return (LevelChunk)getChunk(chunkX, chunkZ, ChunkStatus.FULL);
  }
  
  public ChunkAccess getChunk(int chunkX, int chunkZ, ChunkStatus status, boolean loadOrGenerate) {
    ChunkAccess chunk = getChunkSource().getChunk(chunkX, chunkZ, status, loadOrGenerate);
    if (chunk == null && loadOrGenerate)
      throw new IllegalStateException("Should always be able to create a chunk!"); 
    return chunk;
  }
  
  public boolean setBlock(BlockPos pos, BlockState blockState, int updateFlags) {
    return setBlock(pos, blockState, updateFlags, 512);
  }
  
  public boolean setBlock(BlockPos pos, BlockState blockState, int updateFlags, int updateLimit) {
    if (!isInValidBounds(pos))
      return false; 
    if (!isClientSide() && isDebug())
      return false; 
    LevelChunk chunk = getChunkAt(pos);
    Block block = blockState.getBlock();
    BlockState oldState = chunk.setBlockState(pos, blockState, updateFlags);
    if (oldState != null) {
      BlockState newState = getBlockState(pos);
      if (newState == blockState) {
        if (oldState != newState)
          setBlocksDirty(pos, oldState, newState); 
        if ((updateFlags & 0x2) != 0 && (!isClientSide() || (updateFlags & 0x4) == 0) && (isClientSide() || (chunk.getFullStatus() != null && chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING))))
          sendBlockUpdated(pos, oldState, blockState, updateFlags); 
        if ((updateFlags & 0x1) != 0) {
          updateNeighborsAt(pos, oldState.getBlock());
          if (!isClientSide() && blockState.hasAnalogOutputSignal())
            updateNeighbourForOutputSignal(pos, block); 
        } 
        if ((updateFlags & 0x10) == 0 && updateLimit > 0) {
          int neighbourUpdateFlags = updateFlags & 0xFFFFFFDE;
          oldState.updateIndirectNeighbourShapes(this, pos, neighbourUpdateFlags, updateLimit - 1);
          blockState.updateNeighbourShapes(this, pos, neighbourUpdateFlags, updateLimit - 1);
          blockState.updateIndirectNeighbourShapes(this, pos, neighbourUpdateFlags, updateLimit - 1);
        } 
        updatePOIOnBlockStateChange(pos, oldState, newState);
      } 
      return true;
    } 
    return false;
  }
  
  public void updatePOIOnBlockStateChange(BlockPos pos, BlockState oldState, BlockState newState) {}
  
  public boolean removeBlock(BlockPos pos, boolean movedByPiston) {
    FluidState fluidState = getFluidState(pos);
    return setBlock(pos, fluidState.createLegacyBlock(), 0x3 | (movedByPiston ? 64 : 0));
  }
  
  public boolean destroyBlock(BlockPos pos, boolean dropResources, Entity breaker, int updateLimit) {
    BlockState blockState = getBlockState(pos);
    if (blockState.isAir())
      return false; 
    FluidState fluidState = getFluidState(pos);
    if (!(blockState.getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock))
      levelEvent(2001, pos, Block.getId(blockState)); 
    if (dropResources) {
      BlockEntity blockEntity = blockState.hasBlockEntity() ? getBlockEntity(pos) : null;
      Block.dropResources(blockState, this, pos, blockEntity, breaker, ItemStack.EMPTY);
    } 
    boolean destroyed = setBlock(pos, fluidState.createLegacyBlock(), 3, updateLimit);
    if (destroyed)
      gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(breaker, blockState)); 
    return destroyed;
  }
  
  public void addDestroyBlockEffect(BlockPos pos, BlockState blockState) {}
  
  public boolean setBlockAndUpdate(BlockPos pos, BlockState blockState) {
    return setBlock(pos, blockState, 3);
  }
  
  public void setBlocksDirty(BlockPos pos, BlockState oldState, BlockState newState) {}
  
  public void updateNeighborsAt(BlockPos pos, Block sourceBlock, Orientation orientation) {}
  
  public void updateNeighborsAtExceptFromFacing(BlockPos pos, Block blockObject, Direction skipDirection, Orientation orientation) {}
  
  public void neighborChanged(BlockPos pos, Block changedBlock, Orientation orientation) {}
  
  public void neighborChanged(BlockState state, BlockPos pos, Block changedBlock, Orientation orientation, boolean movedByPiston) {}
  
  public void neighborShapeChanged(Direction direction, BlockPos pos, BlockPos neighborPos, BlockState neighborState, int updateFlags, int updateLimit) {
    this.neighborUpdater.shapeUpdate(direction, neighborState, pos, neighborPos, updateFlags, updateLimit);
  }
  
  public int getHeight(Heightmap.Types type, int x, int z) {
    int y;
    if (x < -30000000 || z < -30000000 || x >= 30000000 || z >= 30000000) {
      y = getSeaLevel() + 1;
    } else if (hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
      y = getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)).getHeight(type, x & 0xF, z & 0xF) + 1;
    } else {
      y = getMinY();
    } 
    return y;
  }
  
  public LevelLightEngine getLightEngine() {
    return getChunkSource().getLightEngine();
  }
  
  public BlockState getBlockState(BlockPos pos) {
    if (!isInValidBounds(pos))
      return Blocks.VOID_AIR.defaultBlockState(); 
    LevelChunk chunk = getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
    return chunk.getBlockState(pos);
  }
  
  public FluidState getFluidState(BlockPos pos) {
    if (!isInValidBounds(pos))
      return Fluids.EMPTY.defaultFluidState(); 
    LevelChunk chunk = getChunkAt(pos);
    return chunk.getFluidState(pos);
  }
  
  public boolean isBrightOutside() {
    return (!dimensionType().hasFixedTime() && this.skyDarken < 4);
  }
  
  public boolean isDarkOutside() {
    return (!dimensionType().hasFixedTime() && !isBrightOutside());
  }
  
  public void playSound(Entity except, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {
    playSound(except, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, sound, source, volume, pitch);
  }
  
  public void playSeededSound(Entity except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, long seed) {
    playSeededSound(except, x, y, z, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source, volume, pitch, seed);
  }
  
  public void playSound(Entity except, double x, double y, double z, SoundEvent sound, SoundSource source) {
    playSound(except, x, y, z, sound, source, 1.0F, 1.0F);
  }
  
  public void playSound(Entity except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch) {
    playSeededSound(except, x, y, z, sound, source, volume, pitch, this.soundSeedGenerator.nextLong());
  }
  
  public void playSound(Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch) {
    playSeededSound(except, x, y, z, sound, source, volume, pitch, this.soundSeedGenerator.nextLong());
  }
  
  public void playSound(Entity except, Entity sourceEntity, SoundEvent sound, SoundSource source, float volume, float pitch) {
    playSeededSound(except, sourceEntity, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source, volume, pitch, this.soundSeedGenerator.nextLong());
  }
  
  public void playLocalSound(BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay) {
    playLocalSound((double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, sound, source, volume, pitch, distanceDelay);
  }
  
  public void playLocalSound(Entity sourceEntity, SoundEvent sound, SoundSource source, float volume, float pitch) {}
  
  public void playLocalSound(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay) {}
  
  public void playPlayerSound(SoundEvent sound, SoundSource source, float volume, float pitch) {}
  
  public void addParticle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {}
  
  public void addParticle(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, double xd, double yd, double zd) {}
  
  public void addAlwaysVisibleParticle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {}
  
  public void addAlwaysVisibleParticle(ParticleOptions particle, boolean overrideLimiter, double x, double y, double z, double xd, double yd, double zd) {}
  
  public void addBlockEntityTicker(TickingBlockEntity ticker) {
    (this.tickingBlockEntities ? this.pendingBlockEntityTickers : this.blockEntityTickers).add(ticker);
  }
  
  public void tickBlockEntities() {
    this.tickingBlockEntities = true;
    if (!this.pendingBlockEntityTickers.isEmpty()) {
      this.blockEntityTickers.addAll(this.pendingBlockEntityTickers);
      this.pendingBlockEntityTickers.clear();
    } 
    Iterator<TickingBlockEntity> iterator = this.blockEntityTickers.iterator();
    boolean tickBlockEntities = tickRateManager().runsNormally();
    while (iterator.hasNext()) {
      TickingBlockEntity ticker = iterator.next();
      if (ticker.isRemoved()) {
        iterator.remove();
        continue;
      } 
      if (tickBlockEntities && shouldTickBlocksAt(ticker.getPos()))
        ticker.tick(); 
    } 
    this.tickingBlockEntities = false;
  }
  
  public <T extends Entity> void guardEntityTick(Consumer<T> tick, T entity) {
    try {
      tick.accept(entity);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Ticking entity");
      CrashReportCategory category = report.addCategory("Entity being ticked");
      entity.fillCrashReportCategory(category);
      throw new ReportedException(report);
    } 
  }
  
  public boolean shouldTickDeath(Entity entity) {
    return true;
  }
  
  public boolean shouldTickBlocksAt(long chunkPos) {
    return true;
  }
  
  public boolean shouldTickBlocksAt(BlockPos pos) {
    return shouldTickBlocksAt(ChunkPos.pack(pos));
  }
  
  public enum ExplosionInteraction implements StringRepresentable {
    NONE("none"),
    BLOCK("block"),
    MOB("mob"),
    TNT("tnt"),
    TRIGGER("trigger");
    
    public static final Codec<ExplosionInteraction> CODEC = StringRepresentable.fromEnum(ExplosionInteraction::values);
    
    private final String id;
    
    ExplosionInteraction(String id) {
      this.id = id;
    }
    
    public String getSerializedName() {
      return this.id;
    }
  }
  
  public void explode(Entity source, double x, double y, double z, float r, ExplosionInteraction blockInteraction) {
    explode(source, Explosion.getDefaultDamageSource(this, source), null, x, y, z, r, false, blockInteraction, ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, DEFAULT_EXPLOSION_BLOCK_PARTICLES, SoundEvents.GENERIC_EXPLODE);
  }
  
  public void explode(Entity source, double x, double y, double z, float r, boolean fire, ExplosionInteraction blockInteraction) {
    explode(source, Explosion.getDefaultDamageSource(this, source), null, x, y, z, r, fire, blockInteraction, ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, DEFAULT_EXPLOSION_BLOCK_PARTICLES, SoundEvents.GENERIC_EXPLODE);
  }
  
  public void explode(Entity source, DamageSource damageSource, ExplosionDamageCalculator damageCalculator, Vec3 boomPos, float r, boolean fire, ExplosionInteraction blockInteraction) {
    explode(source, damageSource, damageCalculator, boomPos.x(), boomPos.y(), boomPos.z(), r, fire, blockInteraction, ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, DEFAULT_EXPLOSION_BLOCK_PARTICLES, SoundEvents.GENERIC_EXPLODE);
  }
  
  public void explode(Entity source, DamageSource damageSource, ExplosionDamageCalculator damageCalculator, double x, double y, double z, float r, boolean fire, ExplosionInteraction interactionType) {
    explode(source, damageSource, damageCalculator, x, y, z, r, fire, interactionType, ParticleTypes.EXPLOSION, ParticleTypes.EXPLOSION_EMITTER, DEFAULT_EXPLOSION_BLOCK_PARTICLES, SoundEvents.GENERIC_EXPLODE);
  }
  
  public BlockEntity getBlockEntity(BlockPos pos) {
    if (!isInValidBounds(pos))
      return null; 
    if (!isClientSide() && Thread.currentThread() != this.thread)
      return null; 
    return getChunkAt(pos).getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
  }
  
  public void setBlockEntity(BlockEntity blockEntity) {
    BlockPos pos = blockEntity.getBlockPos();
    if (!isInValidBounds(pos))
      return; 
    getChunkAt(pos).addAndRegisterBlockEntity(blockEntity);
  }
  
  public void removeBlockEntity(BlockPos pos) {
    if (!isInValidBounds(pos))
      return; 
    getChunkAt(pos).removeBlockEntity(pos);
  }
  
  public boolean isLoaded(BlockPos pos) {
    if (!isInValidBounds(pos))
      return false; 
    return getChunkSource().hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
  }
  
  public boolean loadedAndEntityCanStandOnFace(BlockPos pos, Entity entity, Direction faceDirection) {
    if (!isInValidBounds(pos))
      return false; 
    ChunkAccess chunk = getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.FULL, false);
    if (chunk == null)
      return false; 
    return chunk.getBlockState(pos).entityCanStandOnFace(this, pos, entity, faceDirection);
  }
  
  public boolean loadedAndEntityCanStandOn(BlockPos pos, Entity entity) {
    return loadedAndEntityCanStandOnFace(pos, entity, Direction.UP);
  }
  
  public void updateSkyBrightness() {
    this.skyDarken = (int)(15.0F - environmentAttributes().<Float>getDimensionValue(EnvironmentAttributes.SKY_LIGHT_LEVEL));
  }
  
  public void setSpawnSettings(boolean spawnEnemies) {
    getChunkSource().setSpawnSettings(spawnEnemies);
  }
  
  public LevelData.RespawnData getWorldBorderAdjustedRespawnData(LevelData.RespawnData respawnData) {
    WorldBorder worldBorder = getWorldBorder();
    if (!worldBorder.isWithinBounds(respawnData.pos())) {
      BlockPos newPos = getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(worldBorder.getCenterX(), 0.0D, worldBorder.getCenterZ()));
      return LevelData.RespawnData.of(respawnData.dimension(), newPos, respawnData.yaw(), respawnData.pitch());
    } 
    return respawnData;
  }
  
  public void close() throws IOException {
    getChunkSource().close();
  }
  
  public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
    return getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
  }
  
  public List<Entity> getEntities(Entity except, AABB bb, Predicate<? super Entity> selector) {
    Profiler.get().incrementCounter("getEntities");
    List<Entity> output = Lists.newArrayList();
    getEntities().get(bb, entity -> {
          if (entity != except && selector.test(entity))
            output.add(entity); 
        });
    for (EnderDragonPart dragonPart : dragonParts()) {
      if (dragonPart != except && dragonPart.parentMob != except && 
        selector.test(dragonPart) && 
        bb.intersects(dragonPart.getBoundingBox()))
        output.add(dragonPart); 
    } 
    return output;
  }
  
  public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> type, AABB bb, Predicate<? super T> selector) {
    List<T> output = Lists.newArrayList();
    getEntities(type, bb, selector, output);
    return output;
  }
  
  public <T extends Entity> void getEntities(EntityTypeTest<Entity, T> type, AABB bb, Predicate<? super T> selector, List<? super T> output) {
    getEntities(type, bb, selector, output, Integer.MAX_VALUE);
  }
  
  public <T extends Entity> void getEntities(EntityTypeTest<Entity, T> type, AABB bb, Predicate<? super T> selector, List<? super T> output, int maxResults) {
    Profiler.get().incrementCounter("getEntities");
    getEntities().get((EntityTypeTest)type, bb, e -> {
          if (selector.test(e)) {
            output.add(e);
            if (output.size() >= maxResults)
              return AbortableIterationConsumer.Continuation.ABORT; 
          } 
          if (e instanceof EnderDragon) {
            EnderDragon enderDragon = (EnderDragon)e;
            for (EnderDragonPart subEntity : enderDragon.getSubEntities()) {
              Entity entity = type.tryCast(subEntity);
              if (entity != null && selector.test(entity)) {
                output.add(entity);
                if (output.size() >= maxResults)
                  return AbortableIterationConsumer.Continuation.ABORT; 
              } 
            } 
          } 
          return AbortableIterationConsumer.Continuation.CONTINUE;
        });
  }
  
  public <T extends Entity> boolean hasEntities(EntityTypeTest<Entity, T> type, AABB bb, Predicate<? super T> selector) {
    Profiler.get().incrementCounter("hasEntities");
    MutableBoolean hasEntities = new MutableBoolean();
    getEntities().get((EntityTypeTest)type, bb, e -> {
          if (selector.test(e)) {
            hasEntities.setTrue();
            return AbortableIterationConsumer.Continuation.ABORT;
          } 
          if (e instanceof EnderDragon) {
            EnderDragon enderDragon = (EnderDragon)e;
            for (EnderDragonPart subEntity : enderDragon.getSubEntities()) {
              Entity entity = type.tryCast(subEntity);
              if (entity != null && selector.test(entity)) {
                hasEntities.setTrue();
                return AbortableIterationConsumer.Continuation.ABORT;
              } 
            } 
          } 
          return AbortableIterationConsumer.Continuation.CONTINUE;
        });
    return hasEntities.isTrue();
  }
  
  public List<Entity> getPushableEntities(Entity pusher, AABB boundingBox) {
    return getEntities(pusher, boundingBox, EntitySelector.pushableBy(pusher));
  }
  
  public Entity getEntity(UUID uuid) {
    return getEntities().get(uuid);
  }
  
  public Entity getEntityInAnyDimension(UUID uuid) {
    return getEntity(uuid);
  }
  
  public Player getPlayerInAnyDimension(UUID uuid) {
    return getPlayerByUUID(uuid);
  }
  
  public void blockEntityChanged(BlockPos pos) {
    if (hasChunkAt(pos))
      getChunkAt(pos).markUnsaved(); 
  }
  
  public void onBlockEntityAdded(BlockEntity blockEntity) {}
  
  public long getOverworldClockTime() {
    return getClockTimeTicks(registryAccess().get(WorldClocks.OVERWORLD));
  }
  
  public long getDefaultClockTime() {
    return getClockTimeTicks(dimensionType().defaultClock());
  }
  
  private long getClockTimeTicks(Optional<? extends Holder<WorldClock>> clock) {
    return 
      clock.map(holder -> clockManager().getTotalTicks(holder))
      .orElse(Long.valueOf(0L));
  }
  
  public boolean mayInteract(Entity entity, BlockPos pos) {
    return true;
  }
  
  public void broadcastEntityEvent(Entity entity, byte event) {}
  
  public void broadcastDamageEvent(Entity entity, DamageSource source) {}
  
  public void blockEvent(BlockPos pos, Block block, int b0, int b1) {
    getBlockState(pos).triggerEvent(this, pos, b0, b1);
  }
  
  public LevelData getLevelData() {
    return this.levelData;
  }
  
  public float getThunderLevel(float a) {
    return Mth.lerp(a, this.oThunderLevel, this.thunderLevel) * getRainLevel(a);
  }
  
  public void setThunderLevel(float thunderLevel) {
    float clampedThunderLevel = Mth.clamp(thunderLevel, 0.0F, 1.0F);
    this.oThunderLevel = clampedThunderLevel;
    this.thunderLevel = clampedThunderLevel;
  }
  
  public float getRainLevel(float a) {
    return Mth.lerp(a, this.oRainLevel, this.rainLevel);
  }
  
  public void setRainLevel(float rainLevel) {
    float clampedRainLevel = Mth.clamp(rainLevel, 0.0F, 1.0F);
    this.oRainLevel = clampedRainLevel;
    this.rainLevel = clampedRainLevel;
  }
  
  public boolean canHaveWeather() {
    return (dimensionType().hasSkyLight() && !dimensionType().hasCeiling() && dimension() != END);
  }
  
  public boolean isThundering() {
    return (canHaveWeather() && (double)getThunderLevel(1.0F) > 0.9D);
  }
  
  public boolean isRaining() {
    return (canHaveWeather() && (double)getRainLevel(1.0F) > 0.2D);
  }
  
  public boolean isRainingAt(BlockPos pos) {
    return (precipitationAt(pos) == Biome.Precipitation.RAIN);
  }
  
  public Biome.Precipitation precipitationAt(BlockPos pos) {
    if (!isRaining())
      return Biome.Precipitation.NONE; 
    if (!canSeeSky(pos))
      return Biome.Precipitation.NONE; 
    if (getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos).getY() > pos.getY())
      return Biome.Precipitation.NONE; 
    Biome biome = getBiome(pos).value();
    return biome.getPrecipitationAt(pos, getSeaLevel());
  }
  
  public void globalLevelEvent(int type, BlockPos pos, int data) {}
  
  public CrashReportCategory fillReportDetails(CrashReport report) {
    CrashReportCategory category = report.addCategory("Affected level", 1);
    category.setDetail("All players", (CrashReportDetail<String>)(() -> {
          List<? extends Player> players = players();
          return "" + players.size() + " total; " + players.size();
        }));
    Objects.requireNonNull(getChunkSource());
    category.setDetail("Chunk stats", getChunkSource()::gatherStats);
    category.setDetail("Level dimension", (CrashReportDetail<String>)(() -> dimension().identifier().toString()));
    category.setDetail("Level time", (CrashReportDetail<String>)(() -> String.format(Locale.ROOT, "%d game time, %d day time", getGameTime(), getOverworldClockTime())));
    try {
      this.levelData.fillCrashReportCategory(category, this);
    } catch (Throwable t) {
      category.setDetailError("Level Data Unobtainable", t);
    } 
    return category;
  }
  
  public void createFireworks(double x, double y, double z, double xd, double yd, double zd, List<FireworkExplosion> explosions) {}
  
  public void updateNeighbourForOutputSignal(BlockPos pos, Block changedBlock) {
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BlockPos relativePos = pos.relative(direction);
      if (hasChunkAt(relativePos)) {
        BlockState state = getBlockState(relativePos);
        if (state.is(Blocks.COMPARATOR)) {
          neighborChanged(state, relativePos, changedBlock, null, false);
          continue;
        } 
        if (state.isRedstoneConductor(this, relativePos)) {
          relativePos = relativePos.relative(direction);
          state = getBlockState(relativePos);
          if (state.is(Blocks.COMPARATOR))
            neighborChanged(state, relativePos, changedBlock, null, false); 
        } 
      } 
    } 
  }
  
  public int getSkyDarken() {
    return this.skyDarken;
  }
  
  public void setSkyFlashTime(int skyFlashTime) {}
  
  public void sendPacketToServer(Packet<?> packet) {
    throw new UnsupportedOperationException("Can't send packets to server unless you're on the client.");
  }
  
  public DimensionType dimensionType() {
    return this.dimensionTypeRegistration.value();
  }
  
  public Holder<DimensionType> dimensionTypeRegistration() {
    return this.dimensionTypeRegistration;
  }
  
  public ResourceKey<Level> dimension() {
    return this.dimension;
  }
  
  public RandomSource getRandom() {
    return this.random;
  }
  
  public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
    return predicate.test(getBlockState(pos));
  }
  
  public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
    return predicate.test(getFluidState(pos));
  }
  
  public BlockPos getBlockRandomPos(int xo, int yo, int zo, int yMask) {
    this.randValue = this.randValue * 3 + 1013904223;
    int val = this.randValue >> 2;
    return new BlockPos(xo + (val & 0xF), yo + (val >> 16 & yMask), zo + (val >> 8 & 0xF));
  }
  
  public boolean noSave() {
    return false;
  }
  
  public BiomeManager getBiomeManager() {
    return this.biomeManager;
  }
  
  public final boolean isDebug() {
    return this.isDebug;
  }
  
  public long nextSubTickCount() {
    return this.subTickCount++;
  }
  
  public RegistryAccess registryAccess() {
    return this.registryAccess;
  }
  
  public DamageSources damageSources() {
    return this.damageSources;
  }
  
  public int getClientLeafTintColor(BlockPos pos) {
    return 0;
  }
  
  public PalettedContainerFactory palettedContainerFactory() {
    return this.palettedContainerFactory;
  }
  
  public abstract void sendBlockUpdated(BlockPos paramBlockPos, BlockState paramBlockState1, BlockState paramBlockState2, int paramInt);
  
  public abstract void playSeededSound(Entity paramEntity, double paramDouble1, double paramDouble2, double paramDouble3, Holder<SoundEvent> paramHolder, SoundSource paramSoundSource, float paramFloat1, float paramFloat2, long paramLong);
  
  public abstract void playSeededSound(Entity paramEntity1, Entity paramEntity2, Holder<SoundEvent> paramHolder, SoundSource paramSoundSource, float paramFloat1, float paramFloat2, long paramLong);
  
  public abstract void explode(Entity paramEntity, DamageSource paramDamageSource, ExplosionDamageCalculator paramExplosionDamageCalculator, double paramDouble1, double paramDouble2, double paramDouble3, float paramFloat, boolean paramBoolean, ExplosionInteraction paramExplosionInteraction, ParticleOptions paramParticleOptions1, ParticleOptions paramParticleOptions2, WeightedList<ExplosionParticleInfo> paramWeightedList, Holder<SoundEvent> paramHolder);
  
  public abstract String gatherChunkSourceStats();
  
  public abstract void setRespawnData(LevelData.RespawnData paramRespawnData);
  
  public abstract LevelData.RespawnData getRespawnData();
  
  public abstract Entity getEntity(int paramInt);
  
  public abstract Collection<EnderDragonPart> dragonParts();
  
  public abstract TickRateManager tickRateManager();
  
  public abstract MapItemSavedData getMapData(MapId paramMapId);
  
  public abstract void destroyBlockProgress(int paramInt1, BlockPos paramBlockPos, int paramInt2);
  
  public abstract Scoreboard getScoreboard();
  
  public abstract RecipeAccess recipeAccess();
  
  protected abstract LevelEntityGetter<Entity> getEntities();
  
  public abstract ClockManager clockManager();
  
  public abstract EnvironmentAttributeSystem environmentAttributes();
  
  public abstract PotionBrewing potionBrewing();
  
  public abstract FuelValues fuelValues();
}
