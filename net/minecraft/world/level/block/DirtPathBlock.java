package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DirtPathBlock extends Block {
  public static final MapCodec<DirtPathBlock> CODEC = simpleCodec(DirtPathBlock::new);
  
  public MapCodec<DirtPathBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 15.0D);
  
  protected DirtPathBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    if (!defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos()))
      return Block.pushEntitiesUp(defaultBlockState(), Blocks.DIRT.defaultBlockState(), context.getLevel(), context.getClickedPos()); 
    return super.getStateForPlacement(context);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.UP && 
      !state.canSurvive(level, pos))
      ticks.scheduleTick(pos, this, 1); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    FarmlandBlock.turnToDirt(null, state, level, pos);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState aboveState = level.getBlockState(pos.above());
    return (!aboveState.isSolid() || aboveState.getBlock() instanceof FenceGateBlock);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
