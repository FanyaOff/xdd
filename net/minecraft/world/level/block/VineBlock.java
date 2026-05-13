package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VineBlock extends Block {
  public static final MapCodec<VineBlock> CODEC = simpleCodec(VineBlock::new);
  
  public MapCodec<VineBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty UP = PipeBlock.UP;
  
  public static final BooleanProperty NORTH = PipeBlock.NORTH;
  
  public static final BooleanProperty EAST = PipeBlock.EAST;
  
  public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
  
  public static final BooleanProperty WEST = PipeBlock.WEST;
  
  public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = (Map<Direction, BooleanProperty>)PipeBlock.PROPERTY_BY_DIRECTION.entrySet().stream().filter(e -> (e.getKey() != Direction.DOWN)).collect(Util.toMap());
  
  private final Function<BlockState, VoxelShape> shapes;
  
  public VineBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(UP, Boolean.valueOf(false)).setValue(NORTH, Boolean.valueOf(false)).setValue(EAST, Boolean.valueOf(false)).setValue(SOUTH, Boolean.valueOf(false)).setValue(WEST, Boolean.valueOf(false)));
    this.shapes = makeShapes();
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    Map<Direction, VoxelShape> shapes = Shapes.rotateAll(Block.boxZ(16.0D, 0.0D, 1.0D));
    return getShapeForEachState(state -> {
          VoxelShape shape = Shapes.empty();
          for (Map.Entry<Direction, BooleanProperty> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            if ((Boolean)state.getValue(entry.getValue()))
              shape = Shapes.or(shape, (VoxelShape)shapes.get(entry.getKey())); 
          } 
          return shape.isEmpty() ? Shapes.block() : shape;
        });
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return true;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return hasFaces(getUpdatedState(state, level, pos));
  }
  
  private boolean hasFaces(BlockState blockState) {
    return (countFaces(blockState) > 0);
  }
  
  private int countFaces(BlockState blockState) {
    int count = 0;
    for (BooleanProperty property : PROPERTY_BY_DIRECTION.values()) {
      if ((Boolean)blockState.getValue(property))
        count++; 
    } 
    return count;
  }
  
  private boolean canSupportAtFace(BlockGetter level, BlockPos pos, Direction direction) {
    if (direction == Direction.DOWN)
      return false; 
    BlockPos relative = pos.relative(direction);
    if (isAcceptableNeighbour(level, relative, direction))
      return true; 
    if (direction.getAxis() != Direction.Axis.Y) {
      BooleanProperty property = PROPERTY_BY_DIRECTION.get(direction);
      BlockState aboveState = level.getBlockState(pos.above());
      return (aboveState.is(this) && (Boolean)aboveState.getValue(property));
    } 
    return false;
  }
  
  public static boolean isAcceptableNeighbour(BlockGetter level, BlockPos neighbourPos, Direction directionToNeighbour) {
    return MultifaceBlock.canAttachTo(level, directionToNeighbour, neighbourPos, level.getBlockState(neighbourPos));
  }
  
  private BlockState getUpdatedState(BlockState state, BlockGetter level, BlockPos pos) {
    BlockPos abovePos = pos.above();
    if ((Boolean)state.getValue(UP))
      state = state.setValue(UP, Boolean.valueOf(isAcceptableNeighbour(level, abovePos, Direction.DOWN))); 
    BlockState aboveState = null;
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BooleanProperty property = getPropertyForFace(direction);
      if ((Boolean)state.getValue(property)) {
        boolean canSupport = canSupportAtFace(level, pos, direction);
        if (!canSupport) {
          if (aboveState == null)
            aboveState = level.getBlockState(abovePos); 
          canSupport = (aboveState.is(this) && (Boolean)aboveState.getValue(property));
        } 
        state = state.setValue(property, Boolean.valueOf(canSupport));
      } 
    } 
    return state;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN)
      return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random); 
    BlockState blockState = getUpdatedState(state, level, pos);
    if (!hasFaces(blockState))
      return Blocks.AIR.defaultBlockState(); 
    return blockState;
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!level.getGameRules().get(GameRules.SPREAD_VINES))
      return; 
    if (random.nextInt(4) != 0)
      return; 
    Direction testDirection = Direction.getRandom(random);
    BlockPos abovePos = pos.above();
    if (testDirection.getAxis().isHorizontal() && !((Boolean)state.getValue(getPropertyForFace(testDirection)))) {
      if (!canSpread(level, pos))
        return; 
      BlockPos testPos = pos.relative(testDirection);
      BlockState edgeState = level.getBlockState(testPos);
      if (edgeState.isAir()) {
        Direction cwDirection = testDirection.getClockWise();
        Direction ccwDirection = testDirection.getCounterClockWise();
        boolean cwHasConnectingFace = (Boolean)state.getValue(getPropertyForFace(cwDirection));
        boolean ccwHasConnectingFace = (Boolean)state.getValue(getPropertyForFace(ccwDirection));
        BlockPos cwTestPos = testPos.relative(cwDirection);
        BlockPos ccwTestPos = testPos.relative(ccwDirection);
        if (cwHasConnectingFace && isAcceptableNeighbour(level, cwTestPos, cwDirection)) {
          level.setBlock(testPos, defaultBlockState().setValue(getPropertyForFace(cwDirection), Boolean.valueOf(true)), 2);
        } else if (ccwHasConnectingFace && isAcceptableNeighbour(level, ccwTestPos, ccwDirection)) {
          level.setBlock(testPos, defaultBlockState().setValue(getPropertyForFace(ccwDirection), Boolean.valueOf(true)), 2);
        } else {
          Direction opposite = testDirection.getOpposite();
          if (cwHasConnectingFace && level.isEmptyBlock(cwTestPos) && isAcceptableNeighbour(level, pos.relative(cwDirection), opposite)) {
            level.setBlock(cwTestPos, defaultBlockState().setValue(getPropertyForFace(opposite), Boolean.valueOf(true)), 2);
          } else if (ccwHasConnectingFace && level.isEmptyBlock(ccwTestPos) && isAcceptableNeighbour(level, pos.relative(ccwDirection), opposite)) {
            level.setBlock(ccwTestPos, defaultBlockState().setValue(getPropertyForFace(opposite), Boolean.valueOf(true)), 2);
          } else if ((double)random.nextFloat() < 0.05D && isAcceptableNeighbour(level, testPos.above(), Direction.UP)) {
            level.setBlock(testPos, defaultBlockState().setValue(UP, Boolean.valueOf(true)), 2);
          } 
        } 
      } else if (isAcceptableNeighbour(level, testPos, testDirection)) {
        level.setBlock(pos, state.setValue(getPropertyForFace(testDirection), Boolean.valueOf(true)), 2);
      } 
      return;
    } 
    if (testDirection == Direction.UP && pos.getY() < level.getMaxY()) {
      if (canSupportAtFace(level, pos, testDirection)) {
        level.setBlock(pos, state.setValue(UP, Boolean.valueOf(true)), 2);
        return;
      } 
      if (level.isEmptyBlock(abovePos)) {
        if (!canSpread(level, pos))
          return; 
        BlockState aboveState = state;
        for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
          if (random.nextBoolean() || !isAcceptableNeighbour(level, abovePos.relative(direction), direction))
            aboveState = aboveState.setValue(getPropertyForFace(direction), Boolean.valueOf(false)); 
        } 
        if (hasHorizontalConnection(aboveState))
          level.setBlock(abovePos, aboveState, 2); 
        return;
      } 
    } 
    if (pos.getY() > level.getMinY()) {
      BlockPos belowPos = pos.below();
      BlockState belowState = level.getBlockState(belowPos);
      if (belowState.isAir() || belowState.is(this)) {
        BlockState before = belowState.isAir() ? defaultBlockState() : belowState;
        BlockState after = copyRandomFaces(state, before, random);
        if (before != after && hasHorizontalConnection(after))
          level.setBlock(belowPos, after, 2); 
      } 
    } 
  }
  
  private BlockState copyRandomFaces(BlockState from, BlockState to, RandomSource random) {
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      if (random.nextBoolean()) {
        BooleanProperty propertyForFace = getPropertyForFace(direction);
        if ((Boolean)from.getValue(propertyForFace))
          to = to.setValue(propertyForFace, Boolean.valueOf(true)); 
      } 
    } 
    return to;
  }
  
  private boolean hasHorizontalConnection(BlockState state) {
    return ((Boolean)state.getValue(NORTH) || (Boolean)state.getValue(EAST) || (Boolean)state.getValue(SOUTH) || (Boolean)state.getValue(WEST));
  }
  
  private boolean canSpread(BlockGetter level, BlockPos pos) {
    int radius = 4;
    Iterable<BlockPos> iterable = BlockPos.betweenClosed(
        pos.getX() - 4, pos.getY() - 1, pos.getZ() - 4, 
        pos.getX() + 4, pos.getY() + 1, pos.getZ() + 4);
    int max = 5;
    for (BlockPos blockPos : iterable) {
      if (level.getBlockState(blockPos).is(this))
        if (--max <= 0)
          return false;  
    } 
    return true;
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    BlockState clickedState = context.getLevel().getBlockState(context.getClickedPos());
    if (clickedState.is(this))
      return (countFaces(clickedState) < PROPERTY_BY_DIRECTION.size()); 
    return super.canBeReplaced(state, context);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState clickedState = context.getLevel().getBlockState(context.getClickedPos());
    boolean clickedVine = clickedState.is(this);
    BlockState result = clickedVine ? clickedState : defaultBlockState();
    for (Direction direction : context.getNearestLookingDirections()) {
      if (direction != Direction.DOWN) {
        BooleanProperty face = getPropertyForFace(direction);
        boolean faceOccupied = (clickedVine && (Boolean)clickedState.getValue(face));
        if (!faceOccupied && canSupportAtFace(context.getLevel(), context.getClickedPos(), direction))
          return result.setValue(face, Boolean.valueOf(true)); 
      } 
    } 
    return clickedVine ? result : null;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(UP, NORTH, EAST, SOUTH, WEST);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    switch (rotation) {
      case CLOCKWISE_180:
      
      case COUNTERCLOCKWISE_90:
      
      case CLOCKWISE_90:
      
      default:
        break;
    } 
    return 


      
      state;
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    switch (mirror) {
      case LEFT_RIGHT:
        return state.setValue(NORTH, state.getValue(SOUTH)).setValue(SOUTH, state.getValue(NORTH));
      case FRONT_BACK:
        return state.setValue(EAST, state.getValue(WEST)).setValue(WEST, state.getValue(EAST));
    } 
    return super.mirror(state, mirror);
  }
  
  public static BooleanProperty getPropertyForFace(Direction direction) {
    return PROPERTY_BY_DIRECTION.get(direction);
  }
}
