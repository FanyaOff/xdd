package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BellBlock extends BaseEntityBlock {
  public static final MapCodec<BellBlock> CODEC = simpleCodec(BellBlock::new);
  
  public MapCodec<BellBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final EnumProperty<BellAttachType> ATTACHMENT = BlockStateProperties.BELL_ATTACHMENT;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  private static final VoxelShape BELL_SHAPE = Shapes.or(
      Block.column(6.0D, 6.0D, 13.0D), 
      Block.column(8.0D, 4.0D, 6.0D));
  
  private static final VoxelShape SHAPE_CEILING = Shapes.or(BELL_SHAPE, Block.column(2.0D, 13.0D, 16.0D));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPE_FLOOR = Shapes.rotateHorizontalAxis(Block.cube(16.0D, 16.0D, 8.0D));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPE_DOUBLE_WALL = Shapes.rotateHorizontalAxis(Shapes.or(BELL_SHAPE, Block.column(2.0D, 16.0D, 13.0D, 15.0D)));
  
  private static final Map<Direction, VoxelShape> SHAPE_SINGLE_WALL = Shapes.rotateHorizontal(Shapes.or(BELL_SHAPE, Block.boxZ(2.0D, 13.0D, 15.0D, 0.0D, 13.0D)));
  
  public static final int EVENT_BELL_RING = 1;
  
  public BellBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ATTACHMENT, BellAttachType.FLOOR).setValue(POWERED, Boolean.valueOf(false)));
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    boolean signal = level.hasNeighborSignal(pos);
    if (signal != (Boolean)state.getValue(POWERED)) {
      if (signal)
        attemptToRing(level, pos, null); 
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(signal)), 3);
    } 
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult hitResult, Projectile projectile) {
    Entity owner = projectile.getOwner();
    Player player = (Player)owner, playerOwner = (owner instanceof Player) ? player : null;
    onHit(level, state, hitResult, playerOwner, true);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    return onHit(level, state, hitResult, player, true) ? InteractionResult.SUCCESS : InteractionResult.PASS;
  }
  
  public boolean onHit(Level level, BlockState state, BlockHitResult hitResult, Player player, boolean requireHitFromCorrectSide) {
    Direction direction = hitResult.getDirection();
    BlockPos blockPos = hitResult.getBlockPos();
    boolean properHit = (!requireHitFromCorrectSide || isProperHit(state, direction, (hitResult.getLocation()).y - (double)blockPos.getY()));
    if (properHit) {
      boolean didRing = attemptToRing(player, level, blockPos, direction);
      if (didRing && player != null)
        player.awardStat(Stats.BELL_RING); 
      return true;
    } 
    return false;
  }
  
  private boolean isProperHit(BlockState state, Direction clickedDirection, double clickY) {
    if (clickedDirection.getAxis() == Direction.Axis.Y || clickY > 0.8123999834060669D)
      return false; 
    Direction facing = (Direction)state.getValue(FACING);
    BellAttachType attachType = (BellAttachType)state.getValue(ATTACHMENT);
    switch (attachType) {
      case FLOOR:
        return (facing.getAxis() == clickedDirection.getAxis());
      case SINGLE_WALL:
      case DOUBLE_WALL:
        return (facing.getAxis() != clickedDirection.getAxis());
      case CEILING:
      
      default:
        break;
    } 
    return false;
  }
  
  public boolean attemptToRing(Level level, BlockPos pos, Direction direction) {
    return attemptToRing(null, level, pos, direction);
  }
  
  public boolean attemptToRing(Entity ringingEntity, Level level, BlockPos pos, Direction direction) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (!level.isClientSide() && blockEntity instanceof BellBlockEntity) {
      BellBlockEntity bellBlockEntity = (BellBlockEntity)blockEntity;
      if (direction == null)
        direction = (Direction)level.getBlockState(pos).getValue(FACING); 
      bellBlockEntity.onHit(direction);
      level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 1.0F);
      level.gameEvent(ringingEntity, GameEvent.BLOCK_CHANGE, pos);
      return true;
    } 
    return false;
  }
  
  private VoxelShape getVoxelShape(BlockState state) {
    Direction facing = (Direction)state.getValue(FACING);
    switch ((BellAttachType)state.getValue(ATTACHMENT)) {
      default:
        throw new MatchException(null, null);
      case FLOOR:
      
      case CEILING:
      
      case SINGLE_WALL:
      
      case DOUBLE_WALL:
        break;
    } 
    return 


      
      SHAPE_DOUBLE_WALL.get(facing.getAxis());
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return getVoxelShape(state);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return getVoxelShape(state);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction clickedFace = context.getClickedFace();
    BlockPos pos = context.getClickedPos();
    Level level = context.getLevel();
    Direction.Axis axis = clickedFace.getAxis();
    if (axis == Direction.Axis.Y) {
      BlockState state = defaultBlockState().setValue(ATTACHMENT, (clickedFace == Direction.DOWN) ? BellAttachType.CEILING : BellAttachType.FLOOR).setValue(FACING, context.getHorizontalDirection());
      if (state.canSurvive(context.getLevel(), pos))
        return state; 
    } else {
      boolean doubleAttached = ((axis == Direction.Axis.X && level.getBlockState(pos.west()).isFaceSturdy(level, pos.west(), Direction.EAST) && level.getBlockState(pos.east()).isFaceSturdy(level, pos.east(), Direction.WEST)) || (axis == Direction.Axis.Z && 
        level.getBlockState(pos.north()).isFaceSturdy(level, pos.north(), Direction.SOUTH) && level.getBlockState(pos.south()).isFaceSturdy(level, pos.south(), Direction.NORTH)));
      BlockState state = defaultBlockState().setValue(FACING, clickedFace.getOpposite()).setValue(ATTACHMENT, doubleAttached ? BellAttachType.DOUBLE_WALL : BellAttachType.SINGLE_WALL);
      if (state.canSurvive(context.getLevel(), context.getClickedPos()))
        return state; 
      boolean canAttachBelow = level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
      state = state.setValue(ATTACHMENT, canAttachBelow ? BellAttachType.FLOOR : BellAttachType.CEILING);
      if (state.canSurvive(context.getLevel(), context.getClickedPos()))
        return state; 
    } 
    return null;
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks())
      attemptToRing(level, pos, null); 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    BellAttachType attachment = (BellAttachType)state.getValue(ATTACHMENT);
    Direction connectedDirection = getConnectedDirection(state).getOpposite();
    if (connectedDirection == directionToNeighbour && !state.canSurvive(level, pos) && attachment != BellAttachType.DOUBLE_WALL)
      return Blocks.AIR.defaultBlockState(); 
    if (directionToNeighbour.getAxis() == ((Direction)state.getValue(FACING)).getAxis()) {
      if (attachment == BellAttachType.DOUBLE_WALL && !neighbourState.isFaceSturdy(level, neighbourPos, directionToNeighbour))
        return state.setValue(ATTACHMENT, BellAttachType.SINGLE_WALL).setValue(FACING, directionToNeighbour.getOpposite()); 
      if (attachment == BellAttachType.SINGLE_WALL && connectedDirection.getOpposite() == directionToNeighbour && neighbourState.isFaceSturdy(level, neighbourPos, (Direction)state.getValue(FACING)))
        return state.setValue(ATTACHMENT, BellAttachType.DOUBLE_WALL); 
    } 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    Direction connectionDir = getConnectedDirection(state).getOpposite();
    if (connectionDir == Direction.UP)
      return Block.canSupportCenter(level, pos.above(), Direction.DOWN); 
    return FaceAttachedHorizontalDirectionalBlock.canAttach(level, pos, connectionDir);
  }
  
  private static Direction getConnectedDirection(BlockState state) {
    switch ((BellAttachType)state.getValue(ATTACHMENT)) {
      case CEILING:
      
      case FLOOR:
      
      default:
        break;
    } 
    return (

      
      (Direction)state.getValue(FACING)).getOpposite();
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, ATTACHMENT, POWERED);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new BellBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.BELL, level.isClientSide() ? BellBlockEntity::clientTick : BellBlockEntity::serverTick);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
}
