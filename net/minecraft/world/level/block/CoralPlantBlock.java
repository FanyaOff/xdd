package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CoralPlantBlock extends BaseCoralPlantTypeBlock {
  public static final MapCodec<CoralPlantBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        CoralBlock.DEAD_CORAL_FIELD.forGetter(b -> b.deadBlock), 
        (App)propertiesCodec())
      .apply((Applicative)i, CoralPlantBlock::new));
  
  private final Block deadBlock;
  
  public MapCodec<CoralPlantBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(12.0D, 0.0D, 15.0D);
  
  protected CoralPlantBlock(Block deadBlock, BlockBehaviour.Properties properties) {
    super(properties);
    this.deadBlock = deadBlock;
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    tryScheduleDieTick(state, level, level, level.getRandom(), pos);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!scanForWater(state, level, pos))
      level.setBlock(pos, this.deadBlock.defaultBlockState().setValue(WATERLOGGED, Boolean.valueOf(false)), 2); 
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    tryScheduleDieTick(state, level, ticks, random, pos);
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
}
