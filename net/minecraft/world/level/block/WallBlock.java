package net.minecraft.world.level.block;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WallBlock extends Block implements SimpleWaterloggedBlock {
  public static final MapCodec<WallBlock> CODEC = simpleCodec(WallBlock::new);
  
  public MapCodec<WallBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty UP = BlockStateProperties.UP;
  
  public static final EnumProperty<WallSide> EAST = BlockStateProperties.EAST_WALL;
  
  public static final EnumProperty<WallSide> NORTH = BlockStateProperties.NORTH_WALL;
  
  public static final EnumProperty<WallSide> SOUTH = BlockStateProperties.SOUTH_WALL;
  
  public static final EnumProperty<WallSide> WEST = BlockStateProperties.WEST_WALL;
  
  public static final Map<Direction, EnumProperty<WallSide>> PROPERTY_BY_DIRECTION = (Map<Direction, EnumProperty<WallSide>>)ImmutableMap.copyOf(Maps.newEnumMap(Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST)));
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private final Function<BlockState, VoxelShape> shapes;
  
  private final Function<BlockState, VoxelShape> collisionShapes;
  
  private static final VoxelShape TEST_SHAPE_POST = Block.column(2.0D, 0.0D, 16.0D);
  
  private static final Map<Direction, VoxelShape> TEST_SHAPES_WALL = Shapes.rotateHorizontal(Block.boxZ(2.0D, 16.0D, 0.0D, 9.0D));
  
  public WallBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(UP, Boolean.valueOf(true)).setValue(NORTH, WallSide.NONE).setValue(EAST, WallSide.NONE).setValue(SOUTH, WallSide.NONE).setValue(WEST, WallSide.NONE).setValue(WATERLOGGED, Boolean.valueOf(false)));
    this.shapes = makeShapes(16.0F, 14.0F);
    this.collisionShapes = makeShapes(24.0F, 24.0F);
  }
  
  private Function<BlockState, VoxelShape> makeShapes(float postHeight, float wallTop) {
    VoxelShape post = Block.column(8.0D, 0.0D, (double)postHeight);
    int width = 6;
    Map<Direction, VoxelShape> low = Shapes.rotateHorizontal(Block.boxZ(6.0D, 0.0D, (double)wallTop, 0.0D, 11.0D));
    Map<Direction, VoxelShape> tall = Shapes.rotateHorizontal(Block.boxZ(6.0D, 0.0D, (double)postHeight, 0.0D, 11.0D));
    return getShapeForEachState(state -> {
          VoxelShape shape = (Boolean)state.getValue(UP) ? post : Shapes.empty();
          for (Map.Entry<Direction, EnumProperty<WallSide>> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            switch ((WallSide)state.getValue((Property)entry.getValue())) {
              default:
                throw new MatchException(null, null);
              case NONE:
              
              case LOW:
              
              case TALL:
                break;
            } 
            shape = Shapes.or(shape, 

                
                (VoxelShape)tall.get(entry.getKey()));
          } 
          return shape;
        }, new Property[] { WATERLOGGED });
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.collisionShapes.apply(state);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  private boolean connectsTo(BlockState state, boolean faceSolid, Direction direction) {
    Block block = state.getBlock();
    boolean connectedFenceGate = (block instanceof FenceGateBlock && FenceGateBlock.connectsToDirection(state, direction));
    return (state.is(BlockTags.WALLS) || (!isExceptionForConnection(state) && faceSolid) || block instanceof IronBarsBlock || connectedFenceGate);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    LevelReader level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    BlockPos northPos = pos.north();
    BlockPos eastPos = pos.east();
    BlockPos southPos = pos.south();
    BlockPos westPos = pos.west();
    BlockPos topPos = pos.above();
    BlockState northState = level.getBlockState(northPos);
    BlockState eastState = level.getBlockState(eastPos);
    BlockState southState = level.getBlockState(southPos);
    BlockState westState = level.getBlockState(westPos);
    BlockState topState = level.getBlockState(topPos);
    boolean north = connectsTo(northState, northState.isFaceSturdy(level, northPos, Direction.SOUTH), Direction.SOUTH);
    boolean east = connectsTo(eastState, eastState.isFaceSturdy(level, eastPos, Direction.WEST), Direction.WEST);
    boolean south = connectsTo(southState, southState.isFaceSturdy(level, southPos, Direction.NORTH), Direction.NORTH);
    boolean west = connectsTo(westState, westState.isFaceSturdy(level, westPos, Direction.EAST), Direction.EAST);
    BlockState state = defaultBlockState().setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
    return updateShape(level, state, topPos, topState, north, east, south, west);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour == Direction.DOWN)
      return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random); 
    if (directionToNeighbour == Direction.UP)
      return topUpdate(level, state, neighbourPos, neighbourState); 
    return sideUpdate(level, pos, state, neighbourPos, neighbourState, directionToNeighbour);
  }
  
  private static boolean isConnected(BlockState state, Property<WallSide> northWall) {
    return (state.getValue(northWall) != WallSide.NONE);
  }
  
  private static boolean isCovered(VoxelShape aboveShape, VoxelShape testShape) {
    return !Shapes.joinIsNotEmpty(testShape, aboveShape, BooleanOp.ONLY_FIRST);
  }
  
  private BlockState topUpdate(LevelReader level, BlockState state, BlockPos topPos, BlockState topNeighbour) {
    boolean north = isConnected(state, NORTH);
    boolean east = isConnected(state, EAST);
    boolean south = isConnected(state, SOUTH);
    boolean west = isConnected(state, WEST);
    return updateShape(level, state, topPos, topNeighbour, north, east, south, west);
  }
  
  private BlockState sideUpdate(LevelReader level, BlockPos pos, BlockState state, BlockPos neighbourPos, BlockState neighbour, Direction direction) {
    Direction opposite = direction.getOpposite();
    boolean isNorthConnected = (direction == Direction.NORTH) ? connectsTo(neighbour, neighbour.isFaceSturdy(level, neighbourPos, opposite), opposite) : isConnected(state, NORTH);
    boolean isEastConnected = (direction == Direction.EAST) ? connectsTo(neighbour, neighbour.isFaceSturdy(level, neighbourPos, opposite), opposite) : isConnected(state, EAST);
    boolean isSouthConnected = (direction == Direction.SOUTH) ? connectsTo(neighbour, neighbour.isFaceSturdy(level, neighbourPos, opposite), opposite) : isConnected(state, SOUTH);
    boolean isWestConnected = (direction == Direction.WEST) ? connectsTo(neighbour, neighbour.isFaceSturdy(level, neighbourPos, opposite), opposite) : isConnected(state, WEST);
    BlockPos above = pos.above();
    BlockState aboveState = level.getBlockState(above);
    return updateShape(level, state, above, aboveState, isNorthConnected, isEastConnected, isSouthConnected, isWestConnected);
  }
  
  private BlockState updateShape(LevelReader level, BlockState state, BlockPos topPos, BlockState topNeighbour, boolean north, boolean east, boolean south, boolean west) {
    VoxelShape aboveShape = topNeighbour.getCollisionShape(level, topPos).getFaceShape(Direction.DOWN);
    BlockState sidesUpdatedState = updateSides(state, north, east, south, west, aboveShape);
    return sidesUpdatedState.setValue(UP, Boolean.valueOf(shouldRaisePost(sidesUpdatedState, topNeighbour, aboveShape)));
  }
  
  private boolean shouldRaisePost(BlockState state, BlockState topNeighbour, VoxelShape aboveShape) {
    boolean topNeighbourHasPost = (topNeighbour.getBlock() instanceof WallBlock && (Boolean)topNeighbour.getValue(UP));
    if (topNeighbourHasPost)
      return true; 
    WallSide northWall = (WallSide)state.getValue(NORTH);
    WallSide southWall = (WallSide)state.getValue(SOUTH);
    WallSide eastWall = (WallSide)state.getValue(EAST);
    WallSide westWall = (WallSide)state.getValue(WEST);
    boolean southNone = (southWall == WallSide.NONE);
    boolean westNone = (westWall == WallSide.NONE);
    boolean eastNone = (eastWall == WallSide.NONE);
    boolean northNone = (northWall == WallSide.NONE);
    boolean hasCorner = ((northNone && southNone && westNone && eastNone) || northNone != southNone || westNone != eastNone);
    if (hasCorner)
      return true; 
    boolean hasHighWall = ((northWall == WallSide.TALL && southWall == WallSide.TALL) || (eastWall == WallSide.TALL && westWall == WallSide.TALL));
    if (hasHighWall)
      return false; 
    return (topNeighbour.is(BlockTags.WALL_POST_OVERRIDE) || isCovered(aboveShape, TEST_SHAPE_POST));
  }
  
  private BlockState updateSides(BlockState state, boolean northConnection, boolean eastConnection, boolean southConnection, boolean westConnection, VoxelShape aboveShape) {
    return 
      state.setValue(NORTH, makeWallState(northConnection, aboveShape, TEST_SHAPES_WALL.get(Direction.NORTH)))
      .setValue(EAST, makeWallState(eastConnection, aboveShape, TEST_SHAPES_WALL.get(Direction.EAST)))
      .setValue(SOUTH, makeWallState(southConnection, aboveShape, TEST_SHAPES_WALL.get(Direction.SOUTH)))
      .setValue(WEST, makeWallState(westConnection, aboveShape, TEST_SHAPES_WALL.get(Direction.WEST)));
  }
  
  private WallSide makeWallState(boolean connectsToSide, VoxelShape aboveShape, VoxelShape testShape) {
    if (connectsToSide) {
      if (isCovered(aboveShape, testShape))
        return WallSide.TALL; 
      return WallSide.LOW;
    } 
    return WallSide.NONE;
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return !((Boolean)state.getValue(WATERLOGGED));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(UP, NORTH, EAST, WEST, SOUTH, WATERLOGGED);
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
}
