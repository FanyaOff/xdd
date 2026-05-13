package net.minecraft.client.gui.screens.friends;

import com.mojang.authlib.yggdrasil.response.PresenceStatus;
import com.mojang.authlib.yggdrasil.response.PresenceStatusDto;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PopupScreen;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.toasts.FriendToast;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.p2p.FriendJoinHandler;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.apache.commons.lang3.function.TriConsumer;

class FriendEntry extends AbstractFriendsEntryContainerWidget {
  private static final WidgetSprites REMOVE_SPRITE = new WidgetSprites(Identifier.withDefaultNamespace("friends/remove"));
  
  private static final WidgetSprites INVITE_SPRITE = new WidgetSprites(Identifier.withDefaultNamespace("friends/multiplayer/invite"));
  
  private static final WidgetSprites JOIN_REQUEST_SPRITE = new WidgetSprites(Identifier.withDefaultNamespace("friends/multiplayer/join_request"));
  
  private static final WidgetSprites ACCEPT_SPRITE = new WidgetSprites(Identifier.withDefaultNamespace("friends/accept"));
  
  private static final WidgetSprites REJECT_SPRITE = new WidgetSprites(Identifier.withDefaultNamespace("friends/reject"));
  
  private static final Component UNFRIEND = Component.translatable("gui.friends.unfriend");
  
  private static final Component INVITE = Component.translatable("gui.friends.multiplayer.invite");
  
  private static final Component ACCEPT_INVITE = Component.translatable("gui.friends.multiplayer.invite_accept");
  
  private static final Component REJECT_INVITE = Component.translatable("gui.friends.multiplayer.invite_reject");
  
  private static final Component JOIN_REQUEST = Component.translatable("gui.friends.multiplayer.join_request");
  
  private static final Component ACCEPT_JOIN_REQUEST = Component.translatable("gui.friends.multiplayer.join_request_accept");
  
  private static final Component REJECT_JOIN_REQUEST = Component.translatable("gui.friends.multiplayer.join_request_reject");
  
  private static final Component CONFIRM_TITLE = Component.translatable("gui.friends.confirm_title");
  
  private static final Component CONFIRM_UNFRIEND = Component.translatable("gui.friends.confirm_unfriend");
  
  private final SpriteIconButton removeButton;
  
  private final StringWidget statusWidget;
  
  private final PresenceStatusDto presence;
  
  private SpriteIconButton leftAction;
  
  private SpriteIconButton rightAction;
  
  public FriendEntry(Minecraft minecraft, FriendsOverlayScreen screen, PlayerSocialManager.PlayerData playerData, PlayerSkin playerSkin, PresenceStatusDto presence, boolean initiallyLoading, Runnable onAction) {
    super(minecraft, screen, 0, 0, screen.getOverlayWidth() - 10, 28, playerData, playerSkin, true);
    this.presence = presence;
    this.statusWidget = new StringWidget(Component.translatable("gui.friends.presence.status." + ((presence == null) ? "offline" : presence.status().toString().toLowerCase(Locale.ROOT))).withColor((presence == null) ? -6250336 : -16711936), minecraft.font);
    addChild(this.statusWidget);
    Button.CreateNarration narration = getSpriteIconNarration(
        Component.translatable("gui.friends.narration.button.unfriend", new Object[] { playerData.name() }));
    this



      
      .removeButton = SpriteIconButton.builder(UNFRIEND, paramButton -> confirmRemoveFriend(onAction), true).size(20, 20).sprite(REMOVE_SPRITE, 13, 11).tooltip(UNFRIEND).narration(narration).build();
    if (initiallyLoading)
      this.removeButton.setLoading(true); 
    addChild(this.removeButton);
    if (presence != null)
      handlePresence(minecraft, playerData, presence); 
  }
  
