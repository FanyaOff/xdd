package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ShulkerBoxBlock extends BaseEntityBlock {
  public static final MapCodec<ShulkerBoxBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        DyeColor.CODEC.optionalFieldOf("color").forGetter(b -> Optional.ofNullable(b.color)), 
        (App)propertiesCodec())
      .apply((Applicative)i, (color, properties) -> new ShulkerBoxBlock(color.orElse(null), properties)));
  
  public MapCodec<ShulkerBoxBlock> codec() {
    return CODEC;
  }
  
  public static final Map<Direction, VoxelShape> SHAPES_OPEN_SUPPORT = Shapes.rotateAll(Block.boxZ(16.0D, 0.0D, 1.0D));
  
  public static final EnumProperty<Direction> FACING = DirectionalBlock.FACING;
  
  public static final Identifier CONTENTS = Identifier.withDefaultNamespace("contents");
  
  private final DyeColor color;
  
  public ShulkerBoxBlock(DyeColor color, BlockBehaviour.Properties properties) {
    super(properties);
    this.color = color;
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new ShulkerBoxBlockEntity(this.color, worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.SHULKER_BOX, ShulkerBoxBlockEntity::tick);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof ShulkerBoxBlockEntity) {
        ShulkerBoxBlockEntity shulkerBoxBlockEntity = (ShulkerBoxBlockEntity)blockEntity;
        if (canOpen(state, level, pos, shulkerBoxBlockEntity)) {
          player.openMenu(shulkerBoxBlockEntity);
          player.awardStat(Stats.OPEN_SHULKER_BOX);
          PiglinAi.angerNearbyPiglins(serverLevel, player, true);
        } 
      } 
    } 
    return InteractionResult.SUCCESS;
  }
  
  private static boolean canOpen(BlockState state, Level level, BlockPos pos, ShulkerBoxBlockEntity blockEntity) {
    if (blockEntity.getAnimationStatus() != ShulkerBoxBlockEntity.AnimationStatus.CLOSED)
      return true; 
    AABB lidOpenBoundingBox = Shulker.getProgressDeltaAabb(1.0F, (Direction)state.getValue(FACING), 0.0F, 0.5F, Vec3.atBottomCenterOf(pos)).deflate(1.0E-6D);
    return level.noCollision(lidOpenBoundingBox);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getClickedFace());
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING);
  }
  
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ShulkerBoxBlockEntity) {
      ShulkerBoxBlockEntity shulkerBoxBlockEntity = (ShulkerBoxBlockEntity)blockEntity;
      if (!level.isClientSide() && player.preventsBlockDrops() && !shulkerBoxBlockEntity.isEmpty()) {
        ItemStack itemStack = new ItemStack(state.getBlock());
        itemStack.applyComponents(blockEntity.collectComponents());
        ItemEntity entity = new ItemEntity(level, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, itemStack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
      } else {
        shulkerBoxBlockEntity.unpackLootTable(player);
      } 
    } 
    return super.playerWillDestroy(level, pos, state, player);
  }
  
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
    BlockEntity blockEntity = params.<BlockEntity>getOptionalParameter(LootContextParams.BLOCK_ENTITY);
    if (blockEntity instanceof ShulkerBoxBlockEntity) {
      ShulkerBoxBlockEntity shulkerBoxBlockEntity = (ShulkerBoxBlockEntity)blockEntity;
      params = params.withDynamicDrop(CONTENTS, output -> {
            for (int i = 0; i < shulkerBoxBlockEntity.getContainerSize(); i++)
              output.accept(shulkerBoxBlockEntity.getItem(i)); 
          });
    } 
    return super.getDrops(state, params);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    BlockEntity entity = level.getBlockEntity(pos);
    if (entity instanceof ShulkerBoxBlockEntity) {
      ShulkerBoxBlockEntity shulker = (ShulkerBoxBlockEntity)entity;
      if (!shulker.isClosed())
        return SHAPES_OPEN_SUPPORT.get(((Direction)state.getValue(FACING)).getOpposite()); 
    } 
    return Shapes.block();
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    BlockEntity entity = level.getBlockEntity(pos);
    if (entity instanceof ShulkerBoxBlockEntity) {
      ShulkerBoxBlockEntity shulkerBoxBlockEntity = (ShulkerBoxBlockEntity)entity;
      return Shapes.create(shulkerBoxBlockEntity.getBoundingBox(state));
    } 
    return Shapes.block();
  }
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return false;
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
  }
  
  public DyeColor getColor() {
    return this.color;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
}
