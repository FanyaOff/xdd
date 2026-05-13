package net.minecraft.world.level.block;

import com.google.common.annotations.VisibleForTesting;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SculkSensorBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<SculkSensorBlock> CODEC = simpleCodec(SculkSensorBlock::new);
  
  public static final int ACTIVE_TICKS = 30;
  
  public static final int COOLDOWN_TICKS = 10;
  
  public MapCodec<? extends SculkSensorBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<SculkSensorPhase> PHASE = BlockStateProperties.SCULK_SENSOR_PHASE;
  
  public static final IntegerProperty POWER = BlockStateProperties.POWER;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 8.0D);
  
  private static final float[] RESONANCE_PITCH_BEND;
  
  static {
    RESONANCE_PITCH_BEND = Util.<float[]>make(new float[16], arr -> {
          int[] toneMap = { 
              0, 0, 2, 4, 6, 7, 9, 10, 12, 14, 
              15, 18, 19, 21, 22, 24 };
          for (int i = 0; i < 16; i++)
            arr[i] = NoteBlock.getPitchFromNote(toneMap[i]); 
        });
  }
  
  public SculkSensorBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(PHASE, SculkSensorPhase.INACTIVE).setValue(POWER, Integer.valueOf(0)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    FluidState replacedFluidState = context.getLevel().getFluidState(pos);
    return defaultBlockState().setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (getPhase(state) != SculkSensorPhase.ACTIVE) {
      if (getPhase(state) == SculkSensorPhase.COOLDOWN) {
        level.setBlock(pos, state.setValue(PHASE, SculkSensorPhase.INACTIVE), 3);
        if (!((Boolean)state.getValue(WATERLOGGED)))
          level.playSound(null, pos, SoundEvents.SCULK_CLICKING_STOP, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.2F + 0.8F); 
      } 
      return;
    } 
    deactivate(level, pos, state);
  }
  
  public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
    if (!level.isClientSide() && canActivate(onState) && !entity.is(EntityTypes.WARDEN)) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof SculkSensorBlockEntity) {
        SculkSensorBlockEntity sculkSensor = (SculkSensorBlockEntity)blockEntity;
        if (level instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level;
          if (sculkSensor.getVibrationUser().canReceiveVibration(serverLevel, pos, GameEvent.STEP, GameEvent.Context.of(onState)))
            sculkSensor.getListener().forceScheduleVibration(serverLevel, GameEvent.STEP, GameEvent.Context.of(entity), entity.position()); 
        } 
      } 
    } 
    super.stepOn(level, pos, onState, entity);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (level.isClientSide() || state.is(oldState.getBlock()))
      return; 
    if ((Integer)state.getValue(POWER) > 0 && !level.getBlockTicks().hasScheduledTick(pos, this))
      level.setBlock(pos, state.setValue(POWER, Integer.valueOf(0)), 18); 
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (getPhase(state) == SculkSensorPhase.ACTIVE)
      updateNeighbours(level, pos, state); 
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  private static void updateNeighbours(Level level, BlockPos pos, BlockState state) {
    Block block = state.getBlock();
    level.updateNeighborsAt(pos, block);
    level.updateNeighborsAt(pos.below(), block);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new SculkSensorBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    if (!level.isClientSide())
      return createTickerHelper(type, BlockEntityTypes.SCULK_SENSOR, (innerLevel, pos, state, entity) -> VibrationSystem.Ticker.tick(innerLevel, entity.getVibrationData(), entity.getVibrationUser())); 
    return null;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Integer)state.getValue(POWER);
  }
  
  public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if (direction == Direction.UP)
      return state.getSignal(level, pos, direction); 
    return 0;
  }
  
  public static SculkSensorPhase getPhase(BlockState state) {
    return (SculkSensorPhase)state.getValue(PHASE);
  }
  
  public static boolean canActivate(BlockState state) {
    return (getPhase(state) == SculkSensorPhase.INACTIVE);
  }
  
  public static void deactivate(Level level, BlockPos pos, BlockState state) {
    level.setBlock(pos, state.setValue(PHASE, SculkSensorPhase.COOLDOWN).setValue(POWER, Integer.valueOf(0)), 3);
    level.scheduleTick(pos, state.getBlock(), 10);
    updateNeighbours(level, pos, state);
  }
  
  @VisibleForTesting
  public int getActiveTicks() {
    return 30;
  }
  
  public void activate(Entity sourceEntity, Level level, BlockPos pos, BlockState state, int calculatedPower, int vibrationFrequency) {
    level.setBlock(pos, state.setValue(PHASE, SculkSensorPhase.ACTIVE).setValue(POWER, Integer.valueOf(calculatedPower)), 3);
    level.scheduleTick(pos, state.getBlock(), getActiveTicks());
    updateNeighbours(level, pos, state);
    tryResonateVibration(sourceEntity, level, pos, vibrationFrequency);
    level.gameEvent(sourceEntity, GameEvent.SCULK_SENSOR_TENDRILS_CLICKING, pos);
    if (!((Boolean)state.getValue(WATERLOGGED)))
      level.playSound(null, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.SCULK_CLICKING, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.2F + 0.8F); 
  }
  
  public static void tryResonateVibration(Entity sourceEntity, Level level, BlockPos pos, int vibrationFrequency) {
    for (Direction direction : Direction.values()) {
      BlockPos relativePos = pos.relative(direction);
      BlockState blockState = level.getBlockState(relativePos);
      if (blockState.is(BlockTags.VIBRATION_RESONATORS)) {
        level.gameEvent(VibrationSystem.getResonanceEventByFrequency(vibrationFrequency), relativePos, GameEvent.Context.of(sourceEntity, blockState));
        float pitch = RESONANCE_PITCH_BEND[vibrationFrequency];
        level.playSound(null, relativePos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, pitch);
      } 
    } 
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (getPhase(state) != SculkSensorPhase.ACTIVE)
      return; 
    Direction dir = Direction.getRandom(random);
    if (dir == Direction.UP || dir == Direction.DOWN)
      return; 
    double x = (double)pos.getX() + 0.5D + ((dir.getStepX() == 0) ? (0.5D - random.nextDouble()) : ((double)dir.getStepX() * 0.6D));
    double y = (double)pos.getY() + 0.25D;
    double z = (double)pos.getZ() + 0.5D + ((dir.getStepZ() == 0) ? (0.5D - random.nextDouble()) : ((double)dir.getStepZ() * 0.6D));
    double ya = (double)random.nextFloat() * 0.04D;
    level.addParticle(DustColorTransitionOptions.SCULK_TO_REDSTONE, x, y, z, 0.0D, ya, 0.0D);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(PHASE, POWER, WATERLOGGED);
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    BlockEntity entity = level.getBlockEntity(pos);
    if (entity instanceof SculkSensorBlockEntity) {
      SculkSensorBlockEntity sculk = (SculkSensorBlockEntity)entity;
      return (getPhase(state) == SculkSensorPhase.ACTIVE) ? sculk.getLastVibrationFrequency() : 0;
    } 
    return 0;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
    super.spawnAfterBreak(state, level, pos, tool, dropExperience);
    if (dropExperience)
      tryDropExperience(level, pos, tool, ConstantInt.of(5)); 
  }
}
