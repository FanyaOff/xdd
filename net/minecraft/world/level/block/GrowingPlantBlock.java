package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class GrowingPlantBlock extends Block {
  protected final Direction growthDirection;
  
  protected final boolean scheduleFluidTicks;
  
  protected final VoxelShape shape;
  
  protected GrowingPlantBlock(BlockBehaviour.Properties properties, Direction growthDirection, VoxelShape shape, boolean scheduleFluidTicks) {
    super(properties);
    this.growthDirection = growthDirection;
    this.shape = shape;
    this.scheduleFluidTicks = scheduleFluidTicks;
  }
  
  protected abstract MapCodec<? extends GrowingPlantBlock> codec();
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState growthDirectionState = context.getLevel().getBlockState(context.getClickedPos().relative(this.growthDirection));
    if (growthDirectionState.is(getHeadBlock()) || growthDirectionState.is(getBodyBlock()))
      return getBodyBlock().defaultBlockState(); 
    return getStateForPlacement(context.getLevel().getRandom());
  }
  
  public BlockState getStateForPlacement(RandomSource random) {
    return defaultBlockState();
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos attachedToPos = pos.relative(this.growthDirection.getOpposite());
    BlockState attachedToState = level.getBlockState(attachedToPos);
    if (!canAttachTo(attachedToState))
      return false; 
    return (attachedToState.is(getHeadBlock()) || attachedToState.is(getBodyBlock()) || attachedToState.isFaceSturdy(level, attachedToPos, this.growthDirection));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!state.canSurvive(level, pos))
      level.destroyBlock(pos, true); 
  }
  
  protected boolean canAttachTo(BlockState state) {
    return true;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shape;
  }
  
  protected abstract GrowingPlantHeadBlock getHeadBlock();
  
  protected abstract Block getBodyBlock();
}
