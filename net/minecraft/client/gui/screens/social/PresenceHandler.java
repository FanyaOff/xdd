package net.minecraft.client.gui.screens.social;

import com.mojang.authlib.yggdrasil.FriendsService;
import com.mojang.authlib.yggdrasil.request.JoinInfoUpdate;
import com.mojang.authlib.yggdrasil.response.PresenceResponse;
import com.mojang.authlib.yggdrasil.response.PresenceStatus;
import com.mojang.authlib.yggdrasil.response.PresenceStatusDto;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PresenceSharing;
import net.minecraft.client.gui.components.toasts.FriendToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.friends.FriendsOverlayScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;

public class PresenceHandler {
  private static final Duration PRESENCE_UPDATE_INTERVAL = Duration.ofSeconds(10L);
  
  private static final Duration MAX_PRESENCE_UPDATE_INTERVAL = Duration.ofSeconds(60L);
  
  private final Set<UUID> invitedPlayersBatch = ConcurrentHashMap.newKeySet();
  
  private final Set<UUID> locallyDismissedInvitePmids = ConcurrentHashMap.newKeySet();
  
  private final Set<UUID> seenInvites = ConcurrentHashMap.newKeySet();
  
  private final Minecraft minecraft;
  
  private final FriendsService friendsService;
  
  private PresenceResponse latestPresence = new PresenceResponse(new ArrayList());
  
  private Instant lastPresencePost = Instant.now();
  
  private boolean updatePresence;
  
  public PresenceHandler(Minecraft minecraft, FriendsService friendsService) {
    this.minecraft = minecraft;
    this.friendsService = friendsService;
    this.updatePresence = true;
  }
  
