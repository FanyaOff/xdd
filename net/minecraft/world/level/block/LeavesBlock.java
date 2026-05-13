package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class LeavesBlock extends Block implements SimpleWaterloggedBlock {
  public static final int DECAY_DISTANCE = 7;
  
  public static final IntegerProperty DISTANCE = BlockStateProperties.DISTANCE;
  
  public static final BooleanProperty PERSISTENT = BlockStateProperties.PERSISTENT;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  protected final float leafParticleChance;
  
  private static final int TICK_DELAY = 1;
  
  private static volatile boolean cutoutLeaves = true;
  
  public abstract MapCodec<? extends LeavesBlock> codec();
  
  public LeavesBlock(float leafParticleChance, BlockBehaviour.Properties properties) {
    super(properties);
    this.leafParticleChance = leafParticleChance;
    registerDefaultState(this.stateDefinition.any().setValue(DISTANCE, Integer.valueOf(7)).setValue(PERSISTENT, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
    if (!cutoutLeaves && neighborState.getBlock() instanceof LeavesBlock)
      return true; 
    return super.skipRendering(state, neighborState, direction);
  }
  
  public static void setCutoutLeaves(boolean cutoutLeaves) {
    LeavesBlock.cutoutLeaves = cutoutLeaves;
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    return Shapes.empty();
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return ((Integer)state.getValue(DISTANCE) == 7 && !((Boolean)state.getValue(PERSISTENT)));
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (decaying(state)) {
      dropResources(state, level, pos);
      level.removeBlock(pos, false);
    } 
  }
  
  protected boolean decaying(BlockState state) {
    return (!((Boolean)state.getValue(PERSISTENT)) && (Integer)state.getValue(DISTANCE) == 7);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    level.setBlock(pos, updateDistance(state, level, pos), 3);
  }
  
  protected int getLightDampening(BlockState state) {
    return 1;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    int distanceFromNeighbor = getDistanceAt(neighbourState) + 1;
    if (distanceFromNeighbor != 1 || (Integer)state.getValue(DISTANCE) != distanceFromNeighbor)
      ticks.scheduleTick(pos, this, 1); 
    return state;
  }
  
  private static BlockState updateDistance(BlockState state, LevelAccessor level, BlockPos pos) {
    int newDistance = 7;
    BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
    for (Direction direction : Direction.values()) {
      neighborPos.setWithOffset(pos, direction);
      newDistance = Math.min(newDistance, getDistanceAt(level.getBlockState(neighborPos)) + 1);
      if (newDistance == 1)
        break; 
    } 
    return state.setValue(DISTANCE, Integer.valueOf(newDistance));
  }
  
  private static int getDistanceAt(BlockState state) {
    return getOptionalDistanceAt(state).orElse(7);
  }
  
  public static OptionalInt getOptionalDistanceAt(BlockState state) {
    if (state.is(BlockTags.PREVENTS_NEARBY_LEAF_DECAY))
      return OptionalInt.of(0); 
    if (state.hasProperty(DISTANCE))
      return OptionalInt.of(((Integer)state.getValue(DISTANCE)).intValue()); 
    return OptionalInt.empty();
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    super.animateTick(state, level, pos, random);
    BlockPos below = pos.below();
    BlockState belowState = level.getBlockState(below);
    makeDrippingWaterParticles(level, pos, random, belowState, below);
    makeFallingLeavesParticles(level, pos, random, belowState, below);
  }
  
  private static void makeDrippingWaterParticles(Level level, BlockPos pos, RandomSource random, BlockState belowState, BlockPos below) {
    if (!level.isRainingAt(pos.above()))
      return; 
    if (random.nextInt(15) != 1)
      return; 
    if (belowState.canOcclude() && belowState.isFaceSturdy(level, below, Direction.UP))
      return; 
    ParticleUtils.spawnParticleBelow(level, pos, random, ParticleTypes.DRIPPING_WATER);
  }
  
  private void makeFallingLeavesParticles(Level level, BlockPos pos, RandomSource random, BlockState belowState, BlockPos below) {
    if (random.nextFloat() >= this.leafParticleChance)
      return; 
    if (isFaceFull(belowState.getCollisionShape(level, below), Direction.UP))
      return; 
    spawnFallingLeavesParticle(level, pos, random);
  }
  
  protected abstract void spawnFallingLeavesParticle(Level paramLevel, BlockPos paramBlockPos, RandomSource paramRandomSource);
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(DISTANCE, PERSISTENT, WATERLOGGED);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    BlockState state = defaultBlockState().setValue(PERSISTENT, Boolean.valueOf(true)).setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
    return updateDistance(state, context.getLevel(), context.getClickedPos());
  }
}
