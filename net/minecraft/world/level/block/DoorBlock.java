package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DoorBlock extends Block {
  public static final MapCodec<DoorBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockSetType.CODEC.fieldOf("block_set_type").forGetter(DoorBlock::type), 
        (App)propertiesCodec())
      .apply((Applicative)i, DoorBlock::new));
  
  public MapCodec<? extends DoorBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
  
  public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
  
  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.boxZ(16.0D, 13.0D, 16.0D));
  
  private final BlockSetType type;
  
  protected DoorBlock(BlockSetType type, BlockBehaviour.Properties properties) {
    super(properties.sound(type.soundType()));
    this.type = type;
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, Boolean.valueOf(false)).setValue(HINGE, DoorHingeSide.LEFT).setValue(POWERED, Boolean.valueOf(false)).setValue(HALF, DoubleBlockHalf.LOWER));
  }
  
  public BlockSetType type() {
    return this.type;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    Direction direction = (Direction)state.getValue(FACING);
    Direction doorDirection = (Boolean)state.getValue(OPEN) ? ((state.getValue(HINGE) == DoorHingeSide.RIGHT) ? direction.getCounterClockWise() : direction.getClockWise()) : direction;
    return SHAPES.get(doorDirection);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    DoubleBlockHalf half = (DoubleBlockHalf)state.getValue(HALF);
    if (directionToNeighbour.getAxis() == Direction.Axis.Y && ((half == DoubleBlockHalf.LOWER) ? true : false) == ((directionToNeighbour == Direction.UP) ? true : false)) {
      if (neighbourState.getBlock() instanceof DoorBlock && neighbourState.getValue(HALF) != half)
        return neighbourState.setValue(HALF, half); 
      return Blocks.AIR.defaultBlockState();
    } 
    if (half == DoubleBlockHalf.LOWER && directionToNeighbour == Direction.DOWN && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks() && state.getValue(HALF) == DoubleBlockHalf.LOWER && this.type.canOpenByWindCharge() && !((Boolean)state.getValue(POWERED)))
      setOpen(null, level, state, pos, !isOpen(state)); 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (!level.isClientSide() && (player.preventsBlockDrops() || !player.hasCorrectToolForDrops(state)))
      DoublePlantBlock.preventDropFromBottomPart(level, pos, state, player); 
    return super.playerWillDestroy(level, pos, state, player);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    switch (type) {
      default:
        throw new MatchException(null, null);
      case LAND:
      case AIR:
      
      case WATER:
        break;
    } 
    return 
      
      false;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    Level level = context.getLevel();
    if (pos.getY() < level.getMaxY() && level.getBlockState(pos.above()).canBeReplaced(context)) {
      boolean powered = (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above()));
      return defaultBlockState().setValue(FACING, context.getHorizontalDirection()).setValue(HINGE, getHinge(context)).setValue(POWERED, Boolean.valueOf(powered)).setValue(OPEN, Boolean.valueOf(powered)).setValue(HALF, DoubleBlockHalf.LOWER);
    } 
    return null;
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
  }
  
  private DoorHingeSide getHinge(BlockPlaceContext context) {
    BlockGetter level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Direction placeDirection = context.getHorizontalDirection();
    BlockPos abovePos = pos.above();
    Direction leftDirection = placeDirection.getCounterClockWise();
    BlockPos leftPos = pos.relative(leftDirection);
    BlockState leftState = level.getBlockState(leftPos);
    BlockPos leftAbovePos = abovePos.relative(leftDirection);
    BlockState leftAboveState = level.getBlockState(leftAbovePos);
    Direction rightDirection = placeDirection.getClockWise();
    BlockPos rightPos = pos.relative(rightDirection);
    BlockState rightState = level.getBlockState(rightPos);
    BlockPos rightAbovePos = abovePos.relative(rightDirection);
    BlockState rightAboveState = level.getBlockState(rightAbovePos);
    int solidBlockBalance = (leftState.isCollisionShapeFullBlock(level, leftPos) ? -1 : 0) + (
      leftAboveState.isCollisionShapeFullBlock(level, leftAbovePos) ? -1 : 0) + (
      rightState.isCollisionShapeFullBlock(level, rightPos) ? 1 : 0) + (
      rightAboveState.isCollisionShapeFullBlock(level, rightAbovePos) ? 1 : 0);
    boolean doorLeft = (leftState.getBlock() instanceof DoorBlock && leftState.getValue(HALF) == DoubleBlockHalf.LOWER);
    boolean doorRight = (rightState.getBlock() instanceof DoorBlock && rightState.getValue(HALF) == DoubleBlockHalf.LOWER);
    if ((doorLeft && !doorRight) || solidBlockBalance > 0)
      return DoorHingeSide.RIGHT; 
    if ((doorRight && !doorLeft) || solidBlockBalance < 0)
      return DoorHingeSide.LEFT; 
    int stepX = placeDirection.getStepX();
    int stepZ = placeDirection.getStepZ();
    Vec3 clickLocation = context.getClickLocation();
    double clickX = clickLocation.x - (double)pos.getX();
    double clickZ = clickLocation.z - (double)pos.getZ();
    return ((stepX < 0 && clickZ < 0.5D) || (stepX > 0 && clickZ > 0.5D) || (stepZ < 0 && clickX > 0.5D) || (stepZ > 0 && clickX < 0.5D)) ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!this.type.canOpenByHand())
      return InteractionResult.PASS; 
    state = state.cycle(OPEN);
    level.setBlock(pos, state, 10);
    playSound(player, level, pos, ((Boolean)state.getValue(OPEN)).booleanValue());
    level.gameEvent(player, isOpen(state) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    return InteractionResult.SUCCESS;
  }
  
  public boolean isOpen(BlockState state) {
    return (Boolean)state.getValue(OPEN);
  }
  
  public void setOpen(Entity sourceEntity, Level level, BlockState state, BlockPos pos, boolean shouldOpen) {
    if (!state.is(this) || (Boolean)state.getValue(OPEN) == shouldOpen)
      return; 
    level.setBlock(pos, state.setValue(OPEN, Boolean.valueOf(shouldOpen)), 10);
    playSound(sourceEntity, level, pos, shouldOpen);
    level.gameEvent(sourceEntity, shouldOpen ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    boolean signal = (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.relative((state.getValue(HALF) == DoubleBlockHalf.LOWER) ? Direction.UP : Direction.DOWN)));
    if (!defaultBlockState().is(block) && signal != (Boolean)state.getValue(POWERED)) {
      if (signal != (Boolean)state.getValue(OPEN)) {
        playSound(null, level, pos, signal);
        level.gameEvent(null, signal ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
      } 
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(signal)).setValue(OPEN, Boolean.valueOf(signal)), 2);
    } 
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos below = pos.below();
    BlockState belowState = level.getBlockState(below);
    if (state.getValue(HALF) == DoubleBlockHalf.LOWER)
      return belowState.isFaceSturdy(level, below, Direction.UP); 
    return belowState.is(this);
  }
  
  private void playSound(Entity entity, Level level, BlockPos pos, boolean open) {
    level.playSound(entity, pos, open ? this.type.doorOpen() : this.type.doorClose(), SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    if (mirror == Mirror.NONE)
      return state; 
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING))).cycle(HINGE);
  }
  
  protected long getSeed(BlockState state, BlockPos pos) {
    return Mth.getSeed(pos.getX(), pos.below((state.getValue(HALF) == DoubleBlockHalf.LOWER) ? 0 : 1).getY(), pos.getZ());
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HALF, FACING, OPEN, HINGE, POWERED);
  }
  
  public static boolean isWoodenDoor(Level level, BlockPos pos) {
    return isWoodenDoor(level.getBlockState(pos));
  }
  
  public static boolean isWoodenDoor(BlockState state) {
    Block block = state.getBlock();
    if (block instanceof DoorBlock) {
      DoorBlock door = (DoorBlock)block;
      if (door.type().canOpenByHand())
        return true; 
    } 
    return false;
  }
}
