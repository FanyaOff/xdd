package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SideChainPart;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ShelfBlock extends BaseEntityBlock implements SelectableSlotContainer, SideChainPartBlock, SimpleWaterloggedBlock {
  public static final MapCodec<ShelfBlock> CODEC = simpleCodec(ShelfBlock::new);
  
  public MapCodec<ShelfBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  
  public static final EnumProperty<SideChainPart> SIDE_CHAIN_PART = BlockStateProperties.SIDE_CHAIN_PART;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
        Block.box(0.0D, 12.0D, 11.0D, 16.0D, 16.0D, 13.0D), new VoxelShape[] { Block.box(0.0D, 0.0D, 13.0D, 16.0D, 16.0D, 16.0D), 
          Block.box(0.0D, 0.0D, 11.0D, 16.0D, 4.0D, 13.0D) }));
  
  public ShelfBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any()
        .setValue(FACING, Direction.NORTH)
        .setValue(POWERED, Boolean.valueOf(false))
        .setValue(SIDE_CHAIN_PART, SideChainPart.UNCONNECTED)
        .setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get(state.getValue(FACING));
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return (type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new ShelfBlockEntity(worldPosition, blockState);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, POWERED, SIDE_CHAIN_PART, WATERLOGGED);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
    updateNeighborsAfterPoweringDown(level, pos, state);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide())
      return; 
    boolean signal = level.hasNeighborSignal(pos);
    if ((Boolean)state.getValue(POWERED) != signal) {
      BlockState newState = state.setValue(POWERED, Boolean.valueOf(signal));
      if (!signal)
        newState = newState.setValue(SIDE_CHAIN_PART, SideChainPart.UNCONNECTED); 
      level.setBlock(pos, newState, 3);
      playSound(level, pos, signal ? SoundEvents.SHELF_ACTIVATE : SoundEvents.SHELF_DEACTIVATE);
      level.gameEvent(signal ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, pos, GameEvent.Context.of(newState));
    } 
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    return defaultBlockState()
      .setValue(FACING, context.getHorizontalDirection().getOpposite())
      .setValue(POWERED, Boolean.valueOf(context.getLevel().hasNeighborSignal(context.getClickedPos())))
      .setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  public int getRows() {
    return 1;
  }
  
  public int getColumns() {
    return 3;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ShelfBlockEntity) {
      ShelfBlockEntity shelfBlockEntity = (ShelfBlockEntity)blockEntity;
      if (!hand.equals(InteractionHand.OFF_HAND)) {
        OptionalInt hitSlot = getHitSlot(hitResult, (Direction)state.getValue(FACING));
        if (hitSlot.isEmpty())
          return InteractionResult.PASS; 
        Inventory inventory = player.getInventory();
        if (level.isClientSide())
          return inventory.getSelectedItem().isEmpty() ? InteractionResult.PASS : InteractionResult.SUCCESS; 
        if (!((Boolean)state.getValue(POWERED))) {
          boolean itemRemoved = swapSingleItem(itemStack, player, shelfBlockEntity, hitSlot.getAsInt(), inventory);
          if (itemRemoved) {
            playSound(level, pos, itemStack.isEmpty() ? SoundEvents.SHELF_TAKE_ITEM : SoundEvents.SHELF_SINGLE_SWAP);
          } else if (!itemStack.isEmpty()) {
            playSound(level, pos, SoundEvents.SHELF_PLACE_ITEM);
          } else {
            return InteractionResult.PASS;
          } 
          return InteractionResult.SUCCESS.heldItemTransformedTo(itemStack);
        } 
        ItemStack previousItem = inventory.getSelectedItem();
        boolean anySwapped = swapHotbar(level, pos, inventory);
        if (!anySwapped)
          return InteractionResult.CONSUME; 
        playSound(level, pos, SoundEvents.SHELF_MULTI_SWAP);
        if (previousItem == inventory.getSelectedItem())
          return InteractionResult.SUCCESS; 
        return InteractionResult.SUCCESS.heldItemTransformedTo(inventory.getSelectedItem());
      } 
    } 
    return InteractionResult.PASS;
  }
  
  private static boolean swapSingleItem(ItemStack itemStack, Player player, ShelfBlockEntity shelfBlockEntity, int hitSlot, Inventory inventory) {
    ItemStack removedItem = shelfBlockEntity.swapItemNoUpdate(hitSlot, itemStack);
    ItemStack newInventoryItem = (player.hasInfiniteMaterials() && removedItem.isEmpty()) ? itemStack.copy() : removedItem;
    inventory.setItem(inventory.getSelectedSlot(), newInventoryItem);
    inventory.setChanged();
    shelfBlockEntity.setChanged((newInventoryItem.has(DataComponents.USE_EFFECTS) && !newInventoryItem.<UseEffects>get(DataComponents.USE_EFFECTS).interactVibrations()) ? null : GameEvent.ITEM_INTERACT_FINISH);
    return !removedItem.isEmpty();
  }
  
  private boolean swapHotbar(Level level, BlockPos pos, Inventory inventory) {
    List<BlockPos> connectedBlocks = getAllBlocksConnectedTo(level, pos);
    if (connectedBlocks.isEmpty())
      return false; 
    boolean anySwapped = false;
    for (int shelfPartIndex = 0; shelfPartIndex < connectedBlocks.size(); shelfPartIndex++) {
      ShelfBlockEntity shelfPart = (ShelfBlockEntity)level.getBlockEntity(connectedBlocks.get(shelfPartIndex));
      if (shelfPart != null) {
        for (int slot = 0; slot < shelfPart.getContainerSize(); slot++) {
          int inventorySlot = 9 - (connectedBlocks.size() - shelfPartIndex) * shelfPart.getContainerSize() + slot;
          if (inventorySlot >= 0 && inventorySlot <= inventory.getContainerSize()) {
            ItemStack placedInventoryItem = inventory.removeItemNoUpdate(inventorySlot);
            ItemStack removedShelfItem = shelfPart.swapItemNoUpdate(slot, placedInventoryItem);
            if (!placedInventoryItem.isEmpty() || !removedShelfItem.isEmpty()) {
              inventory.setItem(inventorySlot, removedShelfItem);
              anySwapped = true;
            } 
          } 
        } 
        inventory.setChanged();
        shelfPart.setChanged(GameEvent.ENTITY_INTERACT);
      } 
    } 
    return anySwapped;
  }
  
  public SideChainPart getSideChainPart(BlockState state) {
    return (SideChainPart)state.getValue(SIDE_CHAIN_PART);
  }
  
  public BlockState setSideChainPart(BlockState state, SideChainPart newPart) {
    return state.setValue(SIDE_CHAIN_PART, newPart);
  }
  
  public Direction getFacing(BlockState state) {
    return (Direction)state.getValue(FACING);
  }
  
  public boolean isConnectable(BlockState state) {
    return (state.is(BlockTags.WOODEN_SHELVES) && state.hasProperty(POWERED) && (Boolean)state.getValue(POWERED));
  }
  
  public int getMaxChainLength() {
    return 3;
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if ((Boolean)state.getValue(POWERED)) {
      updateSelfAndNeighborsOnPoweringUp(level, pos, state, oldState);
    } else {
      updateNeighborsAfterPoweringDown(level, pos, state);
    } 
  }
  
  private void playSound(LevelAccessor level, BlockPos pos, SoundEvent sound) {
    level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    if (level.isClientSide())
      return 0; 
    if (direction != ((Direction)state.getValue(FACING)).getOpposite())
      return 0; 
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ShelfBlockEntity) {
      ShelfBlockEntity shelfBlockEntity = (ShelfBlockEntity)blockEntity;
      int item1Bit = shelfBlockEntity.getItem(0).isEmpty() ? 0 : 1;
      int item2Bit = shelfBlockEntity.getItem(1).isEmpty() ? 0 : 1;
      int item3Bit = shelfBlockEntity.getItem(2).isEmpty() ? 0 : 1;
      return item1Bit | item2Bit << 1 | item3Bit << 2;
    } 
    return 0;
  }
}
