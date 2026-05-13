package net.minecraft.server.level;

import com.mojang.logging.LogUtils;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StaticCache2D;
import net.minecraft.util.Util;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.TickContainerAccess;
import net.minecraft.world.ticks.WorldGenTickAccess;
import org.slf4j.Logger;

public class WorldGenRegion implements WorldGenLevel {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final StaticCache2D<GenerationChunkHolder> cache;
  
  private final ChunkAccess center;
  
  private final ServerLevel level;
  
  private final long seed;
  
  private final LevelData levelData;
  
  private final RandomSource random;
  
  private final DimensionType dimensionType;
  
  private final WorldGenTickAccess<Block> blockTicks;
  
  private final WorldGenTickAccess<Fluid> fluidTicks;
  
  private final BiomeManager biomeManager;
  
  private final ChunkStep generatingStep;
  
  private Supplier<String> currentlyGenerating;
  
  private final AtomicLong subTickCount;
  
  private static final Identifier WORLDGEN_REGION_RANDOM = Identifier.withDefaultNamespace("worldgen_region_random");
  
  private final int centerChunkX;
  
  private final int centerChunkZ;
  
  private final int writeRadius;
  
  public WorldGenRegion(ServerLevel level, StaticCache2D<GenerationChunkHolder> cache, ChunkStep generatingStep, ChunkAccess center) {
    this.blockTicks = new WorldGenTickAccess<>(pos -> getChunk(pos).getBlockTicks());
    this.fluidTicks = new WorldGenTickAccess<>(pos -> getChunk(pos).getFluidTicks());
    this.subTickCount = new AtomicLong();
    this.generatingStep = generatingStep;
    this.cache = cache;
    this.center = center;
    this.level = level;
    this.seed = level.getSeed();
    this.levelData = level.getLevelData();
    this.random = level.getChunkSource().randomState().getOrCreateRandomFactory(WORLDGEN_REGION_RANDOM).at(this.center.getPos().getWorldPosition());
    this.dimensionType = level.dimensionType();
    this.biomeManager = new BiomeManager(this, BiomeManager.obfuscateSeed(this.seed));
    ChunkPos centerPos = center.getPos();
    this.centerChunkX = centerPos.x();
    this.centerChunkZ = centerPos.z();
    this.writeRadius = generatingStep.blockStateWriteRadius();
  }
  
  public boolean isOldChunkAround(ChunkPos pos, int range) {
    return (this.level.getChunkSource()).chunkMap.isOldChunkAround(pos, range);
  }
  
  public ChunkPos getCenter() {
    return this.center.getPos();
  }
  
  public void setCurrentlyGenerating(Supplier<String> currentlyGenerating) {
    this.currentlyGenerating = currentlyGenerating;
  }
  
  public ChunkAccess getChunk(int chunkX, int chunkZ) {
    return getChunk(chunkX, chunkZ, ChunkStatus.EMPTY);
  }
  
  public ChunkAccess getChunk(int chunkX, int chunkZ, ChunkStatus targetStatus, boolean loadOrGenerate) {
    GenerationChunkHolder chunkHolder;
    int distance = this.center.getPos().getChessboardDistance(chunkX, chunkZ);
    ChunkStatus maxAllowedStatus = (distance >= this.generatingStep.directDependencies().size()) ? null : this.generatingStep.directDependencies().get(distance);
    if (maxAllowedStatus != null) {
      chunkHolder = this.cache.get(chunkX, chunkZ);
      if (targetStatus.isOrBefore(maxAllowedStatus)) {
        ChunkAccess chunk = chunkHolder.getChunkIfPresentUnchecked(maxAllowedStatus);
        if (chunk != null)
          return chunk; 
      } 
    } else {
      chunkHolder = null;
    } 
    CrashReport report = CrashReport.forThrowable(new IllegalStateException("Requested chunk unavailable during world generation"), "Exception generating new chunk");
    CrashReportCategory category = report.addCategory("Chunk request details");
    category.setDetail("Requested chunk", String.format(Locale.ROOT, "%d, %d", chunkX, chunkZ));
    category.setDetail("Generating status", (CrashReportDetail<String>)(() -> this.generatingStep.targetStatus().getName()));
    Objects.requireNonNull(targetStatus);
    category.setDetail("Requested status", targetStatus::getName);
    category.setDetail("Actual status", (CrashReportDetail<String>)(() -> (chunkHolder == null) ? "[out of cache bounds]" : chunkHolder.getPersistedStatus().getName()));
    category.setDetail("Maximum allowed status", (CrashReportDetail<String>)(() -> (maxAllowedStatus == null) ? "null" : maxAllowedStatus.getName()));
    Objects.requireNonNull(this.generatingStep.directDependencies());
    category.setDetail("Dependencies", this.generatingStep.directDependencies()::toString);
    category.setDetail("Requested distance", Integer.valueOf(distance));
    Objects.requireNonNull(this.center.getPos());
    category.setDetail("Generating chunk", this.center.getPos()::toString);
    throw new ReportedException(report);
  }
  
