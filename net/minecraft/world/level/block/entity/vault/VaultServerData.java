package net.minecraft.world.level.block.entity.vault;

import com.google.common.annotations.VisibleForTesting;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class VaultServerData {
  public static final String TAG_NAME = "server_data";
  
  public static final Codec<VaultServerData> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        UUIDUtil.CODEC_LINKED_SET.lenientOptionalFieldOf("rewarded_players", Set.of()).forGetter(vault -> vault.rewardedPlayers), (App)
        Codec.LONG.lenientOptionalFieldOf("state_updating_resumes_at", Long.valueOf(0L)).forGetter(vault -> vault.stateUpdatingResumesAt), (App)
        ItemStack.CODEC.listOf().lenientOptionalFieldOf("items_to_eject", List.of()).forGetter(vault -> vault.itemsToEject), (App)
        Codec.INT.lenientOptionalFieldOf("total_ejections_needed", Integer.valueOf(0)).forGetter(vault -> vault.totalEjectionsNeeded))
      .apply((Applicative)i, VaultServerData::new));
  
  private static final int MAX_REWARD_PLAYERS = 128;
  
  private final Set<UUID> rewardedPlayers = new ObjectLinkedOpenHashSet();
  
  private long stateUpdatingResumesAt;
  
  private final List<ItemStack> itemsToEject = new ObjectArrayList();
  
  private long lastInsertFailTimestamp;
  
  private int totalEjectionsNeeded;
  
  boolean isDirty;
  
  public VaultServerData(Set<UUID> rewardedPlayers, long stateUpdatingResumesAt, List<ItemStack> itemsToEject, int totalEjectionsNeeded) {
    this.rewardedPlayers.addAll(rewardedPlayers);
    this.stateUpdatingResumesAt = stateUpdatingResumesAt;
    this.itemsToEject.addAll(itemsToEject);
    this.totalEjectionsNeeded = totalEjectionsNeeded;
  }
  
  void setLastInsertFailTimestamp(long lastInsertFailTimestamp) {
    this.lastInsertFailTimestamp = lastInsertFailTimestamp;
  }
  
  long getLastInsertFailTimestamp() {
    return this.lastInsertFailTimestamp;
  }
  
  Set<UUID> getRewardedPlayers() {
    return this.rewardedPlayers;
  }
  
  boolean hasRewardedPlayer(Player player) {
    return this.rewardedPlayers.contains(player.getUUID());
  }
  
  @VisibleForTesting
  public void addToRewardedPlayers(Player player) {
    this.rewardedPlayers.add(player.getUUID());
    if (this.rewardedPlayers.size() > 128) {
      Iterator<UUID> iterator = this.rewardedPlayers.iterator();
      if (iterator.hasNext()) {
        iterator.next();
        iterator.remove();
      } 
    } 
    markChanged();
  }
  
  long stateUpdatingResumesAt() {
    return this.stateUpdatingResumesAt;
  }
  
  void pauseStateUpdatingUntil(long stateUpdatingResumesAt) {
    this.stateUpdatingResumesAt = stateUpdatingResumesAt;
    markChanged();
  }
  
  List<ItemStack> getItemsToEject() {
    return this.itemsToEject;
  }
  
  void markEjectionFinished() {
    this.totalEjectionsNeeded = 0;
    markChanged();
  }
  
  void setItemsToEject(List<ItemStack> newItemsToEject) {
    this.itemsToEject.clear();
    this.itemsToEject.addAll(newItemsToEject);
    this.totalEjectionsNeeded = this.itemsToEject.size();
    markChanged();
  }
  
  ItemStack getNextItemToEject() {
    if (this.itemsToEject.isEmpty())
      return ItemStack.EMPTY; 
    return Objects.<ItemStack>requireNonNullElse(this.itemsToEject.get(this.itemsToEject.size() - 1), ItemStack.EMPTY);
  }
  
  ItemStack popNextItemToEject() {
    if (this.itemsToEject.isEmpty())
      return ItemStack.EMPTY; 
    markChanged();
    return Objects.<ItemStack>requireNonNullElse((ItemStack)this.itemsToEject.remove(this.itemsToEject.size() - 1), ItemStack.EMPTY);
  }
  
  void set(VaultServerData from) {
    this.stateUpdatingResumesAt = from.stateUpdatingResumesAt();
    this.itemsToEject.clear();
    this.itemsToEject.addAll(from.itemsToEject);
    this.rewardedPlayers.clear();
    this.rewardedPlayers.addAll(from.rewardedPlayers);
  }
  
  private void markChanged() {
    this.isDirty = true;
  }
  
  public float ejectionProgress() {
    if (this.totalEjectionsNeeded == 1)
      return 1.0F; 
    return 1.0F - Mth.inverseLerp((float)getItemsToEject().size(), 1.0F, (float)this.totalEjectionsNeeded);
  }
  
  public VaultServerData() {}
}
