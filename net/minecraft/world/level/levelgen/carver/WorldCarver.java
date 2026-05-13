package net.minecraft.world.level.levelgen.carver;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.apache.commons.lang3.mutable.MutableBoolean;

public abstract class WorldCarver<C extends CarverConfiguration> {
  public static final WorldCarver<CaveCarverConfiguration> CAVE = register("cave", new CaveWorldCarver(CaveCarverConfiguration.CODEC));
  
  public static final WorldCarver<CaveCarverConfiguration> NETHER_CAVE = register("nether_cave", new NetherWorldCarver(CaveCarverConfiguration.CODEC));
  
  public static final WorldCarver<CanyonCarverConfiguration> CANYON = register("canyon", new CanyonWorldCarver(CanyonCarverConfiguration.CODEC));
  
  protected static final BlockState AIR = Blocks.AIR.defaultBlockState();
  
  protected static final BlockState CAVE_AIR = Blocks.CAVE_AIR.defaultBlockState();
  
  protected static final FluidState WATER = Fluids.WATER.defaultFluidState();
  
  protected static final FluidState LAVA = Fluids.LAVA.defaultFluidState();
  
  private static <C extends CarverConfiguration, F extends WorldCarver<C>> F register(String name, F carver) {
    return Registry.<F>register(BuiltInRegistries.CARVER, name, carver);
  }
  
  protected Set<Fluid> liquids = (Set<Fluid>)ImmutableSet.of(Fluids.WATER);
  
  private final MapCodec<ConfiguredWorldCarver<C>> configuredCodec;
  
  public WorldCarver(Codec<C> codec) {
    this.configuredCodec = codec.fieldOf("config").xmap(this::configured, ConfiguredWorldCarver::config);
  }
  
  public ConfiguredWorldCarver<C> configured(C configuration) {
    return new ConfiguredWorldCarver<>(this, configuration);
  }
  
  public MapCodec<ConfiguredWorldCarver<C>> configuredCodec() {
    return this.configuredCodec;
  }
  
  public int getRange() {
    return 4;
  }
  
  protected boolean carveEllipsoid(CarvingContext context, C configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, Aquifer aquifer, double x, double y, double z, double horizontalRadius, double verticalRadius, CarvingMask mask, CarveSkipChecker skipChecker) {
    ChunkPos chunkPos = chunk.getPos();
    double centerX = (double)chunkPos.getMiddleBlockX();
    double centerZ = (double)chunkPos.getMiddleBlockZ();
    double maxDelta = 16.0D + horizontalRadius * 2.0D;
    if (Math.abs(x - centerX) > maxDelta || Math.abs(z - centerZ) > maxDelta)
      return false; 
    int chunkMinX = chunkPos.getMinBlockX();
    int chunkMinZ = chunkPos.getMinBlockZ();
    int minXIndex = Math.max(Mth.floor(x - horizontalRadius) - chunkMinX - 1, 0);
    int maxXIndex = Math.min(Mth.floor(x + horizontalRadius) - chunkMinX, 15);
    int minY = Math.max(Mth.floor(y - verticalRadius) - 1, context.getMinGenY() + 1);
    int protectedBlocksOnTop = chunk.isUpgrading() ? 0 : 7;
    int maxY = Math.min(Mth.floor(y + verticalRadius) + 1, context.getMinGenY() + context.getGenDepth() - 1 - protectedBlocksOnTop);
    int minZIndex = Math.max(Mth.floor(z - horizontalRadius) - chunkMinZ - 1, 0);
    int maxZIndex = Math.min(Mth.floor(z + horizontalRadius) - chunkMinZ, 15);
    boolean carved = false;
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    BlockPos.MutableBlockPos helperPos = new BlockPos.MutableBlockPos();
    for (int xIndex = minXIndex; xIndex <= maxXIndex; xIndex++) {
      int worldX = chunkPos.getBlockX(xIndex);
      double xd = ((double)worldX + 0.5D - x) / horizontalRadius;
      for (int zIndex = minZIndex; zIndex <= maxZIndex; zIndex++) {
        int worldZ = chunkPos.getBlockZ(zIndex);
        double zd = ((double)worldZ + 0.5D - z) / horizontalRadius;
        if (xd * xd + zd * zd < 1.0D) {
          MutableBoolean hasGrass = new MutableBoolean(false);
          for (int worldY = maxY; worldY > minY; worldY--) {
            double yd = ((double)worldY - 0.5D - y) / verticalRadius;
            if (!skipChecker.shouldSkip(context, xd, yd, zd, worldY))
              if (!mask.get(xIndex, worldY, zIndex) || isDebugEnabled(configuration)) {
                mask.set(xIndex, worldY, zIndex);
                blockPos.set(worldX, worldY, worldZ);
                carved |= carveBlock(context, configuration, chunk, biomeGetter, mask, blockPos, helperPos, aquifer, hasGrass);
              }  
          } 
        } 
      } 
    } 
    return carved;
  }
  
