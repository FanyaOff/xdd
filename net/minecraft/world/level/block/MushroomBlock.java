package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MushroomBlock extends VegetationBlock implements BonemealableBlock {
  public static final MapCodec<MushroomBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)ResourceKey.codec((ResourceKey)Registries.CONFIGURED_FEATURE).fieldOf("feature").forGetter(b -> b.feature), 
        (App)propertiesCodec())
      .apply((Applicative)i, MushroomBlock::new));
  
  public MapCodec<MushroomBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(6.0D, 0.0D, 6.0D);
  
  private final ResourceKey<ConfiguredFeature<?, ?>> feature;
  
  public MushroomBlock(ResourceKey<ConfiguredFeature<?, ?>> feature, BlockBehaviour.Properties properties) {
    super(properties);
    this.feature = feature;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (random.nextInt(25) == 0) {
      int max = 5;
      int r = 4;
      for (BlockPos blockPos : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) {
        if (level.getBlockState(blockPos).is(this))
          if (--max <= 0)
            return;  
      } 
      BlockPos offset = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
      for (int i = 0; i < 4; i++) {
        if (level.isEmptyBlock(offset) && state.canSurvive(level, offset))
          pos = offset; 
        offset = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
      } 
      if (level.isEmptyBlock(offset) && state.canSurvive(level, offset))
        level.setBlock(offset, state, 2); 
    } 
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return state.isSolidRender();
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos belowPos = pos.below();
    BlockState below = level.getBlockState(belowPos);
    if (below.is(BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT))
      return true; 
    return (level.getRawBrightness(pos, 0) < 13 && mayPlaceOn(below, level, belowPos));
  }
  
  public boolean growMushroom(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
    Optional<? extends Holder<ConfiguredFeature<?, ?>>> feature = level.registryAccess().<ConfiguredFeature<?, ?>>lookupOrThrow(Registries.CONFIGURED_FEATURE).get(this.feature);
    if (feature.isEmpty())
      return false; 
    level.removeBlock(pos, false);
    if (feature.get().value().place(level, level.getChunkSource().getGenerator(), random, pos))
      return true; 
    level.setBlock(pos, state, 3);
    return false;
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      Optional<? extends Holder<ConfiguredFeature<?, ?>>> featureHolder = serverLevel.registryAccess().<ConfiguredFeature<?, ?>>lookupOrThrow(Registries.CONFIGURED_FEATURE).get(this.feature);
      if (featureHolder.isPresent()) {
        ConfiguredFeature<?, ?> configuredFeature = featureHolder.get().value();
        if (configuredFeature.feature() instanceof net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature) {
          Object object = configuredFeature.config();
          if (object instanceof HugeMushroomFeatureConfiguration) {
            HugeMushroomFeatureConfiguration config = (HugeMushroomFeatureConfiguration)object;
            int minHeight = 4 + config.foliageRadius();
            return level.isInsideBuildHeight(pos.above(minHeight));
          } 
        } 
        return false;
      } 
      return false;
    } 
    return false;
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return ((double)random.nextFloat() < 0.4D);
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    growMushroom(level, pos, state, random);
  }
}
