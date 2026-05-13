package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;

public class RailBlock extends BaseRailBlock {
  public static final MapCodec<RailBlock> CODEC = simpleCodec(RailBlock::new);
  
  public MapCodec<RailBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<RailShape> SHAPE = BlockStateProperties.RAIL_SHAPE;
  
  protected RailBlock(BlockBehaviour.Properties properties) {
    super(false, properties);
    registerDefaultState(this.stateDefinition.any().setValue(SHAPE, RailShape.NORTH_SOUTH).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {
    if (block.defaultBlockState().isSignalSource() && 
      new RailState(level, pos, state).countPotentialConnections() == 3)
      updateDir(level, pos, state, false); 
  }
  
  public Property<RailShape> getShapeProperty() {
    return SHAPE;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    RailShape currentShape = (RailShape)state.getValue(SHAPE);
    RailShape newShape = rotate(currentShape, rotation);
    return state.setValue(SHAPE, newShape);
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    RailShape currentShape = (RailShape)state.getValue(SHAPE);
    RailShape newShape = mirror(currentShape, mirror);
    return state.setValue(SHAPE, newShape);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(SHAPE, WATERLOGGED);
  }
}
