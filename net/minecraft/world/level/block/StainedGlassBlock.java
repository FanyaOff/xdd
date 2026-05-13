package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class StainedGlassBlock extends TransparentBlock implements BeaconBeamBlock {
  public static final MapCodec<StainedGlassBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        DyeColor.CODEC.fieldOf("color").forGetter(StainedGlassBlock::getColor), 
        (App)propertiesCodec())
      .apply((Applicative)i, StainedGlassBlock::new));
  
  private final DyeColor color;
  
  public MapCodec<StainedGlassBlock> codec() {
    return CODEC;
  }
  
  public StainedGlassBlock(DyeColor color, BlockBehaviour.Properties properties) {
    super(properties);
    this.color = color;
  }
  
  public DyeColor getColor() {
    return this.color;
  }
}
