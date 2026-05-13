package net.minecraft.world.level.block;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.redstone.DefaultRedstoneWireEvaluator;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.ExperimentalRedstoneWireEvaluator;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.redstone.RedstoneWireEvaluator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RedStoneWireBlock extends Block {
  public static final MapCodec<RedStoneWireBlock> CODEC = simpleCodec(RedStoneWireBlock::new);
  
  public MapCodec<RedStoneWireBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<RedstoneSide> NORTH = BlockStateProperties.NORTH_REDSTONE;
  
  public static final EnumProperty<RedstoneSide> EAST = BlockStateProperties.EAST_REDSTONE;
  
  public static final EnumProperty<RedstoneSide> SOUTH = BlockStateProperties.SOUTH_REDSTONE;
  
  public static final EnumProperty<RedstoneSide> WEST = BlockStateProperties.WEST_REDSTONE;
  
  public static final IntegerProperty POWER = BlockStateProperties.POWER;
  
  public static final Map<Direction, EnumProperty<RedstoneSide>> PROPERTY_BY_DIRECTION = (Map<Direction, EnumProperty<RedstoneSide>>)ImmutableMap.copyOf(Maps.newEnumMap(Map.of(Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST)));
  
  private static final int[] COLORS;
  
  private static final float PARTICLE_DENSITY = 0.2F;
  
  private final Function<BlockState, VoxelShape> shapes;
  
  private final BlockState crossState;
  
  static {
    COLORS = Util.<int[]>make(new int[16], list -> {
          for (int i = 0; i <= 15; i++) {
            float power = (float)i / 15.0F;
            float red = power * 0.6F + ((power > 0.0F) ? 0.4F : 0.3F);
            float green = Mth.clamp(power * power * 0.7F - 0.5F, 0.0F, 1.0F);
            float blue = Mth.clamp(power * power * 0.6F - 0.7F, 0.0F, 1.0F);
            list[i] = ARGB.colorFromFloat(1.0F, red, green, blue);
          } 
        });
  }
  
  private final RedstoneWireEvaluator evaluator = new DefaultRedstoneWireEvaluator(this);
  
  private boolean shouldSignal = true;
  
  public RedStoneWireBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(NORTH, RedstoneSide.NONE).setValue(EAST, RedstoneSide.NONE).setValue(SOUTH, RedstoneSide.NONE).setValue(WEST, RedstoneSide.NONE).setValue(POWER, Integer.valueOf(0)));
    this.shapes = makeShapes();
    this.crossState = defaultBlockState().setValue(NORTH, RedstoneSide.SIDE).setValue(EAST, RedstoneSide.SIDE).setValue(SOUTH, RedstoneSide.SIDE).setValue(WEST, RedstoneSide.SIDE);
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    int height = 1;
    int width = 10;
    VoxelShape dot = Block.column(10.0D, 0.0D, 1.0D);
    Map<Direction, VoxelShape> floor = Shapes.rotateHorizontal(Block.boxZ(10.0D, 0.0D, 1.0D, 0.0D, 8.0D));
    Map<Direction, VoxelShape> up = Shapes.rotateHorizontal(Block.boxZ(10.0D, 16.0D, 0.0D, 1.0D));
    return getShapeForEachState(state -> {
          VoxelShape shape = dot;
          for (Map.Entry<Direction, EnumProperty<RedstoneSide>> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            switch ((RedstoneSide)state.getValue((Property)entry.getValue())) {
              default:
                throw new MatchException(null, null);
              case UP:
              
              case SIDE:
              
              case NONE:
                break;
            } 
            shape = 

              
              shape;
          } 
          return shape;
        }, new Property[] { POWER });
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return getConnectionState(context.getLevel(), this.crossState, context.getClickedPos());
  }
  
  private BlockState getConnectionState(BlockGetter level, BlockState state, BlockPos pos) {
    boolean wasDot = isDot(state);
    state = getMissingConnections(level, defaultBlockState().setValue(POWER, state.getValue(POWER)), pos);
    if (wasDot && isDot(state))
      return state; 
    boolean north = ((RedstoneSide)state.getValue(NORTH)).isConnected();
    boolean south = ((RedstoneSide)state.getValue(SOUTH)).isConnected();
    boolean east = ((RedstoneSide)state.getValue(EAST)).isConnected();
    boolean west = ((RedstoneSide)state.getValue(WEST)).isConnected();
    boolean northSouthEmpty = (!north && !south);
    boolean eastWestEmpty = (!east && !west);
    if (!west && northSouthEmpty)
      state = state.setValue(WEST, RedstoneSide.SIDE); 
    if (!east && northSouthEmpty)
      state = state.setValue(EAST, RedstoneSide.SIDE); 
    if (!north && eastWestEmpty)
      state = state.setValue(NORTH, RedstoneSide.SIDE); 
    if (!south && eastWestEmpty)
      state = state.setValue(SOUTH, RedstoneSide.SIDE); 
    return state;
  }
  
  private BlockState getMissingConnections(BlockGetter level, BlockState state, BlockPos pos) {
    boolean canConnectUp = !level.getBlockState(pos.above()).isRedstoneConductor(level, pos);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      if (!((RedstoneSide)state.getValue(PROPERTY_BY_DIRECTION.get(direction))).isConnected()) {
        RedstoneSide sideConnection = getConnectingSide(level, pos, direction, canConnectUp);
        state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), sideConnection);
      } 
    } 
    return state;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN) {
      if (!canSurviveOn(level, neighbourPos, neighbourState))
        return Blocks.AIR.defaultBlockState(); 
      return state;
    } 
    if (directionToNeighbour == Direction.UP)
      return getConnectionState(level, state, pos); 
    RedstoneSide sideConnection = getConnectingSide(level, pos, directionToNeighbour);
    if (sideConnection.isConnected() == ((RedstoneSide)state.getValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour))).isConnected() && !isCross(state))
      return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), sideConnection); 
    return getConnectionState(level, this.crossState.setValue(POWER, state.getValue(POWER)).setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), sideConnection), pos);
  }
  
  private static boolean isCross(BlockState state) {
    return (((RedstoneSide)state.getValue(NORTH)).isConnected() && ((RedstoneSide)state.getValue(SOUTH)).isConnected() && ((RedstoneSide)state.getValue(EAST)).isConnected() && ((RedstoneSide)state.getValue(WEST)).isConnected());
  }
  
  private static boolean isDot(BlockState state) {
    return (!((RedstoneSide)state.getValue(NORTH)).isConnected() && !((RedstoneSide)state.getValue(SOUTH)).isConnected() && !((RedstoneSide)state.getValue(EAST)).isConnected() && !((RedstoneSide)state.getValue(WEST)).isConnected());
  }
  
  protected void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos, int updateFlags, int updateLimit) {
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      RedstoneSide value = (RedstoneSide)state.getValue(PROPERTY_BY_DIRECTION.get(direction));
      if (value != RedstoneSide.NONE && !level.getBlockState(blockPos.setWithOffset(pos, direction)).is(this)) {
        blockPos.move(Direction.DOWN);
        BlockState blockStateDown = level.getBlockState(blockPos);
        if (blockStateDown.is(this)) {
          BlockPos neighborPos = blockPos.relative(direction.getOpposite());
          level.neighborShapeChanged(direction.getOpposite(), blockPos, neighborPos, level.getBlockState(neighborPos), updateFlags, updateLimit);
        } 
        blockPos.setWithOffset(pos, direction).move(Direction.UP);
        BlockState blockStateUp = level.getBlockState(blockPos);
        if (blockStateUp.is(this)) {
          BlockPos neighborPos = blockPos.relative(direction.getOpposite());
          level.neighborShapeChanged(direction.getOpposite(), blockPos, neighborPos, level.getBlockState(neighborPos), updateFlags, updateLimit);
        } 
      } 
    } 
  }
  
  private RedstoneSide getConnectingSide(BlockGetter level, BlockPos pos, Direction direction) {
    return getConnectingSide(level, pos, direction, !level.getBlockState(pos.above()).isRedstoneConductor(level, pos));
  }
  
  private RedstoneSide getConnectingSide(BlockGetter level, BlockPos pos, Direction direction, boolean canConnectUp) {
    BlockPos relativePos = pos.relative(direction);
    BlockState relativeState = level.getBlockState(relativePos);
    if (canConnectUp) {
      boolean isPlaceableAbove = (relativeState.getBlock() instanceof TrapDoorBlock || canSurviveOn(level, relativePos, relativeState));
      if (isPlaceableAbove && shouldConnectTo(level.getBlockState(relativePos.above()))) {
        if (relativeState.isFaceSturdy(level, relativePos, direction.getOpposite()))
          return RedstoneSide.UP; 
        return RedstoneSide.SIDE;
      } 
    } 
    if (shouldConnectTo(relativeState, direction) || (!relativeState.isRedstoneConductor(level, relativePos) && shouldConnectTo(level.getBlockState(relativePos.below()))))
      return RedstoneSide.SIDE; 
    return RedstoneSide.NONE;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos below = pos.below();
    BlockState belowState = level.getBlockState(below);
    return canSurviveOn(level, below, belowState);
  }
  
  private boolean canSurviveOn(BlockGetter level, BlockPos relativePos, BlockState relativeState) {
    return (relativeState.isFaceSturdy(level, relativePos, Direction.UP) || relativeState.is(Blocks.HOPPER));
  }
  
  private void updatePowerStrength(Level level, BlockPos pos, BlockState state, Orientation orientation, boolean shapeUpdateWiresAroundInitialPosition) {
    if (useExperimentalEvaluator(level)) {
      new ExperimentalRedstoneWireEvaluator(this).updatePowerStrength(level, pos, state, orientation, shapeUpdateWiresAroundInitialPosition);
    } else {
      this.evaluator.updatePowerStrength(level, pos, state, orientation, shapeUpdateWiresAroundInitialPosition);
    } 
  }
  
  public int getBlockSignal(Level level, BlockPos pos) {
    this.shouldSignal = false;
    int blockSignal = level.getBestNeighborSignal(pos);
    this.shouldSignal = true;
    return blockSignal;
  }
  
  private void checkCornerChangeAt(Level level, BlockPos pos) {
    if (!level.getBlockState(pos).is(this))
      return; 
    level.updateNeighborsAt(pos, this);
    for (Direction direction : Direction.values())
      level.updateNeighborsAt(pos.relative(direction), this); 
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.is(state.getBlock()) || level.isClientSide())
      return; 
    updatePowerStrength(level, pos, state, null, true);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.VERTICAL)
      level.updateNeighborsAt(pos.relative(direction), this); 
    updateNeighborsOfNeighboringWires(level, pos);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (movedByPiston)
      return; 
    for (Direction direction : Direction.values())
      level.updateNeighborsAt(pos.relative(direction), this); 
    updatePowerStrength(level, pos, state, null, false);
    updateNeighborsOfNeighboringWires(level, pos);
  }
  
  private void updateNeighborsOfNeighboringWires(Level level, BlockPos pos) {
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL)
      checkCornerChangeAt(level, pos.relative(direction)); 
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BlockPos target = pos.relative(direction);
      if (level.getBlockState(target).isRedstoneConductor(level, target)) {
        checkCornerChangeAt(level, target.above());
        continue;
      } 
      checkCornerChangeAt(level, target.below());
    } 
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide())
      return; 
    if (block == this && useExperimentalEvaluator(level))
      return; 
    if (state.canSurvive(level, pos)) {
      updatePowerStrength(level, pos, state, orientation, false);
    } else {
      dropResources(state, level, pos);
      level.removeBlock(pos, false);
    } 
  }
  
  private static boolean useExperimentalEvaluator(Level level) {
    return level.enabledFeatures().contains(FeatureFlags.REDSTONE_EXPERIMENTS);
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if (!this.shouldSignal)
      return 0; 
    return state.getSignal(level, pos, direction);
  }
  
  protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if (!this.shouldSignal || direction == Direction.DOWN)
      return 0; 
    int power = ownSignal(state, level, pos);
    if (power == 0)
      return 0; 
    if (direction == Direction.UP || ((RedstoneSide)getConnectionState(level, state, pos).getValue(PROPERTY_BY_DIRECTION.get(direction.getOpposite()))).isConnected())
      return power; 
    return 0;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Integer)state.getValue(POWER);
  }
  
  protected static boolean shouldConnectTo(BlockState blockState) {
    return shouldConnectTo(blockState, null);
  }
  
  protected static boolean shouldConnectTo(BlockState blockState, Direction direction) {
    if (blockState.is(Blocks.REDSTONE_WIRE))
      return true; 
    if (blockState.is(Blocks.REPEATER)) {
      Direction repeaterDirection = (Direction)blockState.getValue(RepeaterBlock.FACING);
      return (repeaterDirection == direction || repeaterDirection.getOpposite() == direction);
    } 
    if (blockState.is(Blocks.OBSERVER))
      return (direction == blockState.getValue(ObserverBlock.FACING)); 
    return (blockState.isSignalSource() && direction != null);
  }
  
  protected boolean isSignalSource(BlockState state) {
    return this.shouldSignal;
  }
  
  public static int getColorForPower(int power) {
    return COLORS[power];
  }
  
  private static void spawnParticlesAlongLine(Level level, RandomSource random, BlockPos pos, int color, Direction side, Direction along, float from, float to) {
    float span = to - from;
    if (random.nextFloat() >= 0.2F * span)
      return; 
    float sideOfBlock = 0.4375F;
    float positionOnLine = from + span * random.nextFloat();
    double x = 0.5D + (double)(0.4375F * (float)side.getStepX()) + (double)(positionOnLine * (float)along.getStepX());
    double y = 0.5D + (double)(0.4375F * (float)side.getStepY()) + (double)(positionOnLine * (float)along.getStepY());
    double z = 0.5D + (double)(0.4375F * (float)side.getStepZ()) + (double)(positionOnLine * (float)along.getStepZ());
    level.addParticle(new DustParticleOptions(color, 1.0F), (double)pos.getX() + x, (double)pos.getY() + y, (double)pos.getZ() + z, 0.0D, 0.0D, 0.0D);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    int power = (Integer)state.getValue(POWER);
    if (power == 0)
      return; 
    for (Direction horizontal : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      RedstoneSide connection = (RedstoneSide)state.getValue(PROPERTY_BY_DIRECTION.get(horizontal));
      switch (connection) {
        case UP:
          spawnParticlesAlongLine(level, random, pos, COLORS[power], horizontal, Direction.UP, -0.5F, 0.5F);
        case SIDE:
          spawnParticlesAlongLine(level, random, pos, COLORS[power], Direction.DOWN, horizontal, 0.0F, 0.5F);
          continue;
      } 
      spawnParticlesAlongLine(level, random, pos, COLORS[power], Direction.DOWN, horizontal, 0.0F, 0.3F);
    } 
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
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(NORTH, EAST, SOUTH, WEST, POWER);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!(player.getAbilities()).mayBuild)
      return InteractionResult.PASS; 
    if (isCross(state) || isDot(state)) {
      BlockState newState = isCross(state) ? defaultBlockState() : this.crossState;
      newState = newState.setValue(POWER, state.getValue(POWER));
      newState = getConnectionState(level, newState, pos);
      if (newState != state) {
        level.setBlock(pos, newState, 3);
        updatesOnShapeChange(level, pos, state, newState);
        return InteractionResult.SUCCESS;
      } 
    } 
    return InteractionResult.PASS;
  }
  
  private void updatesOnShapeChange(Level level, BlockPos pos, BlockState oldState, BlockState newState) {
    Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, null, Direction.UP);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BlockPos relativePos = pos.relative(direction);
      if (((RedstoneSide)oldState.getValue(PROPERTY_BY_DIRECTION.get(direction))).isConnected() != ((RedstoneSide)newState.getValue(PROPERTY_BY_DIRECTION.get(direction))).isConnected() && level.getBlockState(relativePos).isRedstoneConductor(level, relativePos))
        level.updateNeighborsAtExceptFromFacing(relativePos, newState.getBlock(), direction.getOpposite(), ExperimentalRedstoneUtils.withFront(orientation, direction)); 
    } 
  }
}
