package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class NetherFungusBlock extends VegetationBlock implements BonemealableBlock {
  public static final MapCodec<NetherFungusBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)ResourceKey.codec((ResourceKey)Registries.CONFIGURED_FEATURE).fieldOf("feature").forGetter(b -> b.feature), (App)
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("grows_on").forGetter(b -> b.requiredBlock), 
        (App)TagKey.codec((ResourceKey)Registries.BLOCK).fieldOf("support_blocks").forGetter(b -> b.supportBlocks), 
        (App)propertiesCodec())
      .apply((Applicative)i, NetherFungusBlock::new));
  
  private static final double BONEMEAL_SUCCESS_PROBABILITY = 0.4D;
  
  public MapCodec<NetherFungusBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(8.0D, 0.0D, 9.0D);
  
  private final Block requiredBlock;
  
  private final ResourceKey<ConfiguredFeature<?, ?>> feature;
  
  private final TagKey<Block> supportBlocks;
  
  protected NetherFungusBlock(ResourceKey<ConfiguredFeature<?, ?>> feature, Block requiredBlock, TagKey<Block> supportBlocks, BlockBehaviour.Properties properties) {
    super(properties);
    this.feature = feature;
    this.requiredBlock = requiredBlock;
    this.supportBlocks = supportBlocks;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return state.is(this.supportBlocks);
  }
  
  private Optional<? extends Holder<ConfiguredFeature<?, ?>>> getFeature(LevelReader level) {
    return level.registryAccess().<ConfiguredFeature<?, ?>>lookupOrThrow(Registries.CONFIGURED_FEATURE).get(this.feature);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    BlockState belowState = level.getBlockState(pos.below());
    return (belowState.is(this.requiredBlock) && level.isInsideBuildHeight(pos.above()));
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return ((double)random.nextFloat() < 0.4D);
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    getFeature(level).ifPresent(feature -> feature.value().place(level, level.getChunkSource().getGenerator(), random, pos));
  }
}
