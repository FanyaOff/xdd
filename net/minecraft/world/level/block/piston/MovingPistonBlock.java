package net.minecraft.world.level.block.piston;

import com.mojang.serialization.MapCodec;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MovingPistonBlock extends BaseEntityBlock {
  public static final MapCodec<MovingPistonBlock> CODEC = simpleCodec(MovingPistonBlock::new);
  
  public MapCodec<MovingPistonBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = PistonHeadBlock.FACING;
  
  public static final EnumProperty<PistonType> TYPE = PistonHeadBlock.TYPE;
  
  public MovingPistonBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TYPE, PistonType.DEFAULT));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return null;
  }
  
  public static BlockEntity newMovingBlockEntity(BlockPos position, BlockState blockState, BlockState movedState, Direction direction, boolean extending, boolean isSourcePiston) {
    return new PistonMovingBlockEntity(position, blockState, movedState, direction, extending, isSourcePiston);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.PISTON, PistonMovingBlockEntity::tick);
  }
  
  public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
    BlockPos relative = pos.relative(((Direction)state.getValue(FACING)).getOpposite());
    BlockState blockState = level.getBlockState(relative);
    if (blockState.getBlock() instanceof PistonBaseBlock && (Boolean)blockState.getValue(PistonBaseBlock.EXTENDED))
      level.removeBlock(relative, false); 
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!level.isClientSide() && level.getBlockEntity(pos) == null) {
      level.removeBlock(pos, false);
      return InteractionResult.CONSUME;
    } 
    return InteractionResult.PASS;
  }
  
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
    PistonMovingBlockEntity entity = getBlockEntity(params.getLevel(), BlockPos.containing(params.<Vec3>getParameter(LootContextParams.ORIGIN)));
    if (entity == null)
      return Collections.emptyList(); 
    return entity.getMovedState().getDrops(params);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return Shapes.empty();
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    PistonMovingBlockEntity blockEntity = getBlockEntity(level, pos);
    if (blockEntity != null)
      return blockEntity.getCollisionShape(level, pos); 
    return Shapes.empty();
  }
  
  private PistonMovingBlockEntity getBlockEntity(BlockGetter level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof PistonMovingBlockEntity) {
      PistonMovingBlockEntity pistonMovingBlockEntity = (PistonMovingBlockEntity)blockEntity;
      return pistonMovingBlockEntity;
    } 
    return null;
  }
  
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.INVISIBLE;
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return ItemStack.EMPTY;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, TYPE);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
