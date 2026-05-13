package net.minecraft.client.gui.screens.social;

import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.ChatLog;
import net.minecraft.client.multiplayer.chat.LoggedChatEvent;
import net.minecraft.client.multiplayer.chat.LoggedChatMessage;

public class SocialInteractionsPlayerList extends ContainerObjectSelectionList<PlayerEntry> {
  private final SocialInteractionsScreen socialInteractionsScreen;
  
  private final List<PlayerEntry> players = Lists.newArrayList();
  
  private String filter;
  
  public SocialInteractionsPlayerList(SocialInteractionsScreen socialInteractionsScreen, Minecraft minecraft, int width, int height, int y, int itemHeight) {
    super(minecraft, width, height, y, itemHeight);
    this.socialInteractionsScreen = socialInteractionsScreen;
  }
  
  protected void extractListBackground(GuiGraphicsExtractor graphics) {}
  
  protected void extractListSeparators(GuiGraphicsExtractor graphics) {}
  
  protected void enableScissor(GuiGraphicsExtractor graphics) {
    graphics.enableScissor(getX(), getY() + 4, getRight(), getBottom());
  }
  
  public void updatePlayerList(Collection<UUID> playersToAdd, double scrollAmount, boolean addOfflineEntries) {
    Map<UUID, PlayerEntry> newEntries = new HashMap<>();
    addOnlinePlayers(playersToAdd, newEntries);
    if (addOfflineEntries)
      addSeenPlayers(newEntries); 
    updatePlayersFromChatLog(newEntries, addOfflineEntries);
    updateFiltersAndScroll(newEntries.values(), scrollAmount);
  }
  
  private void addOnlinePlayers(Collection<UUID> playersToAdd, Map<UUID, PlayerEntry> output) {
    ClientPacketListener connection = this.minecraft.player.connection;
    for (UUID id : playersToAdd) {
      PlayerInfo playerInfo = connection.getPlayerInfo(id);
      if (playerInfo != null) {
        PlayerEntry player = makePlayerEntry(id, playerInfo);
        output.put(id, player);
      } 
    } 
  }
  
  private void addSeenPlayers(Map<UUID, PlayerEntry> newEntries) {
    Map<UUID, PlayerInfo> seenPlayers = this.minecraft.player.connection.getSeenPlayers();
    for (Map.Entry<UUID, PlayerInfo> entry : seenPlayers.entrySet()) {
      newEntries.computeIfAbsent(entry.getKey(), uuid -> {
            PlayerEntry player = makePlayerEntry(uuid, (PlayerInfo)entry.getValue());
            player.setRemoved(true);
            return player;
          });
    } 
  }
  
  private PlayerEntry makePlayerEntry(UUID id, PlayerInfo playerInfo) {
    Objects.requireNonNull(playerInfo);
    return new PlayerEntry(this.minecraft, this.socialInteractionsScreen, id, playerInfo.getProfile().name(), playerInfo::getSkin, playerInfo.hasVerifiableChat());
  }
  
  private void updatePlayersFromChatLog(Map<UUID, PlayerEntry> entries, boolean addOfflineEntries) {
    Map<UUID, GameProfile> gameProfiles = collectProfilesFromChatLog(this.minecraft.getReportingContext().chatLog());
    gameProfiles.forEach((id, gameProfile) -> {
          PlayerEntry entry;
          if (addOfflineEntries) {
            entry = entries.computeIfAbsent(id, uuid -> {
                  PlayerEntry player = new PlayerEntry(this.minecraft, this.socialInteractionsScreen, gameProfile.id(), gameProfile.name(), this.minecraft.getSkinManager().createLookup(gameProfile, true), true);
                  player.setRemoved(true);
                  return player;
                });
          } else {
            entry = (PlayerEntry)entries.get(id);
            if (entry == null)
              return; 
          } 
          entry.setHasRecentMessages(true);
        });
  }
  
