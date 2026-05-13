package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class SnowyBlock extends Block {
  public static final MapCodec<SnowyBlock> CODEC = simpleCodec(SnowyBlock::new);
  
  protected MapCodec<? extends SnowyBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty SNOWY = BlockStateProperties.SNOWY;
  
  protected SnowyBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(SNOWY, Boolean.valueOf(false)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.UP)
      return state.setValue(SNOWY, Boolean.valueOf(isSnowySetting(neighbourState))); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState aboveState = context.getLevel().getBlockState(context.getClickedPos().above());
    return defaultBlockState().setValue(SNOWY, Boolean.valueOf(isSnowySetting(aboveState)));
  }
  
  protected static boolean isSnowySetting(BlockState aboveState) {
    return aboveState.is(BlockTags.SNOW);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(SNOWY);
  }
}