  private void handlePresence(Minecraft minecraft, PlayerSocialManager.PlayerData playerData, PresenceStatusDto presence) {
    UUID peerPmid = presence.pmid();
    if (minecraft.p2pManager.hasIncomingJoinRequest(peerPmid)) {
      this


        
        .leftAction = SpriteIconButton.builder(ACCEPT_JOIN_REQUEST, paramButton -> acceptJoinRequest(peerPmid), true).size(20, 20).sprite(ACCEPT_SPRITE, 18, 18).withTootip().build();
      addChild(this.leftAction);
      this


        
        .rightAction = SpriteIconButton.builder(REJECT_JOIN_REQUEST, paramButton -> rejectJoinRequest(peerPmid), true).size(20, 20).sprite(REJECT_SPRITE, 18, 18).withTootip().build();
      addChild(this.rightAction);
      return;
    } 
    FriendJoinHandler.OutgoingJoinState outgoingJoinState = minecraft.p2pManager.outgoingJoinState(peerPmid);
    if (outgoingJoinState == FriendJoinHandler.OutgoingJoinState.AWAITING_HOST_ACCEPT) {
      SpriteIconButton pendingJoinButton = SpriteIconButton.builder(JOIN_REQUEST, paramButton -> {
          
          }, true)
        .size(20, 20)
        .sprite(JOIN_REQUEST_SPRITE, 7, 11)
        .tooltip(JOIN_REQUEST)
        .build();
      pendingJoinButton.setLoading(true, Tooltip.create(Component.translatable("gui.friends.button.loading.join_request_pending", new Object[] { playerData.name() })));
      this.rightAction = pendingJoinButton;
      addChild(this.rightAction);
      return;
    } 
    boolean hasJoinInfo = (presence.joinInfo() != null);
    if (hasJoinInfo && outgoingJoinState == FriendJoinHandler.OutgoingJoinState.NONE && 
      presence.joinInfo().invited() && !minecraft.getPlayerSocialManager().getPresenceHandler().hasDismissedInvite(presence)) {
      if (!minecraft.p2pManager.hasOutgoingJoinRequest()) {
        this


          
          .leftAction = SpriteIconButton.builder(ACCEPT_INVITE, paramButton -> acceptInvite(peerPmid), true).size(20, 20).sprite(ACCEPT_SPRITE, 18, 18).withTootip().build();
        addChild(this.leftAction);
      } 
      this


        
        .rightAction = SpriteIconButton.builder(REJECT_INVITE, paramButton -> declineInvite(peerPmid), true).size(20, 20).sprite(REJECT_SPRITE, 18, 18).withTootip().build();
      addChild(this.rightAction);
      return;
    } 
    ClientPacketListener clientConnection = minecraft.getConnection();
    boolean friendInCurrentWorld = (clientConnection != null && clientConnection.getPlayerInfo(playerData.id()) != null);
    boolean hasOutgoingJoinRequest = minecraft.p2pManager.hasOutgoingJoinRequest();
    boolean canRequestJoin = (hasJoinInfo && outgoingJoinState == FriendJoinHandler.OutgoingJoinState.NONE && !friendInCurrentWorld && !hasOutgoingJoinRequest && 


      
      presence.status() == PresenceStatus.PLAYING_HOSTED_SERVER);
    IntegratedServer singleplayerServer = minecraft.getSingleplayerServer();
    boolean canInvite = (presence.status() != PresenceStatus.OFFLINE && singleplayerServer != null && 
      
      singleplayerServer.getMultiplayerScope() == IntegratedServer.MultiplayerScope.ONLINE && !hasOutgoingJoinRequest && 
      
      singleplayerServer.getPlayerList().getPlayersByUUID().entrySet().stream().noneMatch(entry -> ((UUID)entry.getKey()).equals(playerData.id())));
    if (canInvite && canRequestJoin) {
      this



        
        .leftAction = SpriteIconButton.builder(INVITE, paramButton -> invitePlayer(minecraft, playerData.id()), true).size(20, 20).sprite(INVITE_SPRITE, 7, 11).tooltip(INVITE).switchToLoadingAfterPress().build();
      this.leftAction.setLoading(minecraft.getPlayerSocialManager().getPresenceHandler().getInvitedPlayersBatch().contains(playerData.id()));
      addChild(this.leftAction);
      this




        
        .rightAction = SpriteIconButton.builder(JOIN_REQUEST, paramButton -> requestToJoinPlayer(peerPmid, presence.profileId()), true).size(20, 20).sprite(JOIN_REQUEST_SPRITE, 7, 11).tooltip(JOIN_REQUEST).switchToLoadingAfterPress().build();
      addChild(this.rightAction);
    } else if (canRequestJoin) {
      this




        
        .rightAction = SpriteIconButton.builder(JOIN_REQUEST, paramButton -> requestToJoinPlayer(peerPmid, presence.profileId()), true).size(20, 20).sprite(JOIN_REQUEST_SPRITE, 7, 11).tooltip(JOIN_REQUEST).switchToLoadingAfterPress().build();
      addChild(this.rightAction);
    } else if (canInvite) {
      this



        
        .rightAction = SpriteIconButton.builder(INVITE, paramButton -> invitePlayer(minecraft, playerData.id()), true).size(20, 20).sprite(INVITE_SPRITE, 7, 11).tooltip(INVITE).switchToLoadingAfterPress().build();
      this.rightAction.setLoading(minecraft.getPlayerSocialManager().getPresenceHandler().getInvitedPlayersBatch().contains(playerData.id()));
      addChild(this.rightAction);
    } 
  }
  
  private void invitePlayer(Minecraft minecraft, UUID id) {
    minecraft.getPlayerSocialManager().getPresenceHandler().invitePlayer(id);
    showTooltipFor(FriendToast::showFriendInvited, id);
  }
  
