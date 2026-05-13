package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class WeightedPressurePlateBlock extends BasePressurePlateBlock {
  public static final MapCodec<WeightedPressurePlateBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)Codec.intRange(1, 1024).fieldOf("max_weight").forGetter(b -> b.maxWeight), (App)
        BlockSetType.CODEC.fieldOf("block_set_type").forGetter(b -> b.type), 
        (App)propertiesCodec())
      .apply((Applicative)i, WeightedPressurePlateBlock::new));
  
  public MapCodec<WeightedPressurePlateBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty POWER = BlockStateProperties.POWER;
  
  private final int maxWeight;
  
  protected WeightedPressurePlateBlock(int maxWeight, BlockSetType type, BlockBehaviour.Properties properties) {
    super(properties, type);
    registerDefaultState(this.stateDefinition.any().setValue(POWER, Integer.valueOf(0)));
    this.maxWeight = maxWeight;
  }
  
  protected int getSignalStrength(Level level, BlockPos pos) {
    int count = Math.min(getEntityCount(level, TOUCH_AABB.move(pos), Entity.class), this.maxWeight);
    if (count > 0) {
      float percent = (float)Math.min(this.maxWeight, count) / (float)this.maxWeight;
      return Mth.ceil(percent * 15.0F);
    } 
    return 0;
  }
  
  protected int getSignalForState(BlockState state) {
    return (Integer)state.getValue(POWER);
  }
  
  protected BlockState setSignalForState(BlockState state, int signal) {
    return state.setValue(POWER, Integer.valueOf(signal));
  }
  
  protected int getPressedTime() {
    return 10;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(POWER);
  }
}
