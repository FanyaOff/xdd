package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class RootedDirtBlock extends Block implements BonemealableBlock {
  public static final MapCodec<RootedDirtBlock> CODEC = simpleCodec(RootedDirtBlock::new);
  
  public MapCodec<RootedDirtBlock> codec() {
    return CODEC;
  }
  
  public RootedDirtBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return (level.getBlockState(pos.below()).isAir() && level.isInsideBuildHeight(pos.below()));
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    level.setBlockAndUpdate(pos.below(), Blocks.HANGING_ROOTS.defaultBlockState());
  }
  
  public BlockPos getParticlePos(BlockPos blockPos) {
    return blockPos.below();
  }
}
