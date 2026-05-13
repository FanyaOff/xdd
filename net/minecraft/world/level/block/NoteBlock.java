package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

public class NoteBlock extends Block {
  public static final MapCodec<NoteBlock> CODEC = simpleCodec(NoteBlock::new);
  
  public MapCodec<NoteBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<NoteBlockInstrument> INSTRUMENT = BlockStateProperties.NOTEBLOCK_INSTRUMENT;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final IntegerProperty NOTE = BlockStateProperties.NOTE;
  
  public static final int NOTE_VOLUME = 3;
  
  public NoteBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(INSTRUMENT, NoteBlockInstrument.HARP).setValue(NOTE, Integer.valueOf(0)).setValue(POWERED, Boolean.valueOf(false)));
  }
  
  private BlockState setInstrument(LevelReader level, BlockPos position, BlockState state) {
    NoteBlockInstrument instrumentAbove = level.getBlockState(position.above()).instrument();
    if (instrumentAbove.worksAboveNoteBlock())
      return state.setValue(INSTRUMENT, instrumentAbove); 
    NoteBlockInstrument instrumentBelow = level.getBlockState(position.below()).instrument();
    NoteBlockInstrument newBelow = instrumentBelow.worksAboveNoteBlock() ? NoteBlockInstrument.HARP : instrumentBelow;
    return state.setValue(INSTRUMENT, newBelow);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return setInstrument(context.getLevel(), context.getClickedPos(), defaultBlockState());
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    boolean neighborDirectionSetsInstrument = (directionToNeighbour.getAxis() == Direction.Axis.Y);
    if (neighborDirectionSetsInstrument)
      return setInstrument(level, pos, state); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    boolean signal = level.hasNeighborSignal(pos);
    if (signal != (Boolean)state.getValue(POWERED)) {
      if (signal)
        playNote(null, state, level, pos); 
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(signal)), 3);
    } 
  }
  
  private void playNote(Entity source, BlockState state, Level level, BlockPos pos) {
    if (((NoteBlockInstrument)state.getValue(INSTRUMENT)).worksAboveNoteBlock() || level.getBlockState(pos.above()).isAir()) {
      level.blockEvent(pos, this, 0, 0);
      level.gameEvent(source, GameEvent.NOTE_BLOCK_PLAY, pos);
    } 
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (itemStack.is(ItemTags.NOTE_BLOCK_TOP_INSTRUMENTS) && 
      hitResult.getDirection() == Direction.UP)
      return InteractionResult.PASS; 
    return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!level.isClientSide()) {
      state = state.cycle(NOTE);
      level.setBlock(pos, state, 3);
      playNote(player, state, level, pos);
      player.awardStat(Stats.TUNE_NOTEBLOCK);
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
    if (level.isClientSide())
      return; 
    playNote(player, state, level, pos);
    player.awardStat(Stats.PLAY_NOTEBLOCK);
  }
  
  public static float getPitchFromNote(int twoOctaveRangeNote) {
    return (float)Math.pow(2.0D, (double)(twoOctaveRangeNote - 12) / 12.0D);
  }
  
  protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
    float pitch;
    Holder<SoundEvent> soundEvent;
    NoteBlockInstrument instrument = (NoteBlockInstrument)state.getValue(INSTRUMENT);
    if (instrument.isTunable()) {
      int note = (Integer)state.getValue(NOTE);
      pitch = getPitchFromNote(note);
      level.addParticle(ParticleTypes.NOTE, (double)pos.getX() + 0.5D, (double)pos.getY() + 1.2D, (double)pos.getZ() + 0.5D, (double)note / 24.0D, 0.0D, 0.0D);
    } else {
      pitch = 1.0F;
    } 
    if (instrument.hasCustomSound()) {
      Identifier soundId = getCustomSoundId(level, pos);
      if (soundId == null)
        return false; 
      soundEvent = Holder.direct(SoundEvent.createVariableRangeEvent(soundId));
    } else {
      soundEvent = instrument.getSoundEvent();
    } 
    level.playSeededSound(null, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, soundEvent, SoundSource.RECORDS, 3.0F, pitch, level.getRandom().nextLong());
    return true;
  }
  
  private Identifier getCustomSoundId(Level level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos.above());
    if (blockEntity instanceof SkullBlockEntity) {
      SkullBlockEntity head = (SkullBlockEntity)blockEntity;
      return head.getNoteBlockSound();
    } 
    return null;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(INSTRUMENT, POWERED, NOTE);
  }
}
