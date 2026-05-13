package net.minecraft.world.level.block;

import com.google.common.base.MoreObjects;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TripWireHookBlock extends Block {
  public static final MapCodec<TripWireHookBlock> CODEC = simpleCodec(TripWireHookBlock::new);
  
  public MapCodec<TripWireHookBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final BooleanProperty ATTACHED = BlockStateProperties.ATTACHED;
  
  protected static final int WIRE_DIST_MIN = 1;
  
  protected static final int WIRE_DIST_MAX = 42;
  
  private static final int RECHECK_PERIOD = 10;
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.boxZ(6.0D, 0.0D, 10.0D, 10.0D, 16.0D));
  
  public TripWireHookBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, Boolean.valueOf(false)).setValue(ATTACHED, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get(state.getValue(FACING));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    Direction direction = (Direction)state.getValue(FACING);
    BlockPos relative = pos.relative(direction.getOpposite());
    BlockState blockState = level.getBlockState(relative);
    return (direction.getAxis().isHorizontal() && blockState.isFaceSturdy(level, relative, direction));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = defaultBlockState().setValue(POWERED, Boolean.valueOf(false)).setValue(ATTACHED, Boolean.valueOf(false));
    LevelReader level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Direction[] directions = context.getNearestLookingDirections();
    for (Direction direction : directions) {
      if (direction.getAxis().isHorizontal()) {
        Direction facing = direction.getOpposite();
        state = state.setValue(FACING, facing);
        if (state.canSurvive(level, pos))
          return state; 
      } 
    } 
    return null;
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    calculateState(level, pos, state, false, false, -1, null);
  }
  
  public static void calculateState(Level level, BlockPos pos, BlockState state, boolean isBeingDestroyed, boolean canUpdate, int wireSource, BlockState wireSourceState) {
    Optional<Direction> facingOptional = state.getOptionalValue(FACING);
    if (!facingOptional.isPresent())
      return; 
    Direction direction = facingOptional.get();
    boolean wasAttached = state.getOptionalValue(ATTACHED).orElse(Boolean.valueOf(false));
    boolean wasPowered = state.getOptionalValue(POWERED).orElse(Boolean.valueOf(false));
    Block block = state.getBlock();
    boolean attached = !isBeingDestroyed;
    boolean powered = false;
    int receiverPos = 0;
    BlockState[] wireStates = new BlockState[42];
    for (int i = 1; i < 42; i++) {
      BlockPos testPos = pos.relative(direction, i);
      BlockState wireState = level.getBlockState(testPos);
      if (wireState.is(Blocks.TRIPWIRE_HOOK)) {
        if (wireState.getValue(FACING) == direction.getOpposite()) {
          receiverPos = i;
          break;
        } 
        break;
      } 
      if (wireState.is(Blocks.TRIPWIRE) || i == wireSource) {
        if (i == wireSource)
          wireState = (BlockState)MoreObjects.firstNonNull(wireSourceState, wireState); 
        boolean wireArmed = !((Boolean)wireState.getValue(TripWireBlock.DISARMED));
        boolean wirePowered = (Boolean)wireState.getValue(TripWireBlock.POWERED);
        powered |= (wireArmed && wirePowered) ? true : false;
        wireStates[i] = wireState;
        if (i == wireSource) {
          level.scheduleTick(pos, block, 10);
          attached &= wireArmed;
        } 
      } else {
        wireStates[i] = null;
        attached = false;
      } 
    } 
    attached &= (receiverPos > 1) ? true : false;
    powered &= attached;
    BlockState newState = block.defaultBlockState().trySetValue(ATTACHED, Boolean.valueOf(attached)).trySetValue(POWERED, Boolean.valueOf(powered));
    if (receiverPos > 0) {
      BlockPos testPos = pos.relative(direction, receiverPos);
      Direction opposite = direction.getOpposite();
      level.setBlock(testPos, newState.setValue(FACING, opposite), 3);
      notifyNeighbors(block, level, testPos, opposite);
      if (!level.getBlockState(pos).is(Blocks.TRIPWIRE_HOOK)) {
        onRemoved(newState, level, pos);
        return;
      } 
      emitState(level, testPos, attached, powered, wasAttached, wasPowered);
    } 
    emitState(level, pos, attached, powered, wasAttached, wasPowered);
    if (!isBeingDestroyed) {
      level.setBlock(pos, newState.setValue(FACING, direction), 3);
      if (canUpdate)
        notifyNeighbors(block, level, pos, direction); 
    } 
    if (wasAttached != attached)
      for (int j = 1; j < receiverPos; j++) {
        BlockPos testPos = pos.relative(direction, j);
        BlockState wireData = wireStates[j];
        if (wireData != null) {
          BlockState testPosState = level.getBlockState(testPos);
          if (testPosState.is(Blocks.TRIPWIRE) || testPosState.is(Blocks.TRIPWIRE_HOOK))
            level.setBlock(testPos, wireData.trySetValue(ATTACHED, Boolean.valueOf(attached)), 3); 
        } 
      }  
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    calculateState(level, pos, state, false, true, -1, null);
  }
  
  private static void emitState(Level level, BlockPos pos, boolean attached, boolean powered, boolean wasAttached, boolean wasPowered) {
    if (powered && !wasPowered) {
      level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.BLOCKS, 0.4F, 0.6F);
      level.gameEvent(null, GameEvent.BLOCK_ACTIVATE, pos);
    } else if (!powered && wasPowered) {
      level.playSound(null, pos, SoundEvents.TRIPWIRE_CLICK_OFF, SoundSource.BLOCKS, 0.4F, 0.5F);
      level.gameEvent(null, GameEvent.BLOCK_DEACTIVATE, pos);
    } else if (attached && !wasAttached) {
      level.playSound(null, pos, SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 0.4F, 0.7F);
      level.gameEvent(null, GameEvent.BLOCK_ATTACH, pos);
    } else if (!attached && wasAttached) {
      level.playSound(null, pos, SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 0.4F, 1.2F / (level.getRandom().nextFloat() * 0.2F + 0.9F));
      level.gameEvent(null, GameEvent.BLOCK_DETACH, pos);
    } 
  }
  
  private static void notifyNeighbors(Block block, Level level, BlockPos pos, Direction direction) {
    Direction front = direction.getOpposite();
    Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, front, Direction.UP);
    level.updateNeighborsAt(pos, block, orientation);
    level.updateNeighborsAt(pos.relative(front), block, orientation);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (movedByPiston)
      return; 
    onRemoved(state, level, pos);
  }
  
  private static void onRemoved(BlockState state, Level level, BlockPos pos) {
    boolean attached = (Boolean)state.getValue(ATTACHED);
    boolean powered = (Boolean)state.getValue(POWERED);
    if (attached || powered)
      calculateState(level, pos, state, true, false, -1, null); 
    if (powered)
      notifyNeighbors(state.getBlock(), level, pos, (Direction)state.getValue(FACING)); 
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Boolean)state.getValue(POWERED) ? 15 : 0;
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if (!((Boolean)state.getValue(POWERED)))
      return 0; 
    if (state.getValue(FACING) == direction)
      return 15; 
    return 0;
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, POWERED, ATTACHED);
  }
}
