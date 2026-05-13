package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CeilingHangingSignBlock extends SignBlock implements HangingSignBlock {
  public static final MapCodec<CeilingHangingSignBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WoodType.CODEC.fieldOf("wood_type").forGetter(SignBlock::type), 
        (App)propertiesCodec())
      .apply((Applicative)i, CeilingHangingSignBlock::new));
  
  public MapCodec<CeilingHangingSignBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
  
  public static final BooleanProperty ATTACHED = BlockStateProperties.ATTACHED;
  
  private static final VoxelShape SHAPE_DEFAULT = Block.column(10.0D, 0.0D, 16.0D);
  
  private static final Map<Integer, VoxelShape> SHAPES = (Map<Integer, VoxelShape>)Shapes.rotateHorizontal(Block.column(14.0D, 2.0D, 0.0D, 10.0D)).entrySet().stream().collect(Collectors.toMap(e -> 
        RotationSegment.convertToSegment((Direction)e.getKey()), Map.Entry::getValue));
  
  public CeilingHangingSignBlock(WoodType type, BlockBehaviour.Properties properties) {
    super(type, properties.sound(type.hangingSignSoundType()));
    registerDefaultState(this.stateDefinition.any().setValue(ROTATION, Integer.valueOf(8)).setValue(ATTACHED, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof SignBlockEntity) {
      SignBlockEntity signEntity = (SignBlockEntity)blockEntity;
      if (shouldTryToChainAnotherHangingSign(player, hitResult, signEntity, itemStack))
        return InteractionResult.PASS; 
    } 
    return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
  }
  
  private boolean shouldTryToChainAnotherHangingSign(Player player, BlockHitResult hitResult, SignBlockEntity signEntity, ItemStack itemStack) {
    return (!signEntity.canExecuteClickCommands(signEntity.isFacingFrontText(player), player) && 
      itemStack.getItem() instanceof net.minecraft.world.item.HangingSignItem && hitResult.getDirection().equals(Direction.DOWN));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN, SupportType.CENTER);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Level level = context.getLevel();
    FluidState replacedFluidState = level.getFluidState(context.getClickedPos());
    BlockPos above = context.getClickedPos().above();
    BlockState stateAbove = level.getBlockState(above);
    boolean isBelowHangingSign = stateAbove.is(BlockTags.ALL_HANGING_SIGNS);
    Direction direction = Direction.fromYRot((double)context.getRotation());
    boolean attachedToMiddle = (!Block.isFaceFull(stateAbove.getCollisionShape(level, above), Direction.DOWN) || context.isSecondaryUseActive());
    if (isBelowHangingSign && !context.isSecondaryUseActive())
      if (stateAbove.hasProperty(WallHangingSignBlock.FACING)) {
        Direction aboveDirection = (Direction)stateAbove.getValue(WallHangingSignBlock.FACING);
        if (aboveDirection.getAxis().test(direction))
          attachedToMiddle = false; 
      } else if (stateAbove.hasProperty(ROTATION)) {
        Optional<Direction> aboveDirection = RotationSegment.convertToDirection(((Integer)stateAbove.getValue(ROTATION)).intValue());
        if (aboveDirection.isPresent() && aboveDirection.get().getAxis().test(direction))
          attachedToMiddle = false; 
      }  
    int rotationSegment = !attachedToMiddle ? RotationSegment.convertToSegment(direction.getOpposite()) : RotationSegment.convertToSegment(context.getRotation() + 180.0F);
    return defaultBlockState().setValue(ATTACHED, Boolean.valueOf(attachedToMiddle)).setValue(ROTATION, Integer.valueOf(rotationSegment)).setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.getOrDefault(state.getValue(ROTATION), SHAPE_DEFAULT);
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    return getShape(state, level, pos, CollisionContext.empty());
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.UP && !canSurvive(state, level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public float getYRotationDegrees(BlockState state) {
    return RotationSegment.convertToDegrees(((Integer)state.getValue(ROTATION)).intValue());
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(ROTATION, Integer.valueOf(rotation.rotate(((Integer)state.getValue(ROTATION)).intValue(), 16)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(ROTATION, Integer.valueOf(mirror.mirror(((Integer)state.getValue(ROTATION)).intValue(), 16)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(ROTATION, ATTACHED, WATERLOGGED);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new HangingSignBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.HANGING_SIGN, SignBlockEntity::tick);
  }
  
  public HangingSignBlock.Attachment attachmentPoint(BlockState state) {
    return getAttachmentPoint(((Boolean)state.getValue(BlockStateProperties.ATTACHED)).booleanValue());
  }
  
  public static HangingSignBlock.Attachment getAttachmentPoint(boolean isAttached) {
    return isAttached ? HangingSignBlock.Attachment.CEILING_MIDDLE : HangingSignBlock.Attachment.CEILING;
  }
}
