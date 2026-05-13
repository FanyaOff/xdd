package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class WoolCarpetBlock extends CarpetBlock {
  public static final MapCodec<WoolCarpetBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        DyeColor.CODEC.fieldOf("color").forGetter(WoolCarpetBlock::getColor), 
        (App)propertiesCodec())
      .apply((Applicative)i, WoolCarpetBlock::new));
  
  private final DyeColor color;
  
  public MapCodec<WoolCarpetBlock> codec() {
    return CODEC;
  }
  
  protected WoolCarpetBlock(DyeColor color, BlockBehaviour.Properties properties) {
    super(properties);
    this.color = color;
  }
  
  public DyeColor getColor() {
    return this.color;
  }
}
