package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class HugeMushroomBlock extends Block {
  public static final MapCodec<HugeMushroomBlock> CODEC = simpleCodec(HugeMushroomBlock::new);
  
  public MapCodec<HugeMushroomBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty NORTH = PipeBlock.NORTH;
  
  public static final BooleanProperty EAST = PipeBlock.EAST;
  
  public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
  
  public static final BooleanProperty WEST = PipeBlock.WEST;
  
  public static final BooleanProperty UP = PipeBlock.UP;
  
  public static final BooleanProperty DOWN = PipeBlock.DOWN;
  
  private static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = PipeBlock.PROPERTY_BY_DIRECTION;
  
  public HugeMushroomBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(NORTH, Boolean.valueOf(true)).setValue(EAST, Boolean.valueOf(true)).setValue(SOUTH, Boolean.valueOf(true)).setValue(WEST, Boolean.valueOf(true)).setValue(UP, Boolean.valueOf(true)).setValue(DOWN, Boolean.valueOf(true)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockGetter level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    return defaultBlockState()
      .setValue(DOWN, Boolean.valueOf(!level.getBlockState(pos.below()).is(this)))
      .setValue(UP, Boolean.valueOf(!level.getBlockState(pos.above()).is(this)))
      .setValue(NORTH, Boolean.valueOf(!level.getBlockState(pos.north()).is(this)))
      .setValue(EAST, Boolean.valueOf(!level.getBlockState(pos.east()).is(this)))
      .setValue(SOUTH, Boolean.valueOf(!level.getBlockState(pos.south()).is(this)))
      .setValue(WEST, Boolean.valueOf(!level.getBlockState(pos.west()).is(this)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (neighbourState.is(this))
      return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), Boolean.valueOf(false)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return 
      state.setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.NORTH)), state.getValue(NORTH))
      .setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.SOUTH)), state.getValue(SOUTH))
      .setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.EAST)), state.getValue(EAST))
      .setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.WEST)), state.getValue(WEST))
      .setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.UP)), state.getValue(UP))
      .setValue(PROPERTY_BY_DIRECTION.get(rotation.rotate(Direction.DOWN)), state.getValue(DOWN));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return 
      state.setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(Direction.NORTH)), state.getValue(NORTH))
      .setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(Direction.SOUTH)), state.getValue(SOUTH))
      .setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(Direction.EAST)), state.getValue(EAST))
      .setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(Direction.WEST)), state.getValue(WEST))
      .setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(Direction.UP)), state.getValue(UP))
      .setValue(PROPERTY_BY_DIRECTION.get(mirror.mirror(Direction.DOWN)), state.getValue(DOWN));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(UP, DOWN, NORTH, EAST, SOUTH, WEST);
  }
}
