package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class TallFlowerBlock extends DoublePlantBlock implements BonemealableBlock {
  public static final MapCodec<TallFlowerBlock> CODEC = simpleCodec(TallFlowerBlock::new);
  
  public MapCodec<TallFlowerBlock> codec() {
    return CODEC;
  }
  
  public TallFlowerBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return true;
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    popResource(level, pos, new ItemStack(this));
  }
}