  private void requestToJoinPlayer(UUID pmid, UUID profileId) {
    showTooltipFor(FriendToast::showRequestToJoinFriend, profileId);
    this.minecraft.p2pManager.joinPlayer(pmid.toString()).whenCompleteAsync((paramVoid, paramThrowable) -> this.screen.refreshLists(), this.minecraft);
  }
  
  private void showTooltipFor(TriConsumer<Minecraft, String, PlayerSkin> toastData, UUID profileId) {
    Optional<PlayerSocialManager.PlayerData> friendData = this.minecraft.getPlayerSocialManager().getFriends().stream().filter(playerData -> playerData.id().equals(profileId)).findAny();
    friendData.ifPresent(friend -> {
          PlayerSkin friendSkin = this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(friend.id())).playerSkin();
          toastData.accept(this.minecraft, friend.name(), friendSkin);
        });
  }
  
  private void acceptInvite(UUID pmid) {
    this.minecraft.getPlayerSocialManager().getPresenceHandler().dismissInviteForPmid(pmid);
    this.minecraft.p2pManager.joinPlayer(pmid.toString()).whenCompleteAsync((paramVoid, paramThrowable) -> this.screen.refreshLists(), this.minecraft);
  }
  
  private void declineInvite(UUID pmid) {
    this.minecraft.p2pManager.declineInvite(pmid)
      .thenRunAsync(() -> {
          this.minecraft.getPlayerSocialManager().getPresenceHandler().dismissInviteForPmid(pmid);
          this.screen.refreshLists();
        }, this.minecraft).exceptionally(paramThrowable -> null);
  }
  
  private void acceptJoinRequest(UUID pmid) {
    this.minecraft.p2pManager.acceptIncomingJoinRequest(pmid);
    this.screen.refreshLists();
  }
  
  private void rejectJoinRequest(UUID pmid) {
    this.minecraft.p2pManager.rejectIncomingJoinRequest(pmid);
    this.screen.refreshLists();
  }
  
  public int presenceStatusSortOrder() {
    PresenceStatus status = (this.presence == null) ? PresenceStatus.OFFLINE : this.presence.status();
    switch (status) {
      default:
        throw new MatchException(null, null);
      case PLAYING_HOSTED_SERVER:
      
      case PLAYING_SERVER:
      
      case PLAYING_REALMS:
      
      case PLAYING_OFFLINE:
      
      case ONLINE:
      
      case OFFLINE:
        break;
    } 
    return 




      
      5;
  }
  
  void disable() {
    this.removeButton.active = false;
    if (this.leftAction != null)
      this.leftAction.active = false; 
    if (this.rightAction != null)
      this.rightAction.active = false; 
  }
  
  protected Component getEntryNarration() {
    return Component.translatable("gui.friends.narration.entry.friend", new Object[] { this.playerName });
  }
  
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
    int buttonStep = 22;
    int verticalCenter = getY() + (getHeight() - 20) / 2;
    int removeX = getX() + getWidth() - 20 + 2;
    this.removeButton.setPosition(removeX, verticalCenter);
    this.removeButton.extractRenderState(graphics, mouseX, mouseY, a);
    int statusWidgetX = this.playerFaceWidget.getRight() + 4;
    int statusWidth = removeX - statusWidgetX - 2;
    if (this.rightAction != null) {
      this.rightAction.setPosition(removeX - 22, verticalCenter);
      this.rightAction.extractRenderState(graphics, mouseX, mouseY, a);
      statusWidth -= 22;
    } 
    if (this.leftAction != null) {
      this.leftAction.setPosition(removeX - 44, verticalCenter);
      this.leftAction.extractRenderState(graphics, mouseX, mouseY, a);
      statusWidth -= 22;
    } 
    this.statusWidget.setMaxWidth(statusWidth, StringWidget.TextOverflow.SCROLLING);
    this.statusWidget.setPosition(statusWidgetX, this.nameWidget.getBottom() + 2);
    this.statusWidget.extractRenderState(graphics, mouseX, mouseY, a);
  }
  
  private void confirmRemoveFriend(Runnable action) {
    this.minecraft.gui.setScreen(new PopupScreen.Builder(this.screen, CONFIRM_TITLE)
        .addMessage(CONFIRM_UNFRIEND)
        .addButton(CommonComponents.GUI_REMOVE, paramPopupScreen -> {
            this.removeButton.setLoading(true);
            this.screen.startFriendAction();
            action.run();
            this.minecraft.gui.setScreen(this.screen);
          }).addButton(CommonComponents.GUI_CANCEL, paramPopupScreen -> this.minecraft.gui.setScreen(this.screen))
        .build());
  }
}
