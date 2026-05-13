package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

public class ChiseledBookShelfBlock extends BaseEntityBlock implements SelectableSlotContainer {
  public static final MapCodec<ChiseledBookShelfBlock> CODEC = simpleCodec(ChiseledBookShelfBlock::new);
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty SLOT_0_OCCUPIED = BlockStateProperties.SLOT_0_OCCUPIED;
  
  public static final BooleanProperty SLOT_1_OCCUPIED = BlockStateProperties.SLOT_1_OCCUPIED;
  
  public static final BooleanProperty SLOT_2_OCCUPIED = BlockStateProperties.SLOT_2_OCCUPIED;
  
  public static final BooleanProperty SLOT_3_OCCUPIED = BlockStateProperties.SLOT_3_OCCUPIED;
  
  public static final BooleanProperty SLOT_4_OCCUPIED = BlockStateProperties.SLOT_4_OCCUPIED;
  
  public static final BooleanProperty SLOT_5_OCCUPIED = BlockStateProperties.SLOT_5_OCCUPIED;
  
  private static final int MAX_BOOKS_IN_STORAGE = 6;
  
  private static final int BOOKS_PER_ROW = 3;
  
  public MapCodec<ChiseledBookShelfBlock> codec() {
    return CODEC;
  }
  
  public static final List<BooleanProperty> SLOT_OCCUPIED_PROPERTIES = List.of(SLOT_0_OCCUPIED, SLOT_1_OCCUPIED, SLOT_2_OCCUPIED, SLOT_3_OCCUPIED, SLOT_4_OCCUPIED, SLOT_5_OCCUPIED);
  
  public int getRows() {
    return 2;
  }
  
  public int getColumns() {
    return 3;
  }
  
  public ChiseledBookShelfBlock(BlockBehaviour.Properties properties) {
    super(properties);
    BlockState defaultState = this.stateDefinition.any()
      .setValue(FACING, Direction.NORTH);
    for (BooleanProperty property : SLOT_OCCUPIED_PROPERTIES)
      defaultState = defaultState.setValue(property, Boolean.valueOf(false)); 
    registerDefaultState(defaultState);
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    ChiseledBookShelfBlockEntity bookshelfBlock;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ChiseledBookShelfBlockEntity) {
      bookshelfBlock = (ChiseledBookShelfBlockEntity)blockEntity;
    } else {
      return InteractionResult.PASS;
    } 
    if (!itemStack.is(ItemTags.BOOKSHELF_BOOKS))
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    OptionalInt hitSlot = getHitSlot(hitResult, (Direction)state.getValue(FACING));
    if (hitSlot.isEmpty())
      return InteractionResult.PASS; 
    if ((Boolean)state.getValue(SLOT_OCCUPIED_PROPERTIES.get(hitSlot.getAsInt())))
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    addBook(level, pos, player, bookshelfBlock, itemStack, hitSlot.getAsInt());
    return InteractionResult.SUCCESS;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    ChiseledBookShelfBlockEntity bookshelfBlock;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ChiseledBookShelfBlockEntity) {
      bookshelfBlock = (ChiseledBookShelfBlockEntity)blockEntity;
    } else {
      return InteractionResult.PASS;
    } 
    OptionalInt hitSlot = getHitSlot(hitResult, (Direction)state.getValue(FACING));
    if (hitSlot.isEmpty())
      return InteractionResult.PASS; 
    if (!((Boolean)state.getValue(SLOT_OCCUPIED_PROPERTIES.get(hitSlot.getAsInt()))))
      return InteractionResult.CONSUME; 
    removeBook(level, pos, player, bookshelfBlock, hitSlot.getAsInt());
    return InteractionResult.SUCCESS;
  }
  
  private static void addBook(Level level, BlockPos pos, Player player, ChiseledBookShelfBlockEntity bookshelfBlock, ItemStack itemStack, int slot) {
    if (level.isClientSide())
      return; 
    player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
    SoundEvent soundEvent = itemStack.is(Items.ENCHANTED_BOOK) ? 
      SoundEvents.CHISELED_BOOKSHELF_INSERT_ENCHANTED : 
      SoundEvents.CHISELED_BOOKSHELF_INSERT;
    bookshelfBlock.setItem(slot, itemStack.consumeAndReturn(1, player));
    level.playSound(null, pos, soundEvent, SoundSource.BLOCKS, 1.0F, 1.0F);
  }
  
  private static void removeBook(Level level, BlockPos pos, Player player, ChiseledBookShelfBlockEntity bookshelfBlock, int slot) {
    if (level.isClientSide())
      return; 
    ItemStack retrievedBook = bookshelfBlock.removeItem(slot, 1);
    SoundEvent soundEvent = retrievedBook.is(Items.ENCHANTED_BOOK) ? 
      SoundEvents.CHISELED_BOOKSHELF_PICKUP_ENCHANTED : 
      SoundEvents.CHISELED_BOOKSHELF_PICKUP;
    level.playSound(null, pos, soundEvent, SoundSource.BLOCKS, 1.0F, 1.0F);
    if (!player.getInventory().add(retrievedBook))
      player.drop(retrievedBook, false); 
    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new ChiseledBookShelfBlockEntity(worldPosition, blockState);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING);
    Objects.requireNonNull(builder);
    StateDefinition.Builder<Block, BlockState> builder1 = builder;
    SLOT_OCCUPIED_PROPERTIES.forEach(xva$0 -> rec$.add(xva$0));
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }
  
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    if (level.isClientSide())
      return 0; 
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ChiseledBookShelfBlockEntity) {
      ChiseledBookShelfBlockEntity chiseledBookShelfBlockEntity = (ChiseledBookShelfBlockEntity)blockEntity;
      return chiseledBookShelfBlockEntity.getLastInteractedSlot() + 1;
    } 
    return 0;
  }
}
