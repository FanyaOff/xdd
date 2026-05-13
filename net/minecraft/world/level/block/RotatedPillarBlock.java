package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class RotatedPillarBlock extends Block {
  public static final MapCodec<RotatedPillarBlock> CODEC = simpleCodec(RotatedPillarBlock::new);
  
  public MapCodec<? extends RotatedPillarBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
  
  public RotatedPillarBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Y));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return rotatePillar(state, rotation);
  }
  
  public static BlockState rotatePillar(BlockState state, Rotation rotation) {
    switch (rotation) {
      case COUNTERCLOCKWISE_90:
      case CLOCKWISE_90:
        switch ((Direction.Axis)state.getValue(AXIS)) {
          case X:
            return state.setValue(AXIS, Direction.Axis.Z);
          case Z:
            return state.setValue(AXIS, Direction.Axis.X);
        } 
        return state;
    } 
    return state;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AXIS);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
  }
}
