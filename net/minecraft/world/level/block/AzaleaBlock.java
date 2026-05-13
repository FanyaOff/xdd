package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AzaleaBlock extends VegetationBlock implements BonemealableBlock {
  public static final MapCodec<AzaleaBlock> CODEC = simpleCodec(AzaleaBlock::new);
  
  public MapCodec<AzaleaBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Shapes.or(
      Block.column(16.0D, 8.0D, 16.0D), 
      Block.column(4.0D, 0.0D, 8.0D));
  
  protected AzaleaBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return state.is(BlockTags.SUPPORTS_AZALEA);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    ServerLevel serverLevel;
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return false;
    } 
    int minHeight = TreeGrower.AZALEA.getMinimumHeight(serverLevel).orElse(0);
    return (level.isInsideBuildHeight(pos.above(minHeight + 2)) && 
      level.getFluidState(pos.above()).isEmpty());
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return ((double)level.getRandom().nextFloat() < 0.45D);
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    TreeGrower.AZALEA.growTree(level, level.getChunkSource().getGenerator(), pos, state, random);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
