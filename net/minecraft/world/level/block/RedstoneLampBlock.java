package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;

public class RedstoneLampBlock extends Block {
  public static final MapCodec<RedstoneLampBlock> CODEC = simpleCodec(RedstoneLampBlock::new);
  
  public MapCodec<RedstoneLampBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty LIT = RedstoneTorchBlock.LIT;
  
  public RedstoneLampBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(LIT, Boolean.valueOf(false)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(LIT, Boolean.valueOf(context.getLevel().hasNeighborSignal(context.getClickedPos())));
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide())
      return; 
    boolean isLit = (Boolean)state.getValue(LIT);
    if (isLit != level.hasNeighborSignal(pos))
      if (isLit) {
        level.scheduleTick(pos, this, 4);
      } else {
        level.setBlock(pos, state.cycle(LIT), 2);
      }  
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if ((Boolean)state.getValue(LIT) && !level.hasNeighborSignal(pos))
      level.setBlock(pos, state.cycle(LIT), 2); 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT);
  }
}
