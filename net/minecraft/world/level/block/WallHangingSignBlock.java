package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WallHangingSignBlock extends SignBlock implements HangingSignBlock {
  public static final MapCodec<WallHangingSignBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WoodType.CODEC.fieldOf("wood_type").forGetter(SignBlock::type), 
        (App)propertiesCodec())
      .apply((Applicative)i, WallHangingSignBlock::new));
  
  public MapCodec<WallHangingSignBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  private static final Map<Direction.Axis, VoxelShape> SHAPES_PLANK = Shapes.rotateHorizontalAxis(Block.column(16.0D, 4.0D, 14.0D, 16.0D));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateHorizontalAxis(Shapes.or(
        SHAPES_PLANK.get(Direction.Axis.Z), 
        Block.column(14.0D, 2.0D, 0.0D, 10.0D)));
  
  public WallHangingSignBlock(WoodType type, BlockBehaviour.Properties properties) {
    super(type, properties.sound(type.hangingSignSoundType()));
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof SignBlockEntity) {
      SignBlockEntity signEntity = (SignBlockEntity)blockEntity;
      if (shouldTryToChainAnotherHangingSign(state, player, hitResult, signEntity, itemStack))
        return InteractionResult.PASS; 
    } 
    return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
  }
  
  private boolean shouldTryToChainAnotherHangingSign(BlockState state, Player player, BlockHitResult hitResult, SignBlockEntity signEntity, ItemStack itemStack) {
    return (!signEntity.canExecuteClickCommands(signEntity.isFacingFrontText(player), player) && 
      itemStack.getItem() instanceof net.minecraft.world.item.HangingSignItem && !isHittingEditableSide(hitResult, state));
  }
  
  private boolean isHittingEditableSide(BlockHitResult hitResult, BlockState state) {
    return (hitResult.getDirection().getAxis() == ((Direction)state.getValue(FACING)).getAxis());
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get(((Direction)state.getValue(FACING)).getAxis());
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    return getShape(state, level, pos, CollisionContext.empty());
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES_PLANK.get(((Direction)state.getValue(FACING)).getAxis());
  }
  
  public boolean canPlace(BlockState state, LevelReader level, BlockPos pos) {
    Direction clockwise = ((Direction)state.getValue(FACING)).getClockWise();
    Direction counterClockwise = ((Direction)state.getValue(FACING)).getCounterClockWise();
    return (canAttachTo(level, state, pos.relative(clockwise), counterClockwise) || canAttachTo(level, state, pos.relative(counterClockwise), clockwise));
  }
  
  public boolean canAttachTo(LevelReader level, BlockState state, BlockPos attachPos, Direction attachFace) {
    BlockState attachState = level.getBlockState(attachPos);
    if (attachState.is(BlockTags.WALL_HANGING_SIGNS))
      return ((Direction)attachState.getValue(FACING)).getAxis().test((Direction)state.getValue(FACING)); 
    return attachState.isFaceSturdy(level, attachPos, attachFace, SupportType.FULL);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = defaultBlockState();
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    LevelReader level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    for (Direction direction : context.getNearestLookingDirections()) {
      if (direction.getAxis().isHorizontal() && !direction.getAxis().test(context.getClickedFace())) {
        Direction facing = direction.getOpposite();
        state = state.setValue(FACING, facing);
        if (state.canSurvive(level, pos) && canPlace(state, level, pos))
          return state.setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER))); 
      } 
    } 
    return null;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour.getAxis() == ((Direction)state.getValue(FACING)).getClockWise().getAxis() && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public float getYRotationDegrees(BlockState state) {
    return ((Direction)state.getValue(FACING)).toYRot();
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, WATERLOGGED);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new HangingSignBlockEntity(worldPosition, blockState);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.HANGING_SIGN, SignBlockEntity::tick);
  }
  
  public HangingSignBlock.Attachment attachmentPoint(BlockState state) {
    return HangingSignBlock.Attachment.WALL;
  }
}
