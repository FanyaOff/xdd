package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;

public class LightningRodBlock extends RodBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<LightningRodBlock> CODEC = simpleCodec(LightningRodBlock::new);
  
  public MapCodec<? extends LightningRodBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  private static final int ACTIVATION_TICKS = 8;
  
  public static final int RANGE = 128;
  
  private static final int SPARK_CYCLE = 200;
  
  public LightningRodBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(WATERLOGGED, Boolean.valueOf(false)).setValue(POWERED, Boolean.valueOf(false)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean isWaterSource = replacedFluidState.is(Fluids.WATER);
    return defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(WATERLOGGED, Boolean.valueOf(isWaterSource));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Boolean)state.getValue(POWERED) ? 15 : 0;
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if ((Boolean)state.getValue(POWERED) && state.getValue(FACING) == direction)
      return 15; 
    return 0;
  }
  
  public void onLightningStrike(BlockState state, Level level, BlockPos pos) {
    level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(true)), 3);
    updateNeighbours(state, level, pos);
    level.scheduleTick(pos, this, 8);
    level.levelEvent(3002, pos, ((Direction)state.getValue(FACING)).getAxis().ordinal());
  }
  
  private void updateNeighbours(BlockState state, Level level, BlockPos pos) {
    Direction front = ((Direction)state.getValue(FACING)).getOpposite();
    level.updateNeighborsAt(pos.relative(front), this, ExperimentalRedstoneUtils.initialOrientation(level, front, null));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(false)), 3);
    updateNeighbours(state, level, pos);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!level.isThundering() || 
      (long)level.getRandom().nextInt(200) > level.getGameTime() % 200L || 
      pos.getY() != level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1)
      return; 
    ParticleUtils.spawnParticlesAlongAxis(((Direction)state.getValue(FACING)).getAxis(), level, pos, 0.125D, ParticleTypes.ELECTRIC_SPARK, UniformInt.of(1, 2));
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if ((Boolean)state.getValue(POWERED))
      updateNeighbours(state, level, pos); 
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (state.is(oldState.getBlock()))
      return; 
    if ((Boolean)state.getValue(POWERED) && !level.getBlockTicks().hasScheduledTick(pos, this))
      level.scheduleTick(pos, this, 8); 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, POWERED, WATERLOGGED);
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
}