  private void updatePresence() {
    this.updatePresence = false;
    this.lastPresencePost = Instant.now();
    PresenceStatus presenceStatus = getPresenceStatus();
    JoinInfoUpdate joinInfo = getJoinInfoUpdate(presenceStatus);
    CompletableFuture.runAsync(() -> {
          PresenceResponse newPresence = this.friendsService.presence(presenceStatus.name(), joinInfo);
          this.minecraft.execute(() -> {
                boolean refreshList = (this.latestPresence != newPresence);
                this.latestPresence = newPresence;
                if (refreshList) {
                  Screen patt0$temp = this.minecraft.gui.screen();
                  if (patt0$temp instanceof FriendsOverlayScreen) {
                    FriendsOverlayScreen friendsOverlayScreen = (FriendsOverlayScreen)patt0$temp;
                    friendsOverlayScreen.refreshLists();
                  } 
                } 
                clearStaleDismissedInvites();
                this.latestPresence.presence().forEach(presence -> {
                      PresenceStatusDto.JoinInfo friendJoinInfo = presence.joinInfo();
                      if (friendJoinInfo != null && friendJoinInfo.invited()) {
                        PlayerSkin friendSkin = this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(presence.profileId())).playerSkin();
                        this.minecraft.getPlayerSocialManager().getFriends().stream().filter(playerData -> (playerData.id().equals(presence.profileId()) && !this.seenInvites.contains(playerData.id())))
                          .findAny().ifPresent(playerData -> {
                              this.seenInvites.add(playerData.id());
                              FriendToast.showInviteFromFriend(this.minecraft, playerData.name(), friendSkin);
                            });
                      } 
                    });
              });
        }, Util.backgroundExecutor());
  }
  
  private boolean shouldRefreshPresence() {
    if (!this.minecraft.getPlayerSocialManager().isFriendListEnabled() || this.minecraft.getPlayerSocialManager().getFriends().isEmpty())
      return false; 
    Duration sinceLastPresence = Duration.between(this.lastPresencePost, Instant.now());
    return ((this.updatePresence && sinceLastPresence.compareTo(PRESENCE_UPDATE_INTERVAL) >= 0) || sinceLastPresence.compareTo(MAX_PRESENCE_UPDATE_INTERVAL) >= 0);
  }
  
  public void tick() {
    if (shouldRefreshPresence())
      updatePresence(); 
  }
  
  public void tryUpdatePresence() {
    this.updatePresence = true;
  }
  
  public PresenceResponse getLatestPresence() {
    return this.latestPresence;
  }
  
  public void invitePlayer(UUID id) {
    if (!this.invitedPlayersBatch.add(id))
      return; 
    tryUpdatePresence();
    CompletableFuture.delayedExecutor(1L, TimeUnit.MINUTES, this.minecraft)
      .execute(() -> expireHostInvite(id));
  }
  
  public Set<UUID> getInvitedPlayersBatch() {
    return this.invitedPlayersBatch;
  }
  
  public boolean clearInviteForPmid(UUID pmid) {
    UUID profileId = getProfileIdFromPmid(pmid);
    if (profileId == null || !this.invitedPlayersBatch.remove(profileId))
      return false; 
    tryUpdatePresence();
    return true;
  }
  
  public void clearInvites() {
    this.invitedPlayersBatch.clear();
  }
  
  public void dismissInviteForPmid(UUID pmid) {
    this.locallyDismissedInvitePmids.add(pmid);
    this.seenInvites.remove(this.minecraft.getPlayerSocialManager().getPresenceHandler().getProfileIdFromPmid(pmid));
    tryUpdatePresence();
  }
  
  public boolean hasDismissedInvite(PresenceStatusDto presence) {
    return this.locallyDismissedInvitePmids.contains(presence.pmid());
  }
  
  public boolean isInvitedPmid(UUID pmid) {
    UUID profileId = getProfileIdFromPmid(pmid);
    return (profileId != null && this.invitedPlayersBatch.contains(profileId));
  }
  
  public UUID getProfileIdFromPmid(UUID pmid) {
    for (PresenceStatusDto presence : (Iterable<PresenceStatusDto>)this.latestPresence.presence()) {
      if (pmid.equals(presence.pmid()))
        return presence.profileId(); 
    } 
    return null;
  }
  
  private void clearStaleDismissedInvites() {
    this.locallyDismissedInvitePmids.removeIf(pmid -> this.latestPresence.presence().stream().noneMatch(presence -> (pmid.equals(presence.pmid()) && presence.joinInfo() != null && presence.joinInfo().invited())));
  }
  
  private PresenceStatus getPresenceStatus() {
    IntegratedServer singleplayerServer;
    switch ((PresenceSharing)this.minecraft.options.sharePresence().get()) {
      default:
        throw new MatchException(null, null);
      case NONE:
      
      case LIMITED:
      
      case ALL:
        singleplayerServer = this.minecraft.getSingleplayerServer();
        if (singleplayerServer != null)
          switch (singleplayerServer.getMultiplayerScope()) {
            default:
              throw new MatchException(null, null);
            case OFF:
            case LAN:
            
            case ONLINE:
              break;
          }  
    } 
    return PresenceStatus.ONLINE;
  }
  
  private JoinInfoUpdate getJoinInfoUpdate(PresenceStatus presenceStatus) {
    if (presenceStatus == null)
      return null; 
    switch ((PresenceSharing)this.minecraft.options.sharePresence().get()) {
      default:
        throw new MatchException(null, null);
      case NONE:
      
      case LIMITED:
      
      case ALL:
        switch (presenceStatus) {
          default:
            throw new MatchException(null, null);
          case PLAYING_HOSTED_SERVER:
          
          case ONLINE:
          case PLAYING_OFFLINE:
          case OFFLINE:
          case PLAYING_REALMS:
          case PLAYING_SERVER:
            break;
        } 
        break;
    } 
    return null;
  }
  
  private void expireHostInvite(UUID profileId) {
    if (!this.invitedPlayersBatch.remove(profileId))
      return; 
    tryUpdatePresence();
    this.minecraft.getPlayerSocialManager().getFriends().stream()
      .filter(playerData -> playerData.id().equals(profileId))
      .findAny()
      .ifPresent(friend -> {
          PlayerSkin friendSkin = this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(friend.id())).playerSkin();
          FriendToast.showHostInviteExpired(this.minecraft, friend.name(), friendSkin);
        });
  }
}
