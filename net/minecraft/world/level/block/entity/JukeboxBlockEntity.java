package net.minecraft.world.level.block.entity;

import com.google.common.annotations.VisibleForTesting;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.ContainerSingleItem;

public class JukeboxBlockEntity extends BlockEntity implements ContainerSingleItem.BlockContainerSingleItem {
  public static final String SONG_ITEM_TAG_ID = "RecordItem";
  
  public static final String TICKS_SINCE_SONG_STARTED_TAG_ID = "ticks_since_song_started";
  
  private ItemStack item = ItemStack.EMPTY;
  
  private final JukeboxSongPlayer jukeboxSongPlayer = new JukeboxSongPlayer(this::onSongChanged, getBlockPos());
  
  public JukeboxBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.JUKEBOX, worldPosition, blockState);
  }
  
  public JukeboxSongPlayer getSongPlayer() {
    return this.jukeboxSongPlayer;
  }
  
  public void onSongChanged() {
    this.level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
    setChanged();
  }
  
  private void notifyItemChangedInJukebox(boolean wasInserted) {
    if (this.level == null || this.level.getBlockState(getBlockPos()) != getBlockState())
      return; 
    this.level.setBlock(getBlockPos(), getBlockState().setValue(JukeboxBlock.HAS_RECORD, Boolean.valueOf(wasInserted)), 2);
    this.level.gameEvent(GameEvent.BLOCK_CHANGE, getBlockPos(), GameEvent.Context.of(getBlockState()));
  }
  
  public void popOutTheItem() {
    if (this.level == null || this.level.isClientSide())
      return; 
    BlockPos pos = getBlockPos();
    ItemStack itemBeforePoppingOut = getTheItem();
    if (itemBeforePoppingOut.isEmpty())
      return; 
    removeTheItem();
    Vec3 itemPos = Vec3.atLowerCornerWithOffset(pos, 0.5D, 1.01D, 0.5D).offsetRandomXZ(this.level.getRandom(), 0.7F);
    ItemStack itemStack = itemBeforePoppingOut.copy();
    ItemEntity entity = new ItemEntity(this.level, itemPos.x(), itemPos.y(), itemPos.z(), itemStack);
    entity.setDefaultPickUpDelay();
    this.level.addFreshEntity(entity);
    onSongChanged();
  }
  
  public static void tick(Level level, BlockPos blockPos, BlockState blockState, JukeboxBlockEntity jukebox) {
    jukebox.jukeboxSongPlayer.tick(level, blockState);
  }
  
  public int getComparatorOutput() {
    return JukeboxSong.fromStack(this.item).map(Holder::value).map(JukeboxSong::comparatorOutput).orElse(Integer.valueOf(0));
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    ItemStack newItem = input.<ItemStack>read("RecordItem", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    if (!this.item.isEmpty() && !ItemStack.isSameItemSameComponents(newItem, this.item))
      this.jukeboxSongPlayer.stop(this.level, getBlockState()); 
    this.item = newItem;
    input.getLong("ticks_since_song_started").ifPresent(ticksSinceSongStarted -> 
        JukeboxSong.fromStack(this.item).ifPresent(song -> this.jukeboxSongPlayer.setSongWithoutPlaying(song, ticksSinceSongStarted.longValue())));
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!getTheItem().isEmpty())
      output.store("RecordItem", ItemStack.CODEC, getTheItem()); 
    if (this.jukeboxSongPlayer.getSong() != null)
      output.putLong("ticks_since_song_started", this.jukeboxSongPlayer.getTicksSinceSongStarted()); 
  }
  
  public ItemStack getTheItem() {
    return this.item;
  }
  
  public ItemStack splitTheItem(int count) {
    ItemStack retrievedItem = this.item;
    setTheItem(ItemStack.EMPTY);
    return retrievedItem;
  }
  
  public void setTheItem(ItemStack itemStack) {
    this.item = itemStack;
    boolean itemWasInserted = !this.item.isEmpty();
    Optional<Holder<JukeboxSong>> maybeSong = JukeboxSong.fromStack(this.item);
    notifyItemChangedInJukebox(itemWasInserted);
    if (itemWasInserted && maybeSong.isPresent()) {
      this.jukeboxSongPlayer.play(this.level, maybeSong.get());
    } else {
      this.jukeboxSongPlayer.stop(this.level, getBlockState());
    } 
  }
  
  public void setRemoved() {
    super.setRemoved();
    this.level.gameEvent(GameEvent.JUKEBOX_STOP_PLAY, getBlockPos(), GameEvent.Context.of(getBlockState()));
    this.level.levelEvent(1011, getBlockPos(), 0);
  }
  
  public int getMaxStackSize() {
    return 1;
  }
  
  public BlockEntity getContainerBlockEntity() {
    return this;
  }
  
  public boolean canPlaceItem(int slot, ItemStack itemStack) {
    return (itemStack.has(DataComponents.JUKEBOX_PLAYABLE) && getItem(slot).isEmpty());
  }
  
  public boolean canTakeItem(Container into, int slot, ItemStack itemStack) {
    return into.hasAnyMatching(ItemStack::isEmpty);
  }
  
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    popOutTheItem();
  }
  
  @VisibleForTesting
  public void setSongItemWithoutPlaying(ItemStack itemStack) {
    this.item = itemStack;
    JukeboxSong.fromStack(itemStack).ifPresent(song -> this.jukeboxSongPlayer.setSongWithoutPlaying(song, 0L));
    this.level.updateNeighborsAt(getBlockPos(), getBlockState().getBlock());
    setChanged();
  }
  
  @VisibleForTesting
  public void tryForcePlaySong() {
    JukeboxSong.fromStack(getTheItem()).ifPresent(song -> this.jukeboxSongPlayer.play(this.level, song));
  }
}