  public boolean hasChunk(int chunkX, int chunkZ) {
    int distance = this.center.getPos().getChessboardDistance(chunkX, chunkZ);
    return (distance < this.generatingStep.directDependencies().size());
  }
  
  public BlockState getBlockState(BlockPos pos) {
    int chunkX = SectionPos.blockToSectionCoord(pos.getX());
    int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
    warnIfReadOutsideWriteZone(chunkX, chunkZ);
    return getChunk(chunkX, chunkZ).getBlockState(pos);
  }
  
  public FluidState getFluidState(BlockPos pos) {
    int chunkX = SectionPos.blockToSectionCoord(pos.getX());
    int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
    warnIfReadOutsideWriteZone(chunkX, chunkZ);
    return getChunk(chunkX, chunkZ).getFluidState(pos);
  }
  
  public Player getNearestPlayer(double x, double y, double z, double maxDist, Predicate<Entity> predicate) {
    return null;
  }
  
  public int getSkyDarken() {
    return 0;
  }
  
  public BiomeManager getBiomeManager() {
    return this.biomeManager;
  }
  
  public Holder<Biome> getUncachedNoiseBiome(int quartX, int quartY, int quartZ) {
    return this.level.getUncachedNoiseBiome(quartX, quartY, quartZ);
  }
  
  public LevelLightEngine getLightEngine() {
    return this.level.getLightEngine();
  }
  
  public boolean destroyBlock(BlockPos pos, boolean dropResources, Entity breaker, int updateLimit) {
    BlockState blockState = getBlockState(pos);
    if (blockState.isAir())
      return false; 
    return setBlock(pos, Blocks.AIR.defaultBlockState(), 3, updateLimit);
  }
  
  public BlockEntity getBlockEntity(BlockPos pos) {
    ChunkAccess chunk = getChunk(pos);
    BlockEntity blockEntity = chunk.getBlockEntity(pos);
    if (blockEntity != null)
      return blockEntity; 
    CompoundTag tag = chunk.getBlockEntityNbt(pos);
    BlockState state = chunk.getBlockState(pos);
    if (tag != null) {
      if ("DUMMY".equals(tag.getStringOr("id", ""))) {
        if (!state.hasBlockEntity())
          return null; 
        blockEntity = ((EntityBlock)state.getBlock()).newBlockEntity(pos, state);
      } else {
        blockEntity = BlockEntity.loadStatic(pos, state, tag, this.level.registryAccess());
      } 
      if (blockEntity != null) {
        chunk.setBlockEntity(blockEntity);
        return blockEntity;
      } 
    } 
    if (state.hasBlockEntity())
      LOGGER.warn("Tried to access a block entity before it was created. {}", pos); 
    return null;
  }
  
  private void warnIfReadOutsideWriteZone(int chunkX, int chunkZ) {
    if (this.centerChunkX == chunkX && this.centerChunkZ == chunkZ)
      return; 
    if (!isWithinWriteZone(chunkX, chunkZ)) {
      int readDistance = Math.max(Math.abs(this.centerChunkX - chunkX), Math.abs(this.centerChunkZ - chunkZ));
      String warning = "Detected unsafe terrain read during worldgen: reading from chunk [" + chunkX + ", " + chunkZ + "] while generating chunk [" + this.centerChunkX + ", " + this.centerChunkZ + "] (distance: " + readDistance + ", write radius: " + this.writeRadius + "), step: " + 


        
        this.generatingStep.targetStatus().getName() + (
        (this.currentlyGenerating == null) ? "" : (", currently generating: " + (String)this.currentlyGenerating.get()));
      Util.logAndPauseIfInIde(warning);
    } 
  }
  
  public boolean isWithinWriteZone(BlockPos pos) {
    int chunkX = SectionPos.blockToSectionCoord(pos.getX());
    int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
    return isWithinWriteZone(chunkX, chunkZ);
  }
  
  private boolean isWithinWriteZone(int chunkX, int chunkZ) {
    return (Math.abs(this.centerChunkX - chunkX) <= this.writeRadius && Math.abs(this.centerChunkZ - chunkZ) <= this.writeRadius);
  }
  
  public boolean ensureCanWrite(BlockPos pos) {
    if (!isWithinWriteZone(pos)) {
      int chunkX = SectionPos.blockToSectionCoord(pos.getX());
      int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
      Util.logAndPauseIfInIde("Detected setBlock in a far chunk [" + chunkX + ", " + chunkZ + "], pos: " + String.valueOf(pos) + ", status: " + String.valueOf(this.generatingStep.targetStatus()) + ((this.currentlyGenerating == null) ? "" : (", currently generating: " + (String)this.currentlyGenerating.get())));
      return false;
    } 
    if (this.center.isUpgrading()) {
      LevelHeightAccessor levelHeightAccessor = this.center.getHeightAccessorForGeneration();
      return !levelHeightAccessor.isOutsideBuildHeight(pos.getY());
    } 
    return true;
  }
  
