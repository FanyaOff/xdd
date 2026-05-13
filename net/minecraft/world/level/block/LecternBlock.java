package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LecternBlock extends BaseEntityBlock {
  public static final MapCodec<LecternBlock> CODEC = simpleCodec(LecternBlock::new);
  
  public MapCodec<LecternBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final BooleanProperty HAS_BOOK = BlockStateProperties.HAS_BOOK;
  
  private static final VoxelShape SHAPE_COLLISION = Shapes.or(
      Block.column(16.0D, 0.0D, 2.0D), 
      Block.column(8.0D, 2.0D, 14.0D));
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
        Block.boxZ(16.0D, 10.0D, 14.0D, 1.0D, 5.333333D), new VoxelShape[] { Block.boxZ(16.0D, 12.0D, 16.0D, 5.333333D, 9.666667D), 
          Block.boxZ(16.0D, 14.0D, 18.0D, 9.666667D, 14.0D), SHAPE_COLLISION }));
  
  private static final int PAGE_CHANGE_IMPULSE_TICKS = 2;
  
  protected LecternBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, Boolean.valueOf(false)).setValue(HAS_BOOK, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getOcclusionShape(BlockState state) {
    return SHAPE_COLLISION;
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Level level = context.getLevel();
    ItemStack itemStack = context.getItemInHand();
    Player player = context.getPlayer();
    boolean hasBook = false;
    if (!level.isClientSide() && player != null && player.canUseGameMasterBlocks()) {
      TypedEntityData<BlockEntityType<?>> blockEntityData = itemStack.<TypedEntityData<BlockEntityType<?>>>get(DataComponents.BLOCK_ENTITY_DATA);
      if (blockEntityData != null && blockEntityData.contains("Book"))
        hasBook = true; 
    } 
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(HAS_BOOK, Boolean.valueOf(hasBook));
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE_COLLISION;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get(state.getValue(FACING));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, POWERED, HAS_BOOK);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new LecternBlockEntity(worldPosition, blockState);
  }
  
  public static boolean tryPlaceBook(LivingEntity sourceEntity, Level level, BlockPos pos, BlockState state, ItemStack item) {
    if (!((Boolean)state.getValue(HAS_BOOK))) {
      if (!level.isClientSide())
        placeBook(sourceEntity, level, pos, state, item); 
      return true;
    } 
    return false;
  }
  
  private static void placeBook(LivingEntity sourceEntity, Level level, BlockPos pos, BlockState state, ItemStack book) {
    BlockEntity entity = level.getBlockEntity(pos);
    if (entity instanceof LecternBlockEntity) {
      LecternBlockEntity lectern = (LecternBlockEntity)entity;
      lectern.setBook(book.consumeAndReturn(1, sourceEntity));
      resetBookState(sourceEntity, level, pos, state, true);
      level.playSound(null, pos, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.0F, 1.0F);
    } 
  }
  
  public static void resetBookState(Entity sourceEntity, Level level, BlockPos pos, BlockState state, boolean hasBook) {
    BlockState newState = state.setValue(POWERED, Boolean.valueOf(false)).setValue(HAS_BOOK, Boolean.valueOf(hasBook));
    level.setBlock(pos, newState, 3);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(sourceEntity, newState));
    updateBelow(level, pos, state);
  }
  
  public static void signalPageChange(Level level, BlockPos pos, BlockState state) {
    changePowered(level, pos, state, true);
    level.scheduleTick(pos, state.getBlock(), 2);
    level.levelEvent(1043, pos, 0);
  }
  
  private static void changePowered(Level level, BlockPos pos, BlockState state, boolean isPowered) {
    level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(isPowered)), 3);
    updateBelow(level, pos, state);
  }
  
  private static void updateBelow(Level level, BlockPos pos, BlockState state) {
    Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, ((Direction)state.getValue(FACING)).getOpposite(), Direction.UP);
    level.updateNeighborsAt(pos.below(), state.getBlock(), orientation);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    changePowered(level, pos, state, false);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if ((Boolean)state.getValue(POWERED))
      updateBelow(level, pos, state); 
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Boolean)state.getValue(POWERED) ? 15 : 0;
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return (direction == Direction.UP && (Boolean)state.getValue(POWERED)) ? 15 : 0;
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    if ((Boolean)state.getValue(HAS_BOOK)) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof LecternBlockEntity) {
        LecternBlockEntity lecternBlockEntity = (LecternBlockEntity)blockEntity;
        return lecternBlockEntity.getRedstoneSignal();
      } 
    } 
    return 0;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if ((Boolean)state.getValue(HAS_BOOK))
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    if (itemStack.is(ItemTags.LECTERN_BOOKS))
      return tryPlaceBook(player, level, pos, state, itemStack) ? InteractionResult.SUCCESS : InteractionResult.PASS; 
    if (itemStack.isEmpty() && hand == InteractionHand.MAIN_HAND)
      return InteractionResult.PASS; 
    return InteractionResult.TRY_WITH_EMPTY_HAND;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if ((Boolean)state.getValue(HAS_BOOK)) {
      if (!level.isClientSide())
        openScreen(level, pos, player); 
      return InteractionResult.SUCCESS;
    } 
    return InteractionResult.CONSUME;
  }
  
  protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
    if (!((Boolean)state.getValue(HAS_BOOK)))
      return null; 
    return super.getMenuProvider(state, level, pos);
  }
  
  private void openScreen(Level level, BlockPos pos, Player player) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof LecternBlockEntity) {
      LecternBlockEntity lecternBlockEntity = (LecternBlockEntity)blockEntity;
      player.openMenu(lecternBlockEntity);
      player.awardStat(Stats.INTERACT_WITH_LECTERN);
    } 
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