  protected boolean carveBlock(CarvingContext context, C configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, CarvingMask mask, BlockPos.MutableBlockPos blockPos, BlockPos.MutableBlockPos helperPos, Aquifer aquifer, MutableBoolean hasGrass) {
    BlockState blockState = chunk.getBlockState(blockPos);
    if (blockState.is(Blocks.GRASS_BLOCK) || blockState.is(Blocks.MYCELIUM))
      hasGrass.setTrue(); 
    if (!canReplaceBlock(configuration, blockState) && !isDebugEnabled(configuration))
      return false; 
    BlockState state = getCarveState(context, configuration, blockPos, aquifer);
    if (state == null)
      return false; 
    chunk.setBlockState(blockPos, state);
    if (aquifer.shouldScheduleFluidUpdate() && !state.getFluidState().isEmpty())
      chunk.markPosForPostProcessing(blockPos); 
    if (hasGrass.isTrue()) {
      helperPos.setWithOffset(blockPos, Direction.DOWN);
      if (chunk.getBlockState(helperPos).is(Blocks.DIRT))
        context.topMaterial(biomeGetter, chunk, helperPos, !state.getFluidState().isEmpty()).ifPresent(topMaterial -> {
              chunk.setBlockState(helperPos, topMaterial);
              if (!topMaterial.getFluidState().isEmpty())
                chunk.markPosForPostProcessing(helperPos); 
            }); 
    } 
    return true;
  }
  
  private BlockState getCarveState(CarvingContext context, C configuration, BlockPos blockPos, Aquifer aquifer) {
    if (blockPos.getY() <= configuration.lavaLevel.resolveY(context))
      return LAVA.createLegacyBlock(); 
    BlockState state = aquifer.computeSubstance(new DensityFunction.SinglePointContext(blockPos.getX(), blockPos.getY(), blockPos.getZ()), 0.0D);
    if (state == null)
      return isDebugEnabled(configuration) ? configuration.debugSettings.getBarrierState() : null; 
    return isDebugEnabled(configuration) ? getDebugState(configuration, state) : state;
  }
  
  private static BlockState getDebugState(CarverConfiguration configuration, BlockState state) {
    if (state.is(Blocks.AIR))
      return configuration.debugSettings.getAirState(); 
    if (state.is(Blocks.WATER)) {
      BlockState debugState = configuration.debugSettings.getWaterState();
      if (debugState.hasProperty(BlockStateProperties.WATERLOGGED))
        return debugState.setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(true)); 
      return debugState;
    } 
    if (state.is(Blocks.LAVA))
      return configuration.debugSettings.getLavaState(); 
    return state;
  }
  
  protected boolean canReplaceBlock(C configuration, BlockState state) {
    return state.is(configuration.replaceable);
  }
  
  protected static boolean canReach(ChunkPos chunkPos, double x, double z, int currentStep, int totalSteps, float thickness) {
    double xMid = (double)chunkPos.getMiddleBlockX();
    double zMid = (double)chunkPos.getMiddleBlockZ();
    double xd = x - xMid;
    double zd = z - zMid;
    double remaining = (double)(totalSteps - currentStep);
    double rr = (double)(thickness + 2.0F + 16.0F);
    return (xd * xd + zd * zd - remaining * remaining <= rr * rr);
  }
  
  private static boolean isDebugEnabled(CarverConfiguration configuration) {
    return (SharedConstants.DEBUG_CARVERS || configuration.debugSettings.isDebugMode());
  }
  
  public abstract boolean carve(CarvingContext paramCarvingContext, C paramC, ChunkAccess paramChunkAccess, Function<BlockPos, Holder<Biome>> paramFunction, RandomSource paramRandomSource, Aquifer paramAquifer, ChunkPos paramChunkPos, CarvingMask paramCarvingMask);
  
  public abstract boolean isStartChunk(C paramC, RandomSource paramRandomSource);
  
  public static interface CarveSkipChecker {
    boolean shouldSkip(CarvingContext param1CarvingContext, double param1Double1, double param1Double2, double param1Double3, int param1Int);
  }
}
