package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MultifaceBlock extends Block implements SimpleWaterloggedBlock {
  public static final MapCodec<MultifaceBlock> CODEC = simpleCodec(MultifaceBlock::new);
  
  protected MapCodec<? extends MultifaceBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = PipeBlock.PROPERTY_BY_DIRECTION;
  
  protected static final Direction[] DIRECTIONS = Direction.values();
  
  private final Function<BlockState, VoxelShape> shapes;
  
  private final boolean canRotate;
  
  private final boolean canMirrorX;
  
  private final boolean canMirrorZ;
  
  public MultifaceBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(getDefaultMultifaceState(this.stateDefinition));
    this.shapes = makeShapes();
    this.canRotate = Direction.Plane.HORIZONTAL.stream().allMatch(this::isFaceSupported);
    this.canMirrorX = (Direction.Plane.HORIZONTAL.stream().filter(Direction.Axis.X).filter(this::isFaceSupported).count() % 2L == 0L);
    this.canMirrorZ = (Direction.Plane.HORIZONTAL.stream().filter(Direction.Axis.Z).filter(this::isFaceSupported).count() % 2L == 0L);
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    Map<Direction, VoxelShape> shapes = Shapes.rotateAll(Block.boxZ(16.0D, 0.0D, 1.0D));
    return getShapeForEachState(state -> {
          VoxelShape shape = Shapes.empty();
          for (Direction direction : DIRECTIONS) {
            if (hasFace(state, direction))
              shape = Shapes.or(shape, (VoxelShape)shapes.get(direction)); 
          } 
          return shape.isEmpty() ? Shapes.block() : shape;
        }, new Property[] { WATERLOGGED });
  }
  
  public static Set<Direction> availableFaces(BlockState state) {
    if (!(state.getBlock() instanceof MultifaceBlock))
      return Set.of(); 
    Set<Direction> faces = EnumSet.noneOf(Direction.class);
    for (Direction direction : Direction.values()) {
      if (hasFace(state, direction))
        faces.add(direction); 
    } 
    return faces;
  }
  
  public static Set<Direction> unpack(byte data) {
    Set<Direction> presentDirections = EnumSet.noneOf(Direction.class);
    for (Direction direction : Direction.values()) {
      if ((data & (byte)(1 << direction.ordinal())) > 0)
        presentDirections.add(direction); 
    } 
    return presentDirections;
  }
  
  public static byte pack(Collection<Direction> directions) {
    byte code = 0;
    for (Direction direction : directions)
      code = (byte)(code | 1 << direction.ordinal()); 
    return code;
  }
  
  protected boolean isFaceSupported(Direction faceDirection) {
    return true;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    for (Direction direction : DIRECTIONS) {
      if (isFaceSupported(direction))
        builder.add(getFaceProperty(direction)); 
    } 
    builder.add(WATERLOGGED);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (!hasAnyFace(state))
      return Blocks.AIR.defaultBlockState(); 
    if (!hasFace(state, directionToNeighbour) || canAttachTo(level, directionToNeighbour, neighbourPos, neighbourState))
      return state; 
    return removeFace(state, getFaceProperty(directionToNeighbour));
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    boolean hasAtLeastOneFace = false;
    for (Direction directionToNeighbour : DIRECTIONS) {
      if (hasFace(state, directionToNeighbour)) {
        if (!canAttachTo(level, pos, directionToNeighbour))
          return false; 
        hasAtLeastOneFace = true;
      } 
    } 
    return hasAtLeastOneFace;
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    return (!context.getItemInHand().is(asItem()) || hasAnyVacantFace(state));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Level level = context.getLevel();
    BlockPos placePos = context.getClickedPos();
    BlockState oldState = level.getBlockState(placePos);
    return Arrays.<Direction>stream(context.getNearestLookingDirections())
      .map(direction -> getStateForPlacement(oldState, level, placePos, direction))
      .filter(Objects::nonNull)
      .findFirst()
      .orElse(null);
  }
  
  public boolean isValidStateForPlacement(BlockGetter level, BlockState oldState, BlockPos placementPos, Direction placementDirection) {
    if (!isFaceSupported(placementDirection) || (oldState.is(this) && hasFace(oldState, placementDirection)))
      return false; 
    BlockPos neighbourPos = placementPos.relative(placementDirection);
    return canAttachTo(level, placementDirection, neighbourPos, level.getBlockState(neighbourPos));
  }
  
  public BlockState getStateForPlacement(BlockState oldState, BlockGetter level, BlockPos placementPos, Direction placementDirection) {
    BlockState newState;
    if (!isValidStateForPlacement(level, oldState, placementPos, placementDirection))
      return null; 
    if (oldState.is(this)) {
      newState = oldState;
    } else if (oldState.getFluidState().isSourceOfType(Fluids.WATER)) {
      newState = defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(true));
    } else {
      newState = defaultBlockState();
    } 
    return newState.setValue(getFaceProperty(placementDirection), Boolean.valueOf(true));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    if (!this.canRotate)
      return state; 
    Objects.requireNonNull(rotation);
    return mapDirections(state, rotation::rotate);
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    if (mirror == Mirror.FRONT_BACK && !this.canMirrorX)
      return state; 
    if (mirror == Mirror.LEFT_RIGHT && !this.canMirrorZ)
      return state; 
    Objects.requireNonNull(mirror);
    return mapDirections(state, mirror::mirror);
  }
  
  private BlockState mapDirections(BlockState state, Function<Direction, Direction> mapping) {
    BlockState newState = state;
    for (Direction direction : DIRECTIONS) {
      if (isFaceSupported(direction))
        newState = newState.setValue(getFaceProperty(mapping.apply(direction)), state.getValue(getFaceProperty(direction))); 
    } 
    return newState;
  }
  
  public static boolean hasFace(BlockState state, Direction faceDirection) {
    BooleanProperty property = getFaceProperty(faceDirection);
    return (Boolean)state.getValueOrElse(property, Boolean.valueOf(false));
  }
  
  public static boolean canAttachTo(BlockGetter level, BlockPos pos, Direction directionTowardsNeighbour) {
    BlockPos neighbourPos = pos.relative(directionTowardsNeighbour);
    BlockState blockState = level.getBlockState(neighbourPos);
    return canAttachTo(level, directionTowardsNeighbour, neighbourPos, blockState);
  }
  
  public static boolean canAttachTo(BlockGetter level, Direction directionTowardsNeighbour, BlockPos neighbourPos, BlockState neighbourState) {
    return (Block.isFaceFull(neighbourState.getBlockSupportShape(level, neighbourPos), directionTowardsNeighbour.getOpposite()) || 
      Block.isFaceFull(neighbourState.getCollisionShape(level, neighbourPos), directionTowardsNeighbour.getOpposite()));
  }
  
  private static BlockState removeFace(BlockState state, BooleanProperty property) {
    BlockState newState = state.setValue(property, Boolean.valueOf(false));
    if (hasAnyFace(newState))
      return newState; 
    return Blocks.AIR.defaultBlockState();
  }
  
  public static BooleanProperty getFaceProperty(Direction faceDirection) {
    return PROPERTY_BY_DIRECTION.get(faceDirection);
  }
  
  private static BlockState getDefaultMultifaceState(StateDefinition<Block, BlockState> stateDefinition) {
    BlockState state = stateDefinition.any().setValue(WATERLOGGED, Boolean.valueOf(false));
    for (BooleanProperty faceProperty : PROPERTY_BY_DIRECTION.values())
      state = state.trySetValue(faceProperty, Boolean.valueOf(false)); 
    return state;
  }
  
  protected static boolean hasAnyFace(BlockState state) {
    for (Direction direction : DIRECTIONS) {
      if (hasFace(state, direction))
        return true; 
    } 
    return false;
  }
  
  private static boolean hasAnyVacantFace(BlockState state) {
    for (Direction direction : DIRECTIONS) {
      if (!hasFace(state, direction))
        return true; 
    } 
    return false;
  }
}
