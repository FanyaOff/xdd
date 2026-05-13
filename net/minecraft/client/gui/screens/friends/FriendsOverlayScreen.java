package net.minecraft.client.gui.screens.friends;

import com.mojang.authlib.yggdrasil.FriendsService;
import com.mojang.authlib.yggdrasil.response.PresenceResponse;
import com.mojang.authlib.yggdrasil.response.PresenceStatusDto;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LoadingDotsWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.P2PConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.slf4j.Logger;

public class FriendsOverlayScreen extends Screen {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Component TITLE = Component.translatable("gui.friends.open");
  
  private static final Identifier BACKGROUND_SPRITE = Identifier.withDefaultNamespace("friends/background");
  
  private static final Component LOADING_FRIENDS = Component.translatable("gui.friends.loading_friends");
  
  private static final Component LOADING_REQUESTS = Component.translatable("gui.friends.loading_requests");
  
  private static final Component ERROR_UPGRADE_NEEDED = Component.translatable("gui.friends.error.upgrade_needed");
  
  private static final Component ERROR_CONNECTION_ISSUE = Component.translatable("gui.friends.error.connection_issue");
  
  private static final Component ERROR_TEMPORARY_UNAVAILABLE = Component.translatable("gui.friends.error.temporary_unavailable");
  
  private static final Component ERROR_USER_MAY_LACK_ACTIVE_PROFILE = Component.translatable("gui.friends.error.user_may_lack_active_profile");
  
  private static final Component ERROR_GENERIC = Component.translatable("gui.friends.error.generic");
  
  private static final Component ERROR_TOAST_GENERIC = Component.translatable("gui.friends.toast.generic_error");
  
  private static final int BG_BORDER_WIDTH = 8;
  
  private static final int OVERLAY_WIDTH = 180;
  
  public static final int TAB_BUTTON_WIDTH = 90;
  
  private static final int TAB_BUTTON_HEIGHT = 20;
  
  private final Screen backgroundScreen;
  
  private FriendsTab friendsTab;
  
  private PendingTab pendingTab;
  
  private TabNavigationBar tabNavigationBar;
  
  private LinearLayout layout;
  
  private LinearLayout contentLayout;
  
  private FriendsOverlayTabButton pendingTabButton;
  
  private final TabManager tabManager;
  
  private final Runnable friendListUpdateListener = this::onFriendListUpdate;
  
  private final Set<UUID> pendingFriendRemovals = new HashSet<>();
  
  private final Runnable p2pJoinStateListener = this::onP2PJoinStateChanged;
  
  private boolean openingP2PConnectScreen;
  
  public FriendsOverlayScreen(Screen backgroundScreen) {
    super(TITLE);
    this.backgroundScreen = backgroundScreen;
    FriendsOverlayScreen friendsOverlayScreen = this;
    friendsOverlayScreen = this;
    this.tabManager = new TabManager(x$0 -> rec$.addRenderableWidget(x$0), x$0 -> rec$.removeWidget(x$0), this::selectTab, this::deselectTab);
  }
  
  public void added() {
    super.added();
    if (this.backgroundScreen != null)
      this.backgroundScreen.clearFocus(); 
    this.minecraft.getPlayerSocialManager().addFriendListUpdateListener(this.friendListUpdateListener);
    this.minecraft.p2pManager.addJoinStateListener(this.p2pJoinStateListener);
  }
  
  public void removed() {
    this.minecraft.p2pManager.removeJoinStateListener(this.p2pJoinStateListener);
    this.minecraft.getPlayerSocialManager().removeFriendListUpdateListener(this.friendListUpdateListener);
    super.removed();
  }
  
  private void onFriendListUpdate() {
    if (this.minecraft.gui.screen() != this || tryOpenP2PConnectScreenForAcceptedJoin())
      return; 
    refreshLists();
  }
  
  private void onP2PJoinStateChanged() {
    if (this.minecraft.gui.screen() != this || tryOpenP2PConnectScreenForAcceptedJoin())
      return; 
    refreshLists();
  }
  
  private boolean tryOpenP2PConnectScreenForAcceptedJoin() {
    if (this.openingP2PConnectScreen)
      return true; 
    UUID connectingPmid = this.minecraft.p2pManager.connectingOutgoingJoinPmid();
    if (connectingPmid == null)
      return false; 
    this.openingP2PConnectScreen = true;
    P2PConnectScreen.startConnecting(this, this.minecraft, connectingPmid);
    return true;
  }
  
