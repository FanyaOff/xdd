package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SugarCaneBlock extends Block {
  public static final MapCodec<SugarCaneBlock> CODEC = simpleCodec(SugarCaneBlock::new);
  
  public MapCodec<SugarCaneBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
  
  private static final VoxelShape SHAPE = Block.column(12.0D, 0.0D, 16.0D);
  
  protected SugarCaneBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(AGE, Integer.valueOf(0)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!state.canSurvive(level, pos))
      level.destroyBlock(pos, true); 
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.isEmptyBlock(pos.above())) {
      int height = 1;
      while (level.getBlockState(pos.below(height)).is(this))
        height++; 
      if (height < 3) {
        int age = (Integer)state.getValue(AGE);
        if (age == 15) {
          level.setBlockAndUpdate(pos.above(), defaultBlockState());
          level.setBlock(pos, state.setValue(AGE, Integer.valueOf(0)), 260);
        } else {
          level.setBlock(pos, state.setValue(AGE, Integer.valueOf(age + 1)), 260);
        } 
      } 
    } 
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (!state.canSurvive(level, pos))
      ticks.scheduleTick(pos, this, 1); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState stateBelow = level.getBlockState(pos.below());
    if (stateBelow.is(this))
      return true; 
    if (stateBelow.is(BlockTags.SUPPORTS_SUGAR_CANE)) {
      BlockPos below = pos.below();
      for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
        BlockState blockState = level.getBlockState(below.relative(direction));
        FluidState fluidState = level.getFluidState(below.relative(direction));
        if (fluidState.is(FluidTags.SUPPORTS_SUGAR_CANE_ADJACENTLY) || blockState.is(BlockTags.SUPPORTS_SUGAR_CANE_ADJACENTLY))
          return true; 
      } 
    } 
    return false;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AGE);
  }
}