  private static Map<UUID, GameProfile> collectProfilesFromChatLog(ChatLog chatLog) {
    Object2ObjectLinkedOpenHashMap<UUID, GameProfile> object2ObjectLinkedOpenHashMap = new Object2ObjectLinkedOpenHashMap();
    for (int id = chatLog.end(); id >= chatLog.start(); id--) {
      LoggedChatEvent event = chatLog.lookup(id);
      if (event instanceof LoggedChatMessage.Player) {
        LoggedChatMessage.Player message = (LoggedChatMessage.Player)event;
        if (message.message().hasSignature())
          object2ObjectLinkedOpenHashMap.put(message.profileId(), message.profile()); 
      } 
    } 
    return (Map<UUID, GameProfile>)object2ObjectLinkedOpenHashMap;
  }
  
  private void sortPlayerEntries() {
    this.players.sort(
        Comparator.comparing(e -> {
            if (this.minecraft.isLocalPlayer(e.getPlayerId()))
              return 0; 
            if (this.minecraft.getReportingContext().hasDraftReportFor(e.getPlayerId()))
              return 1; 
            if (e.getPlayerId().version() == 2)
              return 4; 
            if (e.hasRecentMessages())
              return 2; 
            return 3;
          }).thenComparing(e -> {
            if (!e.getPlayerName().isBlank()) {
              int firstCodepoint = e.getPlayerName().codePointAt(0);
              if (firstCodepoint == 95 || (firstCodepoint >= 97 && firstCodepoint <= 122) || (firstCodepoint >= 65 && firstCodepoint <= 90) || (firstCodepoint >= 48 && firstCodepoint <= 57))
                return 0; 
            } 
            return 1;
          }).thenComparing(PlayerEntry::getPlayerName, String::compareToIgnoreCase));
  }
  
  private void updateFiltersAndScroll(Collection<PlayerEntry> newEntries, double scrollAmount) {
    this.players.clear();
    this.players.addAll(newEntries);
    sortPlayerEntries();
    updateFilteredPlayers();
    replaceEntries(this.players);
    setScrollAmount(scrollAmount);
  }
  
  private void updateFilteredPlayers() {
    if (this.filter != null) {
      this.players.removeIf(p -> !p.getPlayerName().toLowerCase(Locale.ROOT).contains(this.filter));
      replaceEntries(this.players);
    } 
  }
  
  public void setFilter(String filter) {
    this.filter = filter;
  }
  
  public boolean isEmpty() {
    return this.players.isEmpty();
  }
  
  public void addPlayer(PlayerInfo player, SocialInteractionsScreen.Page page) {
    UUID playerId = player.getProfile().id();
    for (PlayerEntry playerEntry : this.players) {
      if (playerEntry.getPlayerId().equals(playerId)) {
        playerEntry.setRemoved(false);
        return;
      } 
    } 
    if ((page == SocialInteractionsScreen.Page.ALL || this.minecraft.getPlayerSocialManager().shouldHideMessageFrom(playerId)) && (
      Strings.isNullOrEmpty(this.filter) || player.getProfile().name().toLowerCase(Locale.ROOT).contains(this.filter))) {
      boolean chatReportable = player.hasVerifiableChat();
      Objects.requireNonNull(player);
      PlayerEntry playerEntry = new PlayerEntry(this.minecraft, this.socialInteractionsScreen, player.getProfile().id(), player.getProfile().name(), player::getSkin, chatReportable);
      addEntry(playerEntry);
      this.players.add(playerEntry);
    } 
  }
  
  public void removePlayer(UUID id) {
    for (PlayerEntry playerEntry : this.players) {
      if (playerEntry.getPlayerId().equals(id)) {
        playerEntry.setRemoved(true);
        return;
      } 
    } 
  }
  
  public void refreshHasDraftReport() {
    this.players.forEach(playerEntry -> playerEntry.refreshHasDraftReport(this.minecraft.getReportingContext()));
  }
}