  protected void init() {
    if (this.backgroundScreen != null)
      this.backgroundScreen.init(this.width, this.height); 
    this.layout = LinearLayout.vertical();
    int scrollableMaxHeight = this.height - 80;
    this.friendsTab = new FriendsTab(this.minecraft, new LoadingDotsWidget(this.font, LOADING_FRIENDS), this, 180, scrollableMaxHeight);
    this.pendingTab = new PendingTab(this.minecraft, new LoadingDotsWidget(this.font, LOADING_REQUESTS), this, 180, scrollableMaxHeight);
    this.pendingTabButton = new FriendsOverlayTabButton(this.tabManager, this.pendingTab, 90, 20);
    this

      
      .tabNavigationBar = TabNavigationBar.builder(this.tabManager, 0, 0, 180, 20).addTab(new FriendsOverlayTabButton(this.tabManager, this.friendsTab, 90, 20), this.friendsTab).addTab(this.pendingTabButton, this.pendingTab).build();
    addRenderableWidget(this.tabNavigationBar);
    this.contentLayout = this.layout.<LinearLayout>addChild(LinearLayout.vertical());
    this.tabManager.setCurrentTab(this.friendsTab, false, false);
    FriendsOverlayScreen friendsOverlayScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  public int getOverlayWidth() {
    return 180;
  }
  
  protected void repositionElements() {
    if (this.backgroundScreen != null)
      this.backgroundScreen.resize(this.width, this.height); 
    this.friendsTab.setHeight(this.height - 80);
    this.pendingTab.setHeight(this.height - 80);
    this.layout.arrangeElements();
    FrameLayout.alignInRectangle(this.layout, getRectangle(), 0.5F, 0.5F);
    this.tabNavigationBar.setPosition(this.layout.getX(), this.layout.getY() - 20 - 7);
    this.tabNavigationBar.arrangeElements(this.width);
    refreshLists();
  }
  
  public void tick() {
    super.tick();
    this.minecraft.getPlayerSocialManager().getPresenceHandler().tryUpdatePresence();
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (this.backgroundScreen != null) {
      this.backgroundScreen.extractBackground(graphics, mouseX, mouseY, a);
      graphics.nextStratum();
      this.backgroundScreen.extractRenderState(graphics, -1, -1, a);
      graphics.nextStratum();
      extractBlurredBackground(graphics);
    } else {
      super.extractBackground(graphics, mouseX, mouseY, a);
    } 
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND_SPRITE, this.layout.getX() - 8, this.layout.getY() - 8, this.layout.getWidth() + 16, this.layout.getHeight() + 16 + 1);
  }
  
  private void selectTab(Tab tab) {
    if (this.contentLayout != null) {
      this.contentLayout.addChild(tab.getLayout());
      repositionElements();
    } 
  }
  
