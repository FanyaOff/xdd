package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeCache;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CrafterBlock extends BaseEntityBlock {
  public static final MapCodec<CrafterBlock> CODEC = simpleCodec(CrafterBlock::new);
  
  public static final BooleanProperty CRAFTING = BlockStateProperties.CRAFTING;
  
  public static final BooleanProperty TRIGGERED = BlockStateProperties.TRIGGERED;
  
  private static final EnumProperty<FrontAndTop> ORIENTATION = BlockStateProperties.ORIENTATION;
  
  private static final int MAX_CRAFTING_TICKS = 6;
  
  private static final int CRAFTING_TICK_DELAY = 4;
  
  private static final RecipeCache RECIPE_CACHE = new RecipeCache(10);
  
  private static final int CRAFTER_ADVANCEMENT_DIAMETER = 17;
  
  public CrafterBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(ORIENTATION, FrontAndTop.NORTH_UP)
        .setValue(TRIGGERED, Boolean.valueOf(false))
        .setValue(CRAFTING, Boolean.valueOf(false)));
  }
  
  protected MapCodec<CrafterBlock> codec() {
    return CODEC;
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof CrafterBlockEntity) {
      CrafterBlockEntity crafterBlockEntity = (CrafterBlockEntity)blockEntity;
      return crafterBlockEntity.getRedstoneSignal();
    } 
    return 0;
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    boolean shouldTrigger = level.hasNeighborSignal(pos);
    boolean isTriggered = (Boolean)state.getValue(TRIGGERED);
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (shouldTrigger && !isTriggered) {
      level.scheduleTick(pos, this, 4);
      level.setBlock(pos, state.setValue(TRIGGERED, Boolean.valueOf(true)), 2);
      setBlockEntityTriggered(blockEntity, true);
    } else if (!shouldTrigger && isTriggered) {
      level.setBlock(pos, state.setValue(TRIGGERED, Boolean.valueOf(false)).setValue(CRAFTING, Boolean.valueOf(false)), 2);
      setBlockEntityTriggered(blockEntity, false);
    } 
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    dispenseFrom(state, level, pos);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return level.isClientSide() ? null : CrafterBlock.<CrafterBlockEntity, T>createTickerHelper(type, BlockEntityTypes.CRAFTER, CrafterBlockEntity::serverTick);
  }
  
  private void setBlockEntityTriggered(BlockEntity blockEntity, boolean triggered) {
    if (blockEntity instanceof CrafterBlockEntity) {
      CrafterBlockEntity crafterBlockEntity = (CrafterBlockEntity)blockEntity;
      crafterBlockEntity.setTriggered(triggered);
    } 
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    CrafterBlockEntity crafterBlockEntity = new CrafterBlockEntity(worldPosition, blockState);
    crafterBlockEntity.setTriggered((blockState.hasProperty(TRIGGERED) && (Boolean)blockState.getValue(TRIGGERED)));
    return crafterBlockEntity;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction nearestLookingDirection = context.getNearestLookingDirection().getOpposite();
    switch (nearestLookingDirection) {
      default:
        throw new MatchException(null, null);
      case DOWN:
      
      case UP:
      
      case NORTH:
      case SOUTH:
      case WEST:
      case EAST:
        break;
    } 
    Direction verticalDirection = Direction.UP;
    return defaultBlockState()
      .setValue(ORIENTATION, FrontAndTop.fromFrontAndTop(nearestLookingDirection, verticalDirection))
      .setValue(TRIGGERED, Boolean.valueOf(context.getLevel().hasNeighborSignal(context.getClickedPos())));
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    if ((Boolean)state.getValue(TRIGGERED))
      level.scheduleTick(pos, this, 4); 
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!level.isClientSide()) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof CrafterBlockEntity) {
        CrafterBlockEntity crafter = (CrafterBlockEntity)blockEntity;
        player.openMenu(crafter);
      } 
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected void dispenseFrom(BlockState state, ServerLevel level, BlockPos pos) {
    CrafterBlockEntity blockEntity;
    BlockEntity blockEntity1 = level.getBlockEntity(pos);
    if (blockEntity1 instanceof CrafterBlockEntity) {
      blockEntity = (CrafterBlockEntity)blockEntity1;
    } else {
      return;
    } 
    CraftingInput craftInput = blockEntity.asCraftInput();
    Optional<RecipeHolder<CraftingRecipe>> recipe = getPotentialResults(level, craftInput);
    if (recipe.isEmpty()) {
      level.levelEvent(1050, pos, 0);
      return;
    } 
    RecipeHolder<CraftingRecipe> pickedRecipe = recipe.get();
    ItemStack results = pickedRecipe.value().assemble(craftInput);
    if (results.isEmpty()) {
      level.levelEvent(1050, pos, 0);
      return;
    } 
    blockEntity.setCraftingTicksRemaining(6);
    level.setBlock(pos, state.setValue(CRAFTING, Boolean.valueOf(true)), 2);
    results.onCraftedBySystem(level);
    dispenseItem(level, pos, blockEntity, results, state, pickedRecipe);
    for (ItemStack remainingItem : pickedRecipe.value().getRemainingItems(craftInput)) {
      if (!remainingItem.isEmpty())
        dispenseItem(level, pos, blockEntity, remainingItem, state, pickedRecipe); 
    } 
    blockEntity.getItems().forEach(it -> {
          if (it.isEmpty())
            return; 
          it.shrink(1);
        });
    blockEntity.setChanged();
  }
  
  public static Optional<RecipeHolder<CraftingRecipe>> getPotentialResults(ServerLevel level, CraftingInput input) {
    return RECIPE_CACHE.get(level, input);
  }
  
  private void dispenseItem(ServerLevel level, BlockPos pos, CrafterBlockEntity blockEntity, ItemStack results, BlockState blockState, RecipeHolder<?> recipe) {
    Direction direction = ((FrontAndTop)blockState.getValue(ORIENTATION)).front();
    Container into = HopperBlockEntity.getContainerAt(level, pos.relative(direction));
    ItemStack remaining = results.copy();
    if (into != null && (into instanceof CrafterBlockEntity || results.getCount() > into.getMaxStackSize(results))) {
      while (!remaining.isEmpty()) {
        ItemStack copy = remaining.copyWithCount(1);
        ItemStack itemStack = HopperBlockEntity.addItem(blockEntity, into, copy, direction.getOpposite());
        if (!itemStack.isEmpty())
          break; 
        remaining.shrink(1);
      } 
    } else if (into != null) {
      while (!remaining.isEmpty()) {
        int oldSize = remaining.getCount();
        remaining = HopperBlockEntity.addItem(blockEntity, into, remaining, direction.getOpposite());
        if (oldSize == remaining.getCount())
          break; 
      } 
    } 
    if (!remaining.isEmpty()) {
      Vec3 centerPos = Vec3.atCenterOf(pos);
      Vec3 itemSpawnOffset = centerPos.relative(direction, 0.7D);
      DefaultDispenseItemBehavior.spawnItem(level, remaining, 6, direction, itemSpawnOffset);
      for (ServerPlayer player : level.<ServerPlayer>getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(centerPos, 17.0D, 17.0D, 17.0D)))
        CriteriaTriggers.CRAFTER_RECIPE_CRAFTED.trigger(player, recipe.id(), blockEntity.getItems()); 
      level.levelEvent(1049, pos, 0);
      level.levelEvent(2010, pos, direction.get3DDataValue());
    } 
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(ORIENTATION, rotation.rotation().rotate((FrontAndTop)state.getValue(ORIENTATION)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(ORIENTATION, mirror.rotation().rotate((FrontAndTop)state.getValue(ORIENTATION)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(ORIENTATION, TRIGGERED, CRAFTING);
  }
}
