package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluids;

public class DoublePlantBlock extends VegetationBlock {
  public static final MapCodec<DoublePlantBlock> CODEC = simpleCodec(DoublePlantBlock::new);
  
  public MapCodec<? extends DoublePlantBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
  
  public DoublePlantBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    DoubleBlockHalf half = (DoubleBlockHalf)state.getValue(HALF);
    if (directionToNeighbour.getAxis() == Direction.Axis.Y && ((half == DoubleBlockHalf.LOWER) ? true : false) == ((directionToNeighbour == Direction.UP) ? true : false) && (
      !neighbourState.is(this) || neighbourState.getValue(HALF) == half))
      return Blocks.AIR.defaultBlockState(); 
    if (half == DoubleBlockHalf.LOWER && directionToNeighbour == Direction.DOWN && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    Level level = context.getLevel();
    if (pos.getY() < level.getMaxY() && level.getBlockState(pos.above()).canBeReplaced(context))
      return super.getStateForPlacement(context); 
    return null;
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    BlockPos abovePos = pos.above();
    level.setBlock(abovePos, copyWaterloggedFrom(level, abovePos, defaultBlockState().setValue(HALF, DoubleBlockHalf.UPPER)), 3);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
      BlockState belowState = level.getBlockState(pos.below());
      return (belowState.is(this) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER);
    } 
    return super.canSurvive(state, level, pos);
  }
  
  public static void placeAt(LevelAccessor level, BlockState state, BlockPos lowerPos, int updateType) {
    BlockPos upperPos = lowerPos.above();
    level.setBlock(lowerPos, copyWaterloggedFrom(level, lowerPos, state.setValue(HALF, DoubleBlockHalf.LOWER)), updateType);
    level.setBlock(upperPos, copyWaterloggedFrom(level, upperPos, state.setValue(HALF, DoubleBlockHalf.UPPER)), updateType);
  }
  
  public static BlockState copyWaterloggedFrom(LevelReader level, BlockPos pos, BlockState state) {
    if (state.hasProperty(BlockStateProperties.WATERLOGGED))
      return state.setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(level.isWaterAt(pos))); 
    return state;
  }
  
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (!level.isClientSide())
      if (player.preventsBlockDrops()) {
        preventDropFromBottomPart(level, pos, state, player);
      } else {
        dropResources(state, level, pos, null, player, player.getMainHandItem());
      }  
    return super.playerWillDestroy(level, pos, state, player);
  }
  
  public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack destroyedWith) {
    super.playerDestroy(level, player, pos, Blocks.AIR.defaultBlockState(), blockEntity, destroyedWith);
  }
  
  protected static void preventDropFromBottomPart(Level level, BlockPos pos, BlockState state, Player player) {
    DoubleBlockHalf part = (DoubleBlockHalf)state.getValue(HALF);
    if (part == DoubleBlockHalf.UPPER) {
      BlockPos bottomPos = pos.below();
      BlockState bottomState = level.getBlockState(bottomPos);
      if (bottomState.is(state.getBlock()) && bottomState.getValue(HALF) == DoubleBlockHalf.LOWER) {
        BlockState blockState = bottomState.getFluidState().is(Fluids.WATER) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        level.setBlock(bottomPos, blockState, 35);
        level.levelEvent(player, 2001, bottomPos, Block.getId(bottomState));
      } 
    } 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HALF);
  }
  
  protected long getSeed(BlockState state, BlockPos pos) {
    return Mth.getSeed(pos.getX(), pos.below((state.getValue(HALF) == DoubleBlockHalf.LOWER) ? 0 : 1).getY(), pos.getZ());
  }
}
