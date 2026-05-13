package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class StainedGlassPaneBlock extends IronBarsBlock implements BeaconBeamBlock {
  public static final MapCodec<StainedGlassPaneBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        DyeColor.CODEC.fieldOf("color").forGetter(StainedGlassPaneBlock::getColor), 
        (App)propertiesCodec())
      .apply((Applicative)i, StainedGlassPaneBlock::new));
  
  private final DyeColor color;
  
  public MapCodec<StainedGlassPaneBlock> codec() {
    return CODEC;
  }
  
  public StainedGlassPaneBlock(DyeColor color, BlockBehaviour.Properties properties) {
    super(properties);
    this.color = color;
    registerDefaultState(this.stateDefinition.any().setValue(NORTH, Boolean.valueOf(false)).setValue(EAST, Boolean.valueOf(false)).setValue(SOUTH, Boolean.valueOf(false)).setValue(WEST, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  public DyeColor getColor() {
    return this.color;
  }
}
