package net.minecraft.world.level.block;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HopperBlock extends BaseEntityBlock {
  public static final MapCodec<HopperBlock> CODEC = simpleCodec(HopperBlock::new);
  
  public MapCodec<HopperBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING_HOPPER;
  
  public static final BooleanProperty ENABLED = BlockStateProperties.ENABLED;
  
  private final Function<BlockState, VoxelShape> shapes;
  
  private final Map<Direction, VoxelShape> interactionShapes;
  
  public HopperBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(ENABLED, Boolean.valueOf(true)));
    VoxelShape inside = Block.column(12.0D, 11.0D, 16.0D);
    this.shapes = makeShapes(inside);
    this




      
      .interactionShapes = (Map<Direction, VoxelShape>)ImmutableMap.builderWithExpectedSize(5).putAll(Shapes.rotateHorizontal(Shapes.or(inside, Block.boxZ(4.0D, 8.0D, 10.0D, 0.0D, 4.0D)))).put(Direction.DOWN, inside).build();
  }
  
  private Function<BlockState, VoxelShape> makeShapes(VoxelShape inside) {
    VoxelShape spoutlessHopperOutline = Shapes.or(
        Block.column(16.0D, 10.0D, 16.0D), 
        Block.column(8.0D, 4.0D, 10.0D));
    VoxelShape spoutlessHopper = Shapes.join(spoutlessHopperOutline, inside, BooleanOp.ONLY_FIRST);
    Map<Direction, VoxelShape> spouts = Shapes.rotateAll(Block.boxZ(4.0D, 4.0D, 8.0D, 0.0D, 8.0D), new Vec3(8.0D, 6.0D, 8.0D).scale(0.0625D));
    return getShapeForEachState(state -> Shapes.or(spoutlessHopper, 

          
          Shapes.join((VoxelShape)spouts.get(state.getValue(FACING)), Shapes.block(), BooleanOp.AND)), ENABLED);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
    return this.interactionShapes.get(state.getValue(FACING));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction direction = context.getClickedFace().getOpposite();
    return defaultBlockState().setValue(FACING, (direction.getAxis() == Direction.Axis.Y) ? Direction.DOWN : direction).setValue(ENABLED, Boolean.valueOf(true));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new HopperBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return level.isClientSide() ? null : HopperBlock.<HopperBlockEntity, T>createTickerHelper(type, BlockEntityTypes.HOPPER, HopperBlockEntity::pushItemsTick);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.is(state.getBlock()))
      return; 
    checkPoweredState(level, pos, state);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!level.isClientSide()) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof HopperBlockEntity) {
        HopperBlockEntity hopper = (HopperBlockEntity)blockEntity;
        player.openMenu(hopper);
        player.awardStat(Stats.INSPECT_HOPPER);
      } 
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    checkPoweredState(level, pos, state);
  }
  
  private void checkPoweredState(Level level, BlockPos pos, BlockState state) {
    boolean shouldBeOn = !level.hasNeighborSignal(pos);
    if (shouldBeOn != (Boolean)state.getValue(ENABLED))
      level.setBlock(pos, state.setValue(ENABLED, Boolean.valueOf(shouldBeOn)), 2); 
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, ENABLED);
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof HopperBlockEntity) {
      HopperBlockEntity hopperBlockEntity = (HopperBlockEntity)blockEntity;
      HopperBlockEntity.entityInside(level, pos, state, entity, hopperBlockEntity);
    } 
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
