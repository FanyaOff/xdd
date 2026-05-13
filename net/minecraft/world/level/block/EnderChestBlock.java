package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EnderChestBlock extends AbstractChestBlock<EnderChestBlockEntity> implements SimpleWaterloggedBlock {
  public static final MapCodec<EnderChestBlock> CODEC = simpleCodec(EnderChestBlock::new);
  
  public MapCodec<EnderChestBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE = Block.column(14.0D, 0.0D, 14.0D);
  
  private static final Component CONTAINER_TITLE = Component.translatable("container.enderchest");
  
  protected EnderChestBlock(BlockBehaviour.Properties properties) {
    super(properties, () -> BlockEntityTypes.ENDER_CHEST);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  public DoubleBlockCombiner.NeighborCombineResult<? extends ChestBlockEntity> combine(BlockState state, Level level, BlockPos pos, boolean ignoreBeingBlocked) {
    return DoubleBlockCombiner.Combiner::acceptNone;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    EnderChestBlockEntity enderChest;
    PlayerEnderChestContainer container = player.getEnderChestInventory();
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (container != null && blockEntity instanceof EnderChestBlockEntity) {
      enderChest = (EnderChestBlockEntity)blockEntity;
    } else {
      return InteractionResult.SUCCESS;
    } 
    BlockPos above = pos.above();
    if (level.getBlockState(above).isRedstoneConductor(level, above))
      return InteractionResult.SUCCESS; 
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      container.setActiveChest(enderChest);
      player.openMenu(new SimpleMenuProvider((containerId, inventory, p) -> ChestMenu.threeRows(containerId, inventory, container), CONTAINER_TITLE));
      player.awardStat(Stats.OPEN_ENDERCHEST);
      PiglinAi.angerNearbyPiglins(serverLevel, player, true);
    } 
    return InteractionResult.SUCCESS;
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new EnderChestBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return level.isClientSide() ? createTickerHelper(type, BlockEntityTypes.ENDER_CHEST, EnderChestBlockEntity::lidAnimateTick) : null;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    for (int i = 0; i < 3; i++) {
      int flipX = random.nextInt(2) * 2 - 1;
      int flipZ = random.nextInt(2) * 2 - 1;
      double x = (double)pos.getX() + 0.5D + 0.25D * (double)flipX;
      double y = (double)((float)pos.getY() + random.nextFloat());
      double z = (double)pos.getZ() + 0.5D + 0.25D * (double)flipZ;
      double xa = (double)(random.nextFloat() * (float)flipX);
      double ya = ((double)random.nextFloat() - 0.5D) * 0.125D;
      double za = (double)(random.nextFloat() * (float)flipZ);
      level.addParticle(ParticleTypes.PORTAL, x, y, z, xa, ya, za);
    } 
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
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof EnderChestBlockEntity) {
      EnderChestBlockEntity enderChestBlockEntity = (EnderChestBlockEntity)blockEntity;
      enderChestBlockEntity.recheckOpen();
    } 
  }
}
