package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HangingMossBlock extends Block implements BonemealableBlock {
  public static final MapCodec<HangingMossBlock> CODEC = simpleCodec(HangingMossBlock::new);
  
  private static final VoxelShape SHAPE_BASE = Block.column(14.0D, 0.0D, 16.0D);
  
  private static final VoxelShape SHAPE_TIP = Block.column(14.0D, 2.0D, 16.0D);
  
  public MapCodec<HangingMossBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty TIP = BlockStateProperties.TIP;
  
  public HangingMossBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(TIP, Boolean.valueOf(true)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (Boolean)state.getValue(TIP) ? SHAPE_TIP : SHAPE_BASE;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (random.nextInt(500) == 0) {
      BlockState above = level.getBlockState(pos.above());
      if (above.is(BlockTags.PALE_OAK_LOGS) || above.is(Blocks.PALE_OAK_LEAVES))
        level.playLocalSound((double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), SoundEvents.PALE_HANGING_MOSS_IDLE, SoundSource.AMBIENT, 1.0F, 1.0F, false); 
    } 
  }
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return true;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return canStayAtPosition(level, pos);
  }
  
  private boolean canStayAtPosition(BlockGetter level, BlockPos pos) {
    BlockPos neighbourPos = pos.relative(Direction.UP);
    BlockState blockState = level.getBlockState(neighbourPos);
    return (MultifaceBlock.canAttachTo(level, Direction.UP, neighbourPos, blockState) || blockState.is(this));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (!canStayAtPosition(level, pos))
      ticks.scheduleTick(pos, this, 1); 
    return state.setValue(TIP, Boolean.valueOf(!level.getBlockState(pos.below()).is(this)));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!canStayAtPosition(level, pos))
      level.destroyBlock(pos, true); 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(TIP);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    BlockPos growPos = getTip(level, pos).below();
    return (canGrowInto(level.getBlockState(growPos)) && level.isInsideBuildHeight(growPos));
  }
  
  private boolean canGrowInto(BlockState state) {
    return state.isAir();
  }
  
  public BlockPos getTip(BlockGetter level, BlockPos pos) {
    BlockState forwardState;
    BlockPos.MutableBlockPos forwardPos = pos.mutable();
    do {
      forwardPos.move(Direction.DOWN);
      forwardState = level.getBlockState(forwardPos);
    } while (forwardState.is(this));
    return forwardPos.relative(Direction.UP).immutable();
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    BlockPos tipPos = getTip(level, pos).below();
    if (!canGrowInto(level.getBlockState(tipPos)))
      return; 
    level.setBlockAndUpdate(tipPos, state.setValue(TIP, Boolean.valueOf(true)));
  }
}
