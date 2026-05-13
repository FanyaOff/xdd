package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MangrovePropaguleBlock extends SaplingBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<MangrovePropaguleBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        TreeGrower.CODEC.fieldOf("tree").forGetter(b -> b.treeGrower), 
        (App)propertiesCodec())
      .apply((Applicative)i, MangrovePropaguleBlock::new));
  
  public MapCodec<MangrovePropaguleBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_4;
  
  public static final int MAX_AGE = 4;
  
  private static final int[] SHAPE_MIN_Y = new int[] { 13, 10, 7, 3, 0 };
  
  private static final VoxelShape[] SHAPE_PER_AGE = Block.boxes(4, age -> Block.column(2.0D, (double)SHAPE_MIN_Y[age], 16.0D));
  
  private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
  
  public MangrovePropaguleBlock(TreeGrower treeGrower, BlockBehaviour.Properties properties) {
    super(treeGrower, properties);
    registerDefaultState(this.stateDefinition.any()
        .setValue(STAGE, Integer.valueOf(0))
        .setValue(AGE, Integer.valueOf(0))
        .setValue(WATERLOGGED, Boolean.valueOf(false))
        .setValue(HANGING, Boolean.valueOf(false)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(STAGE).add(AGE).add(WATERLOGGED).add(HANGING);
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return state.is(BlockTags.SUPPORTS_MANGROVE_PROPAGULE);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean isWaterSource = replacedFluidState.is(Fluids.WATER);
    return super.getStateForPlacement(context).setValue(WATERLOGGED, Boolean.valueOf(isWaterSource)).setValue(AGE, Integer.valueOf(4));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    int age = (Boolean)state.getValue(HANGING) ? (Integer)state.getValue(AGE) : 4;
    return SHAPE_PER_AGE[age].move(state.getOffset(pos));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    if (isHanging(state))
      return level.getBlockState(pos.above()).is(BlockTags.SUPPORTS_HANGING_MANGROVE_PROPAGULE); 
    return super.canSurvive(state, level, pos);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour == Direction.UP && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!isHanging(state)) {
      if (random.nextInt(7) == 0)
        advanceTree(level, pos, state, random); 
      return;
    } 
    if (!isFullyGrown(state))
      level.setBlock(pos, state.cycle(AGE), 2); 
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return (!isHanging(state) || !isFullyGrown(state));
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return isHanging(state) ? (!isFullyGrown(state)) : super.isBonemealSuccess(level, random, pos, state);
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    if (isHanging(state) && !isFullyGrown(state)) {
      level.setBlock(pos, state.cycle(AGE), 2);
    } else {
      super.performBonemeal(level, random, pos, state);
    } 
  }
  
  private static boolean isHanging(BlockState state) {
    return (Boolean)state.getValue(HANGING);
  }
  
  private static boolean isFullyGrown(BlockState state) {
    return ((Integer)state.getValue(AGE) == 4);
  }
  
  public static BlockState createNewHangingPropagule() {
    return createNewHangingPropagule(0);
  }
  
  public static BlockState createNewHangingPropagule(int age) {
    return Blocks.MANGROVE_PROPAGULE.defaultBlockState()
      .setValue(HANGING, Boolean.valueOf(true))
      .setValue(AGE, Integer.valueOf(age));
  }
}