  public boolean setBlock(BlockPos pos, BlockState blockState, int updateFlags, int updateLimit) {
    if (!ensureCanWrite(pos))
      return false; 
    ChunkAccess chunk = getChunk(pos);
    BlockState oldState = chunk.setBlockState(pos, blockState, updateFlags);
    if (oldState != null)
      this.level.updatePOIOnBlockStateChange(pos, oldState, blockState); 
    if (blockState.hasBlockEntity()) {
      if (chunk.getPersistedStatus().getChunkType() == ChunkType.LEVELCHUNK) {
        BlockEntity blockEntity = ((EntityBlock)blockState.getBlock()).newBlockEntity(pos, blockState);
        if (blockEntity != null) {
          chunk.setBlockEntity(blockEntity);
        } else {
          chunk.removeBlockEntity(pos);
        } 
      } else {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        tag.putString("id", "DUMMY");
        chunk.setBlockEntityNbt(tag);
      } 
    } else if (oldState != null && oldState.hasBlockEntity()) {
      chunk.removeBlockEntity(pos);
    } 
    if ((updateFlags & 0x10) == 0) {
      BlockPos postProcessPos = blockState.getPostProcessPos(this, pos);
      if (postProcessPos != null)
        markPosForPostProcessing(postProcessPos); 
    } 
    return true;
  }
  
  private void markPosForPostProcessing(BlockPos blockPos) {
    getChunk(blockPos).markPosForPostProcessing(blockPos);
  }
  
  public boolean addFreshEntity(Entity entity) {
    int xc = SectionPos.blockToSectionCoord(entity.getBlockX());
    int zc = SectionPos.blockToSectionCoord(entity.getBlockZ());
    getChunk(xc, zc).addEntity(entity);
    return true;
  }
  
  public boolean removeBlock(BlockPos pos, boolean movedByPiston) {
    return setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
  }
  
  public WorldBorder getWorldBorder() {
    return this.level.getWorldBorder();
  }
  
  public boolean isClientSide() {
    return false;
  }
  
  @Deprecated
  public ServerLevel getLevel() {
    return this.level;
  }
  
  public RegistryAccess registryAccess() {
    return this.level.registryAccess();
  }
  
  public FeatureFlagSet enabledFeatures() {
    return this.level.enabledFeatures();
  }
  
  public LevelData getLevelData() {
    return this.levelData;
  }
  
  public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
    if (!hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())))
      throw new RuntimeException("We are asking a region for a chunk out of bound"); 
    return new DifficultyInstance(this.level.getDifficulty(), this.level.getOverworldClockTime(), 0L, this.level.getMoonBrightness(pos));
  }
  
  public MinecraftServer getServer() {
    return this.level.getServer();
  }
  
  public ChunkSource getChunkSource() {
    return this.level.getChunkSource();
  }
  
  public long getSeed() {
    return this.seed;
  }
  
  public LevelTickAccess<Block> getBlockTicks() {
    return this.blockTicks;
  }
  
  public LevelTickAccess<Fluid> getFluidTicks() {
    return this.fluidTicks;
  }
  
  public int getSeaLevel() {
    return this.level.getSeaLevel();
  }
  
  public RandomSource getRandom() {
    return this.random;
  }
  
  public int getHeight(Heightmap.Types type, int x, int z) {
    int chunkX = SectionPos.blockToSectionCoord(x);
    int chunkZ = SectionPos.blockToSectionCoord(z);
    warnIfReadOutsideWriteZone(chunkX, chunkZ);
    return getChunk(chunkX, chunkZ).getHeight(type, x & 0xF, z & 0xF) + 1;
  }
  
  public void playSound(Entity except, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {}
  
  public void addParticle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {}
  
  public void levelEvent(Entity source, int type, BlockPos pos, int data) {}
  
  public void gameEvent(Holder<GameEvent> gameEvent, Vec3 position, GameEvent.Context context) {}
  
  public DimensionType dimensionType() {
    return this.dimensionType;
  }
  
  public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
    return predicate.test(getBlockState(pos));
  }
  
  public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
    return predicate.test(getFluidState(pos));
  }
  
  public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> type, AABB bb, Predicate<? super T> selector) {
    return Collections.emptyList();
  }
  
  public List<Entity> getEntities(Entity except, AABB bb, Predicate<? super Entity> selector) {
    return Collections.emptyList();
  }
  
  public List<Player> players() {
    return Collections.emptyList();
  }
  
  public int getMinY() {
    return this.level.getMinY();
  }
  
  public int getHeight() {
    return this.level.getHeight();
  }
  
  public long nextSubTickCount() {
    return this.subTickCount.getAndIncrement();
  }
  
  public EnvironmentAttributeReader environmentAttributes() {
    return EnvironmentAttributeReader.EMPTY;
  }
}
