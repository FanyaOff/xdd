package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class NetherrackBlock extends Block implements BonemealableBlock {
  public static final MapCodec<NetherrackBlock> CODEC = simpleCodec(NetherrackBlock::new);
  
  public MapCodec<NetherrackBlock> codec() {
    return CODEC;
  }
  
  public NetherrackBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    if (!level.getBlockState(pos.above()).propagatesSkylightDown())
      return false; 
    for (BlockPos blockPos : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
      if (level.getBlockState(blockPos).is(BlockTags.NYLIUM))
        return true; 
    } 
    return false;
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    boolean foundRed = false;
    boolean foundBlue = false;
    for (BlockPos blockPos : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
      BlockState blockState = level.getBlockState(blockPos);
      if (blockState.is(Blocks.WARPED_NYLIUM))
        foundBlue = true; 
      if (blockState.is(Blocks.CRIMSON_NYLIUM))
        foundRed = true; 
      if (foundBlue && foundRed)
        break; 
    } 
    if (foundBlue && foundRed) {
      level.setBlock(pos, random.nextBoolean() ? Blocks.WARPED_NYLIUM.defaultBlockState() : Blocks.CRIMSON_NYLIUM.defaultBlockState(), 3);
    } else if (foundBlue) {
      level.setBlock(pos, Blocks.WARPED_NYLIUM.defaultBlockState(), 3);
    } else if (foundRed) {
      level.setBlock(pos, Blocks.CRIMSON_NYLIUM.defaultBlockState(), 3);
    } 
  }
  
  public BonemealableBlock.Type getType() {
    return BonemealableBlock.Type.NEIGHBOR_SPREADER;
  }
}
