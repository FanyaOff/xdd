package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ComparatorMode;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.ticks.TickPriority;

public class ComparatorBlock extends DiodeBlock implements EntityBlock {
  public static final MapCodec<ComparatorBlock> CODEC = simpleCodec(ComparatorBlock::new);
  
  public MapCodec<ComparatorBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<ComparatorMode> MODE = BlockStateProperties.MODE_COMPARATOR;
  
  public ComparatorBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, Boolean.valueOf(false)).setValue(MODE, ComparatorMode.COMPARE));
  }
  
  protected int getDelay(BlockState state) {
    return 2;
  }
  
  public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN && !canSurviveOn(level, neighbourPos, neighbourState))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected int getOutputSignal(BlockGetter level, BlockPos pos, BlockState state) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ComparatorBlockEntity) {
      ComparatorBlockEntity comparatorBlockEntity = (ComparatorBlockEntity)blockEntity;
      return comparatorBlockEntity.getOutputSignal();
    } 
    return 0;
  }
  
  private int calculateOutputSignal(Level level, BlockPos pos, BlockState state) {
    int inputSignal = getInputSignal(level, pos, state);
    if (inputSignal == 0)
      return 0; 
    int alternateSignal = getAlternateSignal(level, pos, state);
    if (alternateSignal > inputSignal)
      return 0; 
    if (state.getValue(MODE) == ComparatorMode.SUBTRACT)
      return inputSignal - alternateSignal; 
    return inputSignal;
  }
  
  protected boolean shouldTurnOn(Level level, BlockPos pos, BlockState state) {
    int input = getInputSignal(level, pos, state);
    if (input == 0)
      return false; 
    int sideInput = getAlternateSignal(level, pos, state);
    if (input > sideInput)
      return true; 
    return (input == sideInput && state.getValue(MODE) == ComparatorMode.COMPARE);
  }
  
  protected int getInputSignal(Level level, BlockPos pos, BlockState state) {
    int resultSignal = super.getInputSignal(level, pos, state);
    Direction direction = (Direction)state.getValue(FACING);
    BlockPos targetPos = pos.relative(direction);
    BlockState targetState = level.getBlockState(targetPos);
    if (targetState.hasAnalogOutputSignal()) {
      resultSignal = targetState.getAnalogOutputSignal(level, targetPos, direction.getOpposite());
    } else if (resultSignal < 15 && targetState.isRedstoneConductor(level, targetPos)) {
      targetPos = targetPos.relative(direction);
      targetState = level.getBlockState(targetPos);
      ItemFrame itemFrame = getItemFrame(level, direction, targetPos);
      int itemFrameOrBlockSignal = Math.max(
          (itemFrame == null) ? Integer.MIN_VALUE : itemFrame.getAnalogOutput(), 
          targetState.hasAnalogOutputSignal() ? targetState.getAnalogOutputSignal(level, targetPos, direction.getOpposite()) : Integer.MIN_VALUE);
      if (itemFrameOrBlockSignal != Integer.MIN_VALUE)
        resultSignal = itemFrameOrBlockSignal; 
    } 
    return resultSignal;
  }
  
  private ItemFrame getItemFrame(Level level, Direction direction, BlockPos tPos) {
    List<ItemFrame> itemFrames = level.getEntitiesOfClass(ItemFrame.class, new AABB((double)tPos.getX(), (double)tPos.getY(), (double)tPos.getZ(), (double)(tPos.getX() + 1), (double)(tPos.getY() + 1), (double)(tPos.getZ() + 1)), entity -> (entity.getDirection() == direction));
    if (itemFrames.size() == 1)
      return itemFrames.get(0); 
    return null;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!(player.getAbilities()).mayBuild)
      return InteractionResult.PASS; 
    state = state.cycle(MODE);
    float pitch = (state.getValue(MODE) == ComparatorMode.SUBTRACT) ? 0.55F : 0.5F;
    level.playSound(player, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3F, pitch);
    level.setBlock(pos, state, 2);
    if (level.getBlockState(pos).is(this))
      refreshOutputState(level, pos, state); 
    return InteractionResult.SUCCESS;
  }
  
  protected void checkTickOnNeighbor(Level level, BlockPos pos, BlockState state) {
    if (level.getBlockTicks().willTickThisTick(pos, this))
      return; 
    int outputValue = calculateOutputSignal(level, pos, state);
    BlockEntity blockEntity = level.getBlockEntity(pos);
    ComparatorBlockEntity comparatorBlockEntity = (ComparatorBlockEntity)blockEntity;
    int oldValue = (blockEntity instanceof ComparatorBlockEntity) ? comparatorBlockEntity.getOutputSignal() : 0;
    if (outputValue != oldValue || (Boolean)state.getValue(POWERED) != shouldTurnOn(level, pos, state)) {
      TickPriority priority = shouldPrioritize(level, pos, state) ? TickPriority.HIGH : TickPriority.NORMAL;
      level.scheduleTick(pos, this, 2, priority);
    } 
  }
  
  private void refreshOutputState(Level level, BlockPos pos, BlockState state) {
    int outputValue = calculateOutputSignal(level, pos, state);
    BlockEntity blockEntity = level.getBlockEntity(pos);
    int oldValue = 0;
    if (blockEntity instanceof ComparatorBlockEntity) {
      ComparatorBlockEntity comparatorBlockEntity = (ComparatorBlockEntity)blockEntity;
      oldValue = comparatorBlockEntity.getOutputSignal();
      comparatorBlockEntity.setOutputSignal(outputValue);
    } 
    if (oldValue != outputValue || state.getValue(MODE) == ComparatorMode.COMPARE) {
      boolean sourceOn = shouldTurnOn(level, pos, state);
      boolean isOn = (Boolean)state.getValue(POWERED);
      if (isOn && !sourceOn) {
        level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(false)), 2);
      } else if (!isOn && sourceOn) {
        level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(true)), 2);
      } 
      updateNeighborsInFront(level, pos, state);
    } 
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    refreshOutputState(level, pos, state);
  }
  
  protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
    super.triggerEvent(state, level, pos, b0, b1);
    BlockEntity blockEntity = level.getBlockEntity(pos);
    return (blockEntity != null && blockEntity.triggerEvent(b0, b1));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new ComparatorBlockEntity(worldPosition, blockState);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, MODE, POWERED);
  }
}
