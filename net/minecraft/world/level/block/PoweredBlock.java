package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class PoweredBlock extends Block {
  public static final MapCodec<PoweredBlock> CODEC = simpleCodec(PoweredBlock::new);
  
  public MapCodec<PoweredBlock> codec() {
    return CODEC;
  }
  
  public PoweredBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return 15;
  }
}