  private void deselectTab(Tab tab) {
    if (this.contentLayout != null)
      this.contentLayout.removeChildren(); 
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    int panelLeft = this.layout.getX() - 8;
    int panelRight = this.layout.getX() + this.layout.getWidth() + 8;
    int panelTop = this.tabNavigationBar.getY();
    int panelBottom = this.layout.getY() + this.layout.getHeight() + 16;
    if (event.x() < (double)panelLeft || event.x() > (double)panelRight || event.y() < (double)panelTop || event.y() > (double)panelBottom) {
      this.minecraft.gui.setScreen(this.backgroundScreen);
      return true;
    } 
    return super.mouseClicked(event, doubleClick);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.minecraft.options.keyFriends.matches(event)) {
      GuiEventListener guiEventListener = getFocused();
      if (guiEventListener instanceof AddFriendWidget) {
        AddFriendWidget addFriendWidget = (AddFriendWidget)guiEventListener;
        if (!addFriendWidget.getEditBox().isFocused()) {
          onClose();
          return true;
        } 
      } else {
        onClose();
        return true;
      } 
    } 
    return super.keyPressed(event);
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.backgroundScreen);
  }
  
  public void refreshLists() {
    PlayerSocialManager playerSocialManager = this.minecraft.getPlayerSocialManager();
    RemoteFriendListUpdateHandler.State state = playerSocialManager.getFriendListState();
    switch (state) {
      case LOADING:
        this.friendsTab.showLoading();
        this.pendingTab.showLoading();
        break;
      case UPGRADE_NEEDED:
        showError(ERROR_UPGRADE_NEEDED);
        break;
      case CONNECTION_ISSUE:
        showError(ERROR_CONNECTION_ISSUE);
        break;
      case TEMPORARY_UNAVAILABLE:
        showError(ERROR_TEMPORARY_UNAVAILABLE);
        break;
      case USER_MAY_LACK_ACTIVE_PROFILE:
        showError(ERROR_USER_MAY_LACK_ACTIVE_PROFILE);
        break;
      case GENERIC_ERROR:
        showError(ERROR_GENERIC);
        break;
      case SUCCESS:
        populateLists(playerSocialManager);
        break;
    } 
    if (this.layout != null) {
      this.layout.arrangeElements();
      FrameLayout.alignInRectangle(this.layout, getRectangle(), 0.5F, 0.5F);
    } 
  }
  
  private void showError(Component message) {
    this.friendsTab.showError(message);
    this.pendingTab.showError(message);
  }
  
  private void populateLists(PlayerSocialManager playerSocialManager) {
    List<PlayerSocialManager.PlayerData> friends = playerSocialManager.getFriends();
    List<PlayerSocialManager.PlayerData> incomingRequests = playerSocialManager.getIncomingRequests();
    List<PlayerSocialManager.PlayerData> outgoingRequests = playerSocialManager.getOutgoingRequests();
    PresenceResponse latestPresence = this.minecraft.getPlayerSocialManager().getPresenceHandler().getLatestPresence();
    if (friends.isEmpty()) {
      this.friendsTab.showEmpty();
    } else {
      List<FriendEntry> entries = new ArrayList<>(friends.size());
      for (PlayerSocialManager.PlayerData friend : friends) {
        PresenceStatusDto presence = null;
        for (PresenceStatusDto presenceStatusDto : (Iterable<PresenceStatusDto>)latestPresence.presence()) {
          if (presenceStatusDto.profileId().equals(friend.id())) {
            presence = presenceStatusDto;
            break;
          } 
        } 
        PlayerSkin playerSkin = this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(friend.id())).playerSkin();
        UUID friendId = friend.id();
        boolean removalPending = this.pendingFriendRemovals.contains(friendId);
        entries.add(new FriendEntry(this.minecraft, this, friend, playerSkin, presence, removalPending, () -> {
                this.pendingFriendRemovals.add(friendId);
                this.minecraft.getPlayerSocialManager().removeFriend(friendId)
                  .whenCompleteAsync((paramResultCode, paramThrowable) -> this.pendingFriendRemovals.remove(friendId), this.minecraft)
                  .thenAcceptAsync(paramResultCode -> refreshLists(), this.minecraft)
                  .exceptionally(this::onActionFailed);
              }));
      } 
      entries.sort(Comparator.comparingInt(FriendEntry::presenceStatusSortOrder));
      this.friendsTab.updateEntries(entries);
    } 
    int incomingRequestsCount = incomingRequests.size();
    if (this.pendingTabButton != null)
      this.pendingTabButton.setMessage(Component.translatable("gui.friends.requests_count", new Object[] { incomingRequestsCount })); 
    int totalRequestsCount = incomingRequestsCount + outgoingRequests.size();
    if (totalRequestsCount == 0) {
      this.pendingTab.showEmpty();
      return;
    } 
    List<IncomingEntry> incomingEntries = new ArrayList<>(incomingRequests.size());
    if (!incomingRequests.isEmpty())
      for (PlayerSocialManager.PlayerData incomingRequest : incomingRequests) {
        PlayerSkin incomingSkin = this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(incomingRequest.id())).playerSkin();
        incomingEntries.add(new IncomingEntry(this.minecraft, this, incomingRequest, incomingSkin, () -> this.minecraft.getPlayerSocialManager().acceptIncomingFriendRequest(incomingRequest.id())
              .thenAcceptAsync(paramResultCode -> refreshLists(), this.minecraft)
              .exceptionally(this::onActionFailed), () -> this.minecraft.getPlayerSocialManager().declineIncomingFriendRequest(incomingRequest.id())
              .thenRunAsync(this::refreshLists, this.minecraft)
              .exceptionally(this::onActionFailed)));
      }  
    List<OutgoingEntry> outgoingEntries = new ArrayList<>(outgoingRequests.size());
    if (!outgoingRequests.isEmpty())
      for (PlayerSocialManager.PlayerData outgoingRequest : outgoingRequests)
        outgoingEntries.add(new OutgoingEntry(this.minecraft, this, outgoingRequest, this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(outgoingRequest.id())).playerSkin(), () -> 
              this.minecraft.getPlayerSocialManager().revokeOutgoingFriendRequest(outgoingRequest.id())
              .thenRunAsync(this::refreshLists, this.minecraft)
              .exceptionally(this::onActionFailed)));  
    this.pendingTab.updateEntries(incomingEntries, outgoingEntries);
    if (this.layout != null) {
      this.layout.arrangeElements();
      FrameLayout.alignInRectangle(this.layout, getRectangle(), 0.5F, 0.5F);
    } 
  }
  
  void startFriendAction() {
    this.friendsTab.disable();
    this.pendingTab.disable();
  }
  
  private Void onActionFailed(Throwable ex) {
    LOGGER.error("Friend action failed", ex);
    this.minecraft.execute(() -> {
          SystemToast.addOrUpdate(
              this.minecraft.gui.toastManager(), SystemToast.SystemToastId.FRIEND_SYSTEM_NOTIFICATION, ERROR_TOAST_GENERIC, null);
          refreshLists();
        });
    return null;
  }
}
