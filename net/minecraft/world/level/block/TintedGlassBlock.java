package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class TintedGlassBlock extends TransparentBlock {
  public static final MapCodec<TintedGlassBlock> CODEC = simpleCodec(TintedGlassBlock::new);
  
  public MapCodec<TintedGlassBlock> codec() {
    return CODEC;
  }
  
  public TintedGlassBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return false;
  }
  
  protected int getLightDampening(BlockState state) {
    return 15;
  }
}
