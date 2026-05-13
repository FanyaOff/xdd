package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class ColoredFallingBlock extends FallingBlock {
  public static final MapCodec<ColoredFallingBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        ColorRGBA.CODEC.fieldOf("falling_dust_color").forGetter(b -> b.dustColor), 
        (App)propertiesCodec())
      .apply((Applicative)i, ColoredFallingBlock::new));
  
  protected final ColorRGBA dustColor;
  
  public MapCodec<? extends ColoredFallingBlock> codec() {
    return CODEC;
  }
  
  public ColoredFallingBlock(ColorRGBA dustColor, BlockBehaviour.Properties properties) {
    super(properties);
    this.dustColor = dustColor;
  }
  
  public int getDustColor(BlockState blockState, BlockGetter level, BlockPos pos) {
    return this.dustColor.rgba();
  }
}
