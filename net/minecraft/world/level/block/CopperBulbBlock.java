package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;

public class CopperBulbBlock extends Block {
  public static final MapCodec<CopperBulbBlock> CODEC = simpleCodec(CopperBulbBlock::new);
  
  protected MapCodec<? extends CopperBulbBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final BooleanProperty LIT = BlockStateProperties.LIT;
  
  public CopperBulbBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(LIT, Boolean.valueOf(false)).setValue(POWERED, Boolean.valueOf(false)));
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.getBlock() != state.getBlock() && level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      checkAndFlip(state, serverLevel, pos);
    } 
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      checkAndFlip(state, serverLevel, pos);
    } 
  }
  
  public void checkAndFlip(BlockState state, ServerLevel level, BlockPos pos) {
    boolean signal = level.hasNeighborSignal(pos);
    if (signal == (Boolean)state.getValue(POWERED))
      return; 
    BlockState newState = state;
    if (!((Boolean)state.getValue(POWERED))) {
      newState = newState.cycle(LIT);
      level.playSound(null, pos, (Boolean)newState.getValue(LIT) ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS);
    } 
    level.setBlock(pos, newState.setValue(POWERED, Boolean.valueOf(signal)), 3);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT, POWERED);
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return (Boolean)level.getBlockState(pos).getValue(LIT) ? 15 : 0;
  }
}
