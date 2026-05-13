package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.PotentSulfurBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.PotentSulfurState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;

public class PotentSulfurBlock extends BaseEntityBlock {
  public static final int ALLOWED_WATER_BLOCKS_ABOVE = 4;
  
  public static final MapCodec<PotentSulfurBlock> CODEC = simpleCodec(PotentSulfurBlock::new);
  
  public static final EnumProperty<PotentSulfurState> STATE = BlockStateProperties.POTENT_SULFUR_STATE;
  
  public MapCodec<PotentSulfurBlock> codec() {
    return CODEC;
  }
  
  public PotentSulfurBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(STATE, PotentSulfurState.DRY));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(STATE);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new PotentSulfurBlockEntity(worldPosition, blockState);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    return validBlockState(state, level, pos);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return validBlockState(defaultBlockState(), context.getLevel(), context.getClickedPos());
  }
  
  private static BlockState validBlockState(BlockState state, LevelReader level, BlockPos pos) {
    if (!level.getFluidState(pos.above()).isSourceOfType(Fluids.WATER))
      return state.setValue(STATE, PotentSulfurState.DRY); 
    BlockState belowState = level.getBlockState(pos.below());
    if (belowState.is(BlockTags.CAUSES_CONTINUOUS_GEYSER_ERUPTIONS))
      return state.setValue(STATE, PotentSulfurState.CONTINUOUS); 
    if (belowState.is(BlockTags.CAUSES_PERIODIC_GEYSER_ERUPTIONS)) {
      boolean isGeyser = (state.getValue(STATE) == PotentSulfurState.ERUPTING || state.getValue(STATE) == PotentSulfurState.DORMANT);
      if (!isGeyser) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof PotentSulfurBlockEntity) {
          PotentSulfurBlockEntity potentSulfurEntity = (PotentSulfurBlockEntity)blockEntity;
          potentSulfurEntity.resetCountdown();
        } 
      } 
      if (state.getValue(STATE) == PotentSulfurState.ERUPTING)
        return state; 
      return state.setValue(STATE, PotentSulfurState.DORMANT);
    } 
    return state.setValue(STATE, PotentSulfurState.WET);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    super.onPlace(state, level, pos, oldState, movedByPiston);
    if (state.getValue(STATE) == PotentSulfurState.ERUPTING || state.getValue(STATE) == PotentSulfurState.CONTINUOUS) {
      level.blockEvent(pos, this, 0, 0);
      level.playSound(null, pos, (state.getValue(STATE) == PotentSulfurState.CONTINUOUS) ? SoundEvents.GEYSER_CONTINUOUS_START : SoundEvents.GEYSER_ERUPTION_START, SoundSource.BLOCKS, 1.0F, 1.0F);
      level.gameEvent(GameEvent.BLOCK_ACTIVATE, pos, GameEvent.Context.of(state));
    } 
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (state.getValue(STATE) == PotentSulfurState.DRY)
      return; 
    if (!level.getFluidState(pos.above()).isSourceOfType(Fluids.WATER))
      return; 
    spawnBubbleParticlesAt(level, random, (double)pos.getX(), (double)(pos.getY() + 1), (double)pos.getZ());
    spawnBubbleParticlesAt(level, random, (double)pos.getX(), (double)(pos.getY() + 1), (double)pos.getZ());
    if (random.nextInt(10) == 0)
      level.playLocalSound((double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), SoundEvents.NOXIOUS_GAS, SoundSource.AMBIENT, 1.0F, 1.0F, false); 
  }
  
  private static void spawnBubbleParticlesAt(Level level, RandomSource random, double x, double y, double z) {
    level.addAlwaysVisibleParticle(ParticleTypes.SULFUR_BUBBLES, x + (double)random.nextFloat(), y + (double)random.nextFloat(), z + (double)random.nextFloat(), 0.0D, 0.0D, 0.0D);
  }
  
  protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof PotentSulfurBlockEntity) {
      PotentSulfurBlockEntity entity = (PotentSulfurBlockEntity)blockEntity;
      entity.eruptionTick = level.getGameTime();
    } 
    return true;
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    boolean client = level.isClientSide();
    switch ((PotentSulfurState)blockState.getValue(STATE)) {
      default:
        throw new MatchException(null, null);
      case DRY:
      
      case WET:
        if (client)
          return (BlockEntityTicker<T>)PotentSulfurBlockEntity.CLIENT_NOXIOUS_GAS_TICKER; 
      case DORMANT:
        if (client)
          return (BlockEntityTicker<T>)PotentSulfurBlockEntity.CLIENT_NOXIOUS_GAS_TICKER; 
      case ERUPTING:
        if (client)
          return (BlockEntityTicker)PotentSulfurBlockEntity.CLIENT_GEYSER_PLUME_TICKER.apply((T)SoundEvents.GEYSER_ERUPTION_ACTIVE); 
      case CONTINUOUS:
        if (client)
          return (BlockEntityTicker)PotentSulfurBlockEntity.CLIENT_GEYSER_PLUME_TICKER.apply((T)SoundEvents.GEYSER_CONTINUOUS_ACTIVE); 
        break;
    } 
    return createTickerHelper(type, BlockEntityTypes.POTENT_SULFUR, PotentSulfurBlockEntity.SERVER_LAUNCH_ENTITY_TICKER);
  }
}
