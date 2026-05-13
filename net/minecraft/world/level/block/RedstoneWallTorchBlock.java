package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class RedstoneWallTorchBlock extends RedstoneTorchBlock {
  public static final MapCodec<RedstoneWallTorchBlock> CODEC = simpleCodec(RedstoneWallTorchBlock::new);
  
  public MapCodec<RedstoneWallTorchBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty LIT = RedstoneTorchBlock.LIT;
  
  protected RedstoneWallTorchBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, Boolean.valueOf(true)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return WallTorchBlock.getShape(state);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return WallTorchBlock.canSurvive(level, pos, (Direction)state.getValue(FACING));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return state;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = Blocks.WALL_TORCH.getStateForPlacement(context);
    return (state == null) ? null : defaultBlockState().setValue(FACING, state.getValue(FACING));
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(LIT)))
      return; 
    Direction opposite = ((Direction)state.getValue(FACING)).getOpposite();
    double r = 0.27D;
    double x = (double)pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D + 0.27D * (double)opposite.getStepX();
    double y = (double)pos.getY() + 0.7D + (random.nextDouble() - 0.5D) * 0.2D + 0.22D;
    double z = (double)pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D + 0.27D * (double)opposite.getStepZ();
    level.addParticle(DustParticleOptions.REDSTONE, x, y, z, 0.0D, 0.0D, 0.0D);
  }
  
  protected boolean hasNeighborSignal(Level level, BlockPos pos, BlockState state) {
    Direction opposite = ((Direction)state.getValue(FACING)).getOpposite();
    return level.hasSignal(pos.relative(opposite), opposite);
  }
  
  protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return (state.getValue(FACING) != direction) ? ownSignal(state, level, pos) : 0;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, LIT);
  }
  
  protected Orientation randomOrientation(Level level, BlockState state) {
    return ExperimentalRedstoneUtils.initialOrientation(level, ((Direction)state.getValue(FACING)).getOpposite(), Direction.UP);
  }
}
