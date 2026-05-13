package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class PressurePlateBlock extends BasePressurePlateBlock {
  public static final MapCodec<PressurePlateBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockSetType.CODEC.fieldOf("block_set_type").forGetter(b -> b.type), 
        (App)propertiesCodec())
      .apply((Applicative)i, PressurePlateBlock::new));
  
  public MapCodec<PressurePlateBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  protected PressurePlateBlock(BlockSetType type, BlockBehaviour.Properties properties) {
    super(properties, type);
    registerDefaultState(this.stateDefinition.any().setValue(POWERED, Boolean.valueOf(false)));
  }
  
  protected int getSignalForState(BlockState state) {
    return (Boolean)state.getValue(POWERED) ? 15 : 0;
  }
  
  protected BlockState setSignalForState(BlockState state, int signal) {
    return state.setValue(POWERED, Boolean.valueOf((signal > 0)));
  }
  
  protected int getSignalStrength(Level level, BlockPos pos) {
    switch (this.type.pressurePlateSensitivity()) {
      default:
        throw new MatchException(null, null);
      case EVERYTHING:
      
      case MOBS:
        break;
    } 
    Class<? extends Entity> entityClass = LivingEntity.class;
    return (getEntityCount(level, TOUCH_AABB.move(pos), entityClass) > 0) ? 15 : 0;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(POWERED);
  }
}
