package net.minecraft.world.level.block;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MossyCarpetBlock extends Block implements BonemealableBlock {
  public static final MapCodec<MossyCarpetBlock> CODEC = simpleCodec(MossyCarpetBlock::new);
  
  public MapCodec<MossyCarpetBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty BASE = BlockStateProperties.BOTTOM;
  
  public static final EnumProperty<WallSide> NORTH = BlockStateProperties.NORTH_WALL;
  
  public static final EnumProperty<WallSide> EAST = BlockStateProperties.EAST_WALL;
  
  public static final EnumProperty<WallSide> SOUTH = BlockStateProperties.SOUTH_WALL;
  
  public static final EnumProperty<WallSide> WEST = BlockStateProperties.WEST_WALL;
  
  public static final Map<Direction, EnumProperty<WallSide>> PROPERTY_BY_DIRECTION = (Map<Direction, EnumProperty<WallSide>>)ImmutableMap.copyOf(Maps.newEnumMap(Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST)));
  
  private final Function<BlockState, VoxelShape> shapes;
  
  public MossyCarpetBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(BASE, Boolean.valueOf(true)).setValue(NORTH, WallSide.NONE).setValue(EAST, WallSide.NONE).setValue(SOUTH, WallSide.NONE).setValue(WEST, WallSide.NONE));
    this.shapes = makeShapes();
  }
  
  public Function<BlockState, VoxelShape> makeShapes() {
    Map<Direction, VoxelShape> low = Shapes.rotateHorizontal(Block.boxZ(16.0D, 0.0D, 10.0D, 0.0D, 1.0D));
    Map<Direction, VoxelShape> tall = Shapes.rotateAll(Block.boxZ(16.0D, 0.0D, 1.0D));
    return getShapeForEachState(state -> {
          VoxelShape shape = (Boolean)state.getValue(BASE) ? (VoxelShape)tall.get(Direction.DOWN) : Shapes.empty();
          for (Map.Entry<Direction, EnumProperty<WallSide>> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            switch ((WallSide)state.getValue((Property)entry.getValue())) {
              case LOW:
                shape = Shapes.or(shape, (VoxelShape)low.get(entry.getKey()));
              case TALL:
                shape = Shapes.or(shape, (VoxelShape)tall.get(entry.getKey()));
            } 
          } 
          return shape.isEmpty() ? Shapes.block() : shape;
        });
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (Boolean)state.getValue(BASE) ? this.shapes.apply(defaultBlockState()) : Shapes.empty();
  }
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return true;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState belowState = level.getBlockState(pos.below());
    if ((Boolean)state.getValue(BASE))
      return !belowState.isAir(); 
    return (belowState.is(this) && (Boolean)belowState.getValue(BASE));
  }
  
  private static boolean hasFaces(BlockState blockState) {
    if ((Boolean)blockState.getValue(BASE))
      return true; 
    for (EnumProperty<WallSide> property : PROPERTY_BY_DIRECTION.values()) {
      if (blockState.getValue(property) != WallSide.NONE)
        return true; 
    } 
    return false;
  }
  
  private static boolean canSupportAtFace(BlockGetter level, BlockPos pos, Direction direction) {
    if (direction == Direction.UP)
      return false; 
    return MultifaceBlock.canAttachTo(level, pos, direction);
  }
  
  private static BlockState getUpdatedState(BlockState state, BlockGetter level, BlockPos pos, boolean createSides) {
    BlockState aboveState = null;
    BlockState belowState = null;
    createSides |= (Boolean)state.getValue(BASE);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      EnumProperty<WallSide> property = getPropertyForFace(direction);
      WallSide side = canSupportAtFace(level, pos, direction) ? (createSides ? WallSide.LOW : (WallSide)state.getValue(property)) : WallSide.NONE;
      if (side == WallSide.LOW) {
        if (aboveState == null)
          aboveState = level.getBlockState(pos.above()); 
        if (aboveState.is(Blocks.PALE_MOSS_CARPET) && aboveState.getValue(property) != WallSide.NONE && !((Boolean)aboveState.getValue(BASE)))
          side = WallSide.TALL; 
        if (!((Boolean)state.getValue(BASE))) {
          if (belowState == null)
            belowState = level.getBlockState(pos.below()); 
          if (belowState.is(Blocks.PALE_MOSS_CARPET) && belowState.getValue(property) == WallSide.NONE)
            side = WallSide.NONE; 
        } 
      } 
      state = state.setValue(property, side);
    } 
    return state;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return getUpdatedState(defaultBlockState(), context.getLevel(), context.getClickedPos(), true);
  }
  
  public static void placeAt(LevelAccessor level, BlockPos pos, RandomSource random, int updateType) {
    BlockState simpleCarpetLayer = Blocks.PALE_MOSS_CARPET.defaultBlockState();
    BlockState adjustedCarpetLayer = getUpdatedState(simpleCarpetLayer, level, pos, true);
    level.setBlock(pos, adjustedCarpetLayer, updateType);
    Objects.requireNonNull(random);
    BlockState state = createTopperWithSideChance(level, pos, random::nextBoolean);
    if (!state.isAir()) {
      level.setBlock(pos.above(), state, updateType);
      BlockState updateBottomCarpet = getUpdatedState(adjustedCarpetLayer, level, pos, true);
      level.setBlock(pos, updateBottomCarpet, updateType);
    } 
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    if (level.isClientSide())
      return; 
    RandomSource random = level.getRandom();
    Objects.requireNonNull(random);
    BlockState topper = createTopperWithSideChance(level, pos, random::nextBoolean);
    if (!topper.isAir())
      level.setBlock(pos.above(), topper, 3); 
  }
  
  private static BlockState createTopperWithSideChance(BlockGetter level, BlockPos pos, BooleanSupplier sideSurvivalTest) {
    BlockPos above = pos.above();
    BlockState abovePreviousState = level.getBlockState(above);
    boolean isMossyCarpetAbove = abovePreviousState.is(Blocks.PALE_MOSS_CARPET);
    if ((isMossyCarpetAbove && (Boolean)abovePreviousState.getValue(BASE)) || (!isMossyCarpetAbove && !abovePreviousState.canBeReplaced()))
      return Blocks.AIR.defaultBlockState(); 
    BlockState noCarpetBaseState = Blocks.PALE_MOSS_CARPET.defaultBlockState().setValue(BASE, Boolean.valueOf(false));
    BlockState aboveState = getUpdatedState(noCarpetBaseState, level, pos.above(), true);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      EnumProperty<WallSide> property = getPropertyForFace(direction);
      if (aboveState.getValue(property) != WallSide.NONE && !sideSurvivalTest.getAsBoolean())
        aboveState = aboveState.setValue(property, WallSide.NONE); 
    } 
    if (hasFaces(aboveState) && aboveState != abovePreviousState)
      return aboveState; 
    return Blocks.AIR.defaultBlockState();
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (!state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    BlockState blockState = getUpdatedState(state, level, pos, false);
    if (!hasFaces(blockState))
      return Blocks.AIR.defaultBlockState(); 
    return blockState;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(BASE, NORTH, EAST, SOUTH, WEST);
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
      
      case FRONT_BACK:
      
      default:
        break;
    } 
    return 

      
      super.mirror(state, mirror);
  }
  
  public static EnumProperty<WallSide> getPropertyForFace(Direction direction) {
    return PROPERTY_BY_DIRECTION.get(direction);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return ((Boolean)state.getValue(BASE) && !createTopperWithSideChance(level, pos, () -> true).isAir());
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    BlockState topper = createTopperWithSideChance(level, pos, () -> true);
    if (!topper.isAir())
      level.setBlock(pos.above(), topper, 3); 
  }
}
