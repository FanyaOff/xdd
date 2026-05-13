package com.mojang.realmsclient;

import com.google.common.collect.Lists;
import com.google.common.util.concurrent.RateLimiter;
import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.client.Ping;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.dto.PingResult;
import com.mojang.realmsclient.dto.RealmsNews;
import com.mojang.realmsclient.dto.RealmsNotification;
import com.mojang.realmsclient.dto.RealmsServer;
import com.mojang.realmsclient.dto.RealmsServerPlayerLists;
import com.mojang.realmsclient.dto.RegionPingResult;
import com.mojang.realmsclient.exception.RealmsServiceException;
import com.mojang.realmsclient.gui.RealmsDataFetcher;
import com.mojang.realmsclient.gui.RealmsServerList;
import com.mojang.realmsclient.gui.screens.AddRealmPopupScreen;
import com.mojang.realmsclient.gui.screens.RealmsCreateRealmScreen;
import com.mojang.realmsclient.gui.screens.RealmsGenericErrorScreen;
import com.mojang.realmsclient.gui.screens.RealmsLongRunningMcoTaskScreen;
import com.mojang.realmsclient.gui.screens.RealmsPendingInvitesScreen;
import com.mojang.realmsclient.gui.screens.RealmsPopups;
import com.mojang.realmsclient.gui.screens.configuration.RealmsConfigureWorldScreen;
import com.mojang.realmsclient.gui.task.DataFetcher;
import com.mojang.realmsclient.util.RealmsPersistence;
import com.mojang.realmsclient.util.RealmsUtil;
import com.mojang.realmsclient.util.task.GetServerDetailsTask;
import com.mojang.realmsclient.util.task.LongRunningTask;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.LoadingDotsWidget;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.PopupScreen;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientActivePlayersTooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.realms.RealmsScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.CommonLinks;
import net.minecraft.util.Util;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.GameType;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;

public class RealmsMainScreen extends RealmsScreen {
  private static final Identifier INFO_SPRITE = Identifier.withDefaultNamespace("icon/info");
  
  private static final Identifier NEW_REALM_SPRITE = Identifier.withDefaultNamespace("icon/new_realm");
  
  private static final Identifier EXPIRED_SPRITE = Identifier.withDefaultNamespace("realm_status/expired");
  
  private static final Identifier EXPIRES_SOON_SPRITE = Identifier.withDefaultNamespace("realm_status/expires_soon");
  
  private static final Identifier OPEN_SPRITE = Identifier.withDefaultNamespace("realm_status/open");
  
  private static final Identifier CLOSED_SPRITE = Identifier.withDefaultNamespace("realm_status/closed");
  
  private static final Identifier INVITE_SPRITE = Identifier.withDefaultNamespace("icon/invite");
  
  private static final Identifier NEWS_SPRITE = Identifier.withDefaultNamespace("icon/news");
  
  public static final Identifier HARDCORE_MODE_SPRITE = Identifier.withDefaultNamespace("hud/heart/hardcore_full");
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Identifier NO_REALMS_LOCATION = Identifier.withDefaultNamespace("textures/gui/realms/no_realms.png");
  
  private static final Component TITLE = Component.translatable("menu.online");
  
  private static final Component LOADING_TEXT = Component.translatable("mco.selectServer.loading");
  
  private static final Component SERVER_UNITIALIZED_TEXT = Component.translatable("mco.selectServer.uninitialized");
  
  private static final Component SUBSCRIPTION_EXPIRED_TEXT = Component.translatable("mco.selectServer.expiredList");
  
  private static final Component SUBSCRIPTION_RENEW_TEXT = Component.translatable("mco.selectServer.expiredRenew");
  
  private static final Component TRIAL_EXPIRED_TEXT = Component.translatable("mco.selectServer.expiredTrial");
  
  private static final Component PLAY_TEXT = Component.translatable("mco.selectServer.play");
  
  private static final Component LEAVE_SERVER_TEXT = Component.translatable("mco.selectServer.leave");
  
  private static final Component CONFIGURE_SERVER_TEXT = Component.translatable("mco.selectServer.configure");
  
  private static final Component SERVER_EXPIRED_TOOLTIP = Component.translatable("mco.selectServer.expired");
  
  private static final Component SERVER_EXPIRES_SOON_TOOLTIP = Component.translatable("mco.selectServer.expires.soon");
  
  private static final Component SERVER_EXPIRES_IN_DAY_TOOLTIP = Component.translatable("mco.selectServer.expires.day");
  
  private static final Component SERVER_OPEN_TOOLTIP = Component.translatable("mco.selectServer.open");
  
  private static final Component SERVER_CLOSED_TOOLTIP = Component.translatable("mco.selectServer.closed");
  
  private static final Component UNITIALIZED_WORLD_NARRATION = Component.translatable("gui.narrate.button", new Object[] { SERVER_UNITIALIZED_TEXT });
  
  private static final Component NO_REALMS_TEXT = Component.translatable("mco.selectServer.noRealms");
  
  private static final Component NO_PENDING_INVITES = Component.translatable("mco.invites.nopending");
  
  private static final Component PENDING_INVITES = Component.translatable("mco.invites.pending");
  
  private static final Component INCOMPATIBLE_POPUP_TITLE = Component.translatable("mco.compatibility.incompatible.popup.title");
  
  private static final Component INCOMPATIBLE_RELEASE_TYPE_POPUP_MESSAGE = Component.translatable("mco.compatibility.incompatible.releaseType.popup.message");
  
  private static final int BUTTON_WIDTH = 100;
  
  private static final int BUTTON_COLUMNS = 3;
  
  private static final int BUTTON_SPACING = 4;
  
  private static final int CONTENT_WIDTH = 308;
  
  private static final int LOGO_PADDING = 5;
  
  private static final int HEADER_HEIGHT = 44;
  
  private static final int FOOTER_PADDING = 11;
  
  private static final int NEW_REALM_SPRITE_WIDTH = 40;
  
  private static final int NEW_REALM_SPRITE_HEIGHT = 20;
  
  private static final boolean SNAPSHOT = !SharedConstants.getCurrentVersion().stable();
  
  private static boolean snapshotToggle = SNAPSHOT;
  
  private final CompletableFuture<RealmsAvailability.Result> availability = RealmsAvailability.get();
  
  private DataFetcher.Subscription dataSubscription;
  
  private final Set<UUID> handledSeenNotifications = new HashSet<>();
  
  private static boolean regionsPinged;
  
  private final RateLimiter inviteNarrationLimiter;
  
  private final Screen lastScreen;
  
  private Button playButton;
  
  private Button backButton;
  
  private Button renewButton;
  
  private Button configureButton;
  
  private Button leaveButton;
  
  private RealmSelectionList realmSelectionList;
  
  private RealmsServerList serverList;
  
  private List<RealmsServer> availableSnapshotServers = List.of();
  
  private RealmsServerPlayerLists onlinePlayersPerRealm = new RealmsServerPlayerLists(Map.of());
  
  private volatile boolean trialsAvailable;
  
  private volatile String newsLink;
  
  private final List<RealmsNotification> notifications = new ArrayList<>();
  
  private Button addRealmButton;
  
  private NotificationButton pendingInvitesButton;
  
  private NotificationButton newsButton;
  
  private LayoutState activeLayoutState;
  
  private HeaderAndFooterLayout layout;
  
  public RealmsMainScreen(Screen lastScreen) {
    super(TITLE);
    this.lastScreen = lastScreen;
    this.inviteNarrationLimiter = RateLimiter.create(0.01666666753590107D);
  }
  
  public void init() {
    this.serverList = new RealmsServerList(this.minecraft);
    this.realmSelectionList = new RealmSelectionList();
    Component invitesTitle = Component.translatable("mco.invites.title");
    this.pendingInvitesButton = new NotificationButton(invitesTitle, INVITE_SPRITE, paramButton -> this.minecraft.gui.setScreen(new RealmsPendingInvitesScreen(this, invitesTitle)), null);
    Component newsTitle = Component.translatable("mco.news");
    this.newsButton = new NotificationButton(newsTitle, NEWS_SPRITE, b -> {
          String newsLink = this.newsLink;
          if (newsLink == null)
            return; 
          ConfirmLinkScreen.confirmLinkNow(this, newsLink);
          if (this.newsButton.notificationCount() != 0) {
            RealmsPersistence.RealmsPersistenceData data = RealmsPersistence.readFile();
            data.hasUnreadNews = false;
            RealmsPersistence.writeFile(data);
            this.newsButton.setNotificationCount(0);
          } 
        }, newsTitle);
    this.playButton = Button.builder(PLAY_TEXT, button -> play(getSelectedServer(), this)).width(100).build();
    this.configureButton = Button.builder(CONFIGURE_SERVER_TEXT, button -> configureClicked(getSelectedServer())).width(100).build();
    this.renewButton = Button.builder(SUBSCRIPTION_RENEW_TEXT, button -> onRenew(getSelectedServer())).width(100).build();
    this.leaveButton = Button.builder(LEAVE_SERVER_TEXT, button -> leaveClicked(getSelectedServer())).width(100).build();
    this.addRealmButton = Button.builder(Component.translatable("mco.selectServer.purchase"), button -> openTrialAvailablePopup()).size(100, 20).build();
    this.backButton = Button.builder(CommonComponents.GUI_BACK, button -> onClose()).width(100).build();
    if (RealmsClient.ENVIRONMENT == RealmsClient.Environment.STAGE)
      addRenderableWidget(CycleButton.booleanBuilder(Component.literal("Snapshot"), Component.literal("Release"), snapshotToggle).create(5, 5, 100, 20, Component.literal("Realm"), (button, value) -> {
              snapshotToggle = value;
              this.availableSnapshotServers = List.of();
              debugRefreshDataFetchers();
            })); 
    updateLayout(LayoutState.LOADING);
    updateButtonStates();
    this.availability.thenAcceptAsync(result -> {
          Screen errorScreen = result.createErrorScreen(this.lastScreen);
          if (errorScreen == null) {
            this.dataSubscription = initDataFetcher(this.minecraft.realmsDataFetcher());
          } else {
            this.minecraft.gui.setScreen(errorScreen);
          } 
        }, this.screenExecutor);
  }
  
  public static boolean isSnapshot() {
    return (SNAPSHOT && snapshotToggle);
  }
  
  protected void repositionElements() {
    if (this.layout != null) {
      this.realmSelectionList.updateSize(this.width, this.layout);
      this.layout.arrangeElements();
    } 
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  private void updateLayout() {
    if (this.serverList.isEmpty() && this.availableSnapshotServers.isEmpty() && this.notifications.isEmpty()) {
      updateLayout(LayoutState.NO_REALMS);
    } else {
      updateLayout(LayoutState.LIST);
    } 
  }
  
  private void updateLayout(LayoutState state) {
    if (this.activeLayoutState == state)
      return; 
    if (this.layout != null) {
      RealmsMainScreen realmsMainScreen1 = this;
      this.layout.visitWidgets(x$0 -> rec$.removeWidget(x$0));
    } 
    this.layout = createLayout(state);
    this.activeLayoutState = state;
    RealmsMainScreen realmsMainScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  private HeaderAndFooterLayout createLayout(LayoutState state) {
    HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    layout.setHeaderHeight(44);
    layout.addToHeader(createHeader());
    Layout footer = createFooter(state);
    footer.arrangeElements();
    layout.setFooterHeight(footer.getHeight() + 22);
    layout.addToFooter(footer);
    switch (state.ordinal()) {
      case 0:
        layout.addToContents(new LoadingDotsWidget(this.font, LOADING_TEXT));
        break;
      case 1:
        layout.addToContents(createNoRealmsContent());
        break;
      case 2:
        layout.addToContents(this.realmSelectionList);
        break;
    } 
    return layout;
  }
  
  private Layout createHeader() {
    int sideCellWidth = 90;
    LinearLayout buttons = LinearLayout.horizontal().spacing(4);
    buttons.defaultCellSetting().alignVerticallyMiddle();
    buttons.addChild(this.pendingInvitesButton);
    buttons.addChild(this.newsButton);
    LinearLayout header = LinearLayout.horizontal();
    header.defaultCellSetting().alignVerticallyMiddle();
    header.addChild(SpacerElement.width(90));
    header.addChild(realmsLogo(), LayoutSettings::alignHorizontallyCenter);
    header.<FrameLayout>addChild(new FrameLayout(90, 44)).addChild(buttons, LayoutSettings::alignHorizontallyRight);
    return header;
  }
  
  private Layout createFooter(LayoutState state) {
    GridLayout footer = new GridLayout().spacing(4);
    GridLayout.RowHelper helper = footer.createRowHelper(3);
    if (state == LayoutState.LIST) {
      helper.addChild(this.playButton);
      helper.addChild(this.configureButton);
      helper.addChild(this.renewButton);
      helper.addChild(this.leaveButton);
    } 
    helper.addChild(this.addRealmButton);
    helper.addChild(this.backButton);
    return footer;
  }
  
  private LinearLayout createNoRealmsContent() {
    LinearLayout content = LinearLayout.vertical().spacing(8);
    content.defaultCellSetting().alignHorizontallyCenter();
    content.addChild(ImageWidget.texture(130, 64, NO_REALMS_LOCATION, 130, 64));
    content.addChild(FocusableTextWidget.builder(NO_REALMS_TEXT, this.font).maxWidth(308).alwaysShowBorder(false).backgroundFill(FocusableTextWidget.BackgroundFill.ON_FOCUS).build());
    return content;
  }
  
  private void updateButtonStates() {
    RealmsServer server = getSelectedServer();
    boolean serverSelected = (server != null);
    this.addRealmButton.active = (this.activeLayoutState != LayoutState.LOADING);
    this.playButton.active = (serverSelected && server.shouldPlayButtonBeActive());
    if (!this.playButton.active && serverSelected && server.state == RealmsServer.State.CLOSED)
      this.playButton.setTooltip(Tooltip.create(RealmsServer.WORLD_CLOSED_COMPONENT)); 
    this.renewButton.active = (serverSelected && shouldRenewButtonBeActive(server));
    this.leaveButton.active = (serverSelected && shouldLeaveButtonBeActive(server));
    this.configureButton.active = (serverSelected && shouldConfigureButtonBeActive(server));
  }
  
  private boolean shouldRenewButtonBeActive(RealmsServer server) {
    return (server.expired && isSelfOwnedServer(server));
  }
  
  private boolean shouldConfigureButtonBeActive(RealmsServer server) {
    return (isSelfOwnedServer(server) && server.state != RealmsServer.State.UNINITIALIZED);
  }
  
  private boolean shouldLeaveButtonBeActive(RealmsServer server) {
    return !isSelfOwnedServer(server);
  }
  
  public void tick() {
    super.tick();
    if (this.dataSubscription != null)
      this.dataSubscription.tick(); 
  }
  
  public static void refreshPendingInvites() {
    (Minecraft.getInstance().realmsDataFetcher()).pendingInvitesTask.reset();
  }
  
  public static void refreshServerList() {
    (Minecraft.getInstance().realmsDataFetcher()).serverListUpdateTask.reset();
  }
  
  private void debugRefreshDataFetchers() {
    for (DataFetcher.Task<?> task : this.minecraft.realmsDataFetcher().getTasks())
      task.reset(); 
  }
  
  private DataFetcher.Subscription initDataFetcher(RealmsDataFetcher dataSource) {
    DataFetcher.Subscription result = dataSource.dataFetcher.createSubscription();
    result.subscribe(dataSource.serverListUpdateTask, updatedServers -> {
          this.serverList.updateServersList(updatedServers.serverList());
          this.availableSnapshotServers = updatedServers.availableSnapshotServers();
          refreshListAndLayout();
          boolean ownsNonExpiredRealmServer = false;
          for (RealmsServer retrievedServer : (Iterable<RealmsServer>)this.serverList) {
            if (isSelfOwnedNonExpiredServer(retrievedServer))
              ownsNonExpiredRealmServer = true; 
          } 
          if (!regionsPinged && ownsNonExpiredRealmServer) {
            regionsPinged = true;
            pingRegions();
          } 
        });
    callRealmsClient(RealmsClient::getNotifications, retrievedNotifications -> {
          this.notifications.clear();
          this.notifications.addAll(retrievedNotifications);
          for (RealmsNotification notification : (Iterable<RealmsNotification>)retrievedNotifications) {
            if (notification instanceof RealmsNotification.InfoPopup) {
              RealmsNotification.InfoPopup popup = (RealmsNotification.InfoPopup)notification;
              PopupScreen popupScreen = popup.buildScreen(this, this::dismissNotification);
              if (popupScreen != null) {
                this.minecraft.gui.setScreen(popupScreen);
                markNotificationsAsSeen(List.of(notification));
                break;
              } 
            } 
          } 
          if (!this.notifications.isEmpty() && this.activeLayoutState != LayoutState.LOADING)
            refreshListAndLayout(); 
        });
    result.subscribe(dataSource.pendingInvitesTask, numberOfPendingInvites -> {
          this.pendingInvitesButton.setNotificationCount(numberOfPendingInvites.intValue());
          this.pendingInvitesButton.setTooltip((numberOfPendingInvites == 0) ? Tooltip.create(NO_PENDING_INVITES) : Tooltip.create(PENDING_INVITES));
          if (numberOfPendingInvites > 0 && this.inviteNarrationLimiter.tryAcquire(1))
            this.minecraft.getNarrator().saySystemNow(Component.translatable("mco.configure.world.invite.narration", new Object[] { numberOfPendingInvites })); 
        });
    result.subscribe(dataSource.trialAvailabilityTask, newStatus -> this.trialsAvailable = newStatus);
    result.subscribe(dataSource.onlinePlayersTask, playerList -> this.onlinePlayersPerRealm = playerList);
    result.subscribe(dataSource.newsTask, news -> {
          dataSource.newsManager.updateUnreadNews(news);
          this.newsLink = dataSource.newsManager.newsLink();
          this.newsButton.setNotificationCount(dataSource.newsManager.hasUnreadNews() ? Integer.MAX_VALUE : 0);
        });
    return result;
  }
  
  private void markNotificationsAsSeen(Collection<RealmsNotification> notifications) {
    List<UUID> seenNotifications = new ArrayList<>(notifications.size());
    for (RealmsNotification notification : notifications) {
      if (!notification.seen() && !this.handledSeenNotifications.contains(notification.uuid()))
        seenNotifications.add(notification.uuid()); 
    } 
    if (!seenNotifications.isEmpty())
      callRealmsClient(realmsClient -> {
            realmsClient.notificationsSeen(seenNotifications);
            return null;
          }, ignored -> this.handledSeenNotifications.addAll(seenNotifications)); 
  }
  
  private static <T> void callRealmsClient(RealmsCall<T> supplier, Consumer<T> callback) {
    Minecraft minecraft = Minecraft.getInstance();
    CompletableFuture.<T>supplyAsync(() -> {
          try {
            return supplier.request(RealmsClient.getOrCreate(minecraft));
          } catch (RealmsServiceException e) {
            throw new RuntimeException(e);
          } 
        }, Util.nonCriticalIoPool()).thenAcceptAsync(callback, minecraft).exceptionally(e -> {
          LOGGER.error("Failed to execute call to Realms Service", e);
          return null;
        });
  }
  
  private void refreshListAndLayout() {
    this.realmSelectionList.refreshEntries(this);
    updateLayout();
    updateButtonStates();
  }
  
  private void pingRegions() {
    new Thread(() -> {
          List<RegionPingResult> regionPingResultList = Ping.pingAllRegions();
          RealmsClient client = RealmsClient.getOrCreate();
          PingResult pingResult = new PingResult(regionPingResultList, 
              
              getOwnedNonExpiredRealmIds());
          try {
            client.sendPingResults(pingResult);
          } catch (Throwable t) {
            LOGGER.warn("Could not send ping result to Realms: ", t);
          } 
        }, "Realms ping").start();
  }
  
  private List<Long> getOwnedNonExpiredRealmIds() {
    List<Long> ids = Lists.newArrayList();
    for (RealmsServer server : (Iterable<RealmsServer>)this.serverList) {
      if (isSelfOwnedNonExpiredServer(server))
        ids.add(Long.valueOf(server.id)); 
    } 
    return ids;
  }
  
  private void onRenew(RealmsServer server) {
    if (server != null) {
      String extensionUrl = CommonLinks.extendRealms(server.remoteSubscriptionId, this.minecraft.getUser().getProfileId(), server.expiredTrial);
      this.minecraft.gui.setScreen(new ConfirmLinkScreen(result -> {
              if (result) {
                Util.getPlatform().openUri(extensionUrl);
              } else {
                this.minecraft.gui.setScreen(this);
              } 
            }, extensionUrl, true));
    } 
  }
  
  private void configureClicked(RealmsServer selectedServer) {
    if (selectedServer != null && this.minecraft.isLocalPlayer(selectedServer.ownerUUID))
      this.minecraft.gui.setScreen(new RealmsConfigureWorldScreen(this, selectedServer.id)); 
  }
  
  private void leaveClicked(RealmsServer selectedServer) {
    if (selectedServer != null && !this.minecraft.isLocalPlayer(selectedServer.ownerUUID)) {
      Component popupMessage = Component.translatable("mco.configure.world.leave.question.line1");
      this.minecraft.gui.setScreen(RealmsPopups.infoPopupScreen(this, popupMessage, paramPopupScreen -> 
            leaveServer(selectedServer)));
    } 
  }
  
  private RealmsServer getSelectedServer() {
    Entry entry = this.realmSelectionList.getSelected();
    if (entry instanceof ServerEntry) {
      ServerEntry serverEntry = (ServerEntry)entry;
      return serverEntry.getServer();
    } 
    return null;
  }
  
  private void leaveServer(final RealmsServer server) {
    new Thread("Realms-leave-server") {
        public void run() {
          try {
            RealmsClient client = RealmsClient.getOrCreate();
            client.uninviteMyselfFrom(server.id);
            RealmsMainScreen.this.minecraft.execute(RealmsMainScreen::refreshServerList);
          } catch (RealmsServiceException e) {
            RealmsMainScreen.LOGGER.error("Couldn't configure world", (Throwable)e);
            RealmsMainScreen.this.minecraft.execute(() -> RealmsMainScreen.this.minecraft.gui.setScreen(new RealmsGenericErrorScreen(e, RealmsMainScreen.this)));
          } 
        }
      }.start();
    this.minecraft.gui.setScreen(this);
  }
  
  private void dismissNotification(UUID uuid) {
    callRealmsClient(realmsClient -> {
          realmsClient.notificationsDismiss(List.of(uuid));
          return null;
        }, ignored -> {
          this.notifications.removeIf(notification -> (notification.dismissable() && uuid.equals(notification.uuid())));
          refreshListAndLayout();
        });
  }
  
  public void resetScreen() {
    this.realmSelectionList.setSelected(null);
    refreshServerList();
  }
  
  public Component getNarrationMessage() {
    switch (this.activeLayoutState.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
      
      case 2:
        break;
    } 
    return 

      
      super.getNarrationMessage();
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int xm, int ym, float a) {
    super.extractRenderState(graphics, xm, ym, a);
    if (isSnapshot())
      graphics.text(this.font, "Minecraft " + SharedConstants.getCurrentVersion().name(), 2, this.height - 10, -1); 
    if (this.trialsAvailable && this.addRealmButton.active)
      AddRealmPopupScreen.extractDiamond(graphics, this.addRealmButton); 
    switch (RealmsClient.ENVIRONMENT) {
      case STAGE:
        extractEnvironment(graphics, "STAGE!", -256);
        break;
      case LOCAL:
        extractEnvironment(graphics, "LOCAL!", -8388737);
        break;
    } 
  }
  
  private void openTrialAvailablePopup() {
    this.minecraft.gui.setScreen(new AddRealmPopupScreen(this, this.trialsAvailable));
  }
  
  public static void play(RealmsServer server, Screen cancelScreen) {
    play(server, cancelScreen, false);
  }
  
  public static void play(RealmsServer server, Screen cancelScreen, boolean skipCompatibility) {
    if (server != null) {
      if (!isSnapshot() || skipCompatibility || server.isMinigameActive()) {
        (Minecraft.getInstance()).gui.setScreen(new RealmsLongRunningMcoTaskScreen(cancelScreen, new LongRunningTask[] { new GetServerDetailsTask(cancelScreen, server) }));
        return;
      } 
      switch (server.compatibility) {
        case COMPATIBLE:
          (Minecraft.getInstance()).gui.setScreen(new RealmsLongRunningMcoTaskScreen(cancelScreen, new LongRunningTask[] { new GetServerDetailsTask(cancelScreen, server) }));
          break;
        case UNVERIFIABLE:
          confirmToPlay(server, cancelScreen, 
              Component.translatable("mco.compatibility.unverifiable.title").withColor(-171), 
              Component.translatable("mco.compatibility.unverifiable.message"), CommonComponents.GUI_CONTINUE);
          break;
        case NEEDS_DOWNGRADE:
          confirmToPlay(server, cancelScreen, 
              Component.translatable("selectWorld.backupQuestion.downgrade").withColor(-2142128), 
              Component.translatable("mco.compatibility.downgrade.description", new Object[] { Component.literal(server.activeVersion).withColor(-171), 
                  Component.literal(SharedConstants.getCurrentVersion().name()).withColor(-171) }), Component.translatable("mco.compatibility.downgrade"));
          break;
        case NEEDS_UPGRADE:
          upgradeRealmAndPlay(server, cancelScreen);
          break;
        case INCOMPATIBLE:
          (Minecraft.getInstance()).gui.setScreen(new PopupScreen.Builder(cancelScreen, INCOMPATIBLE_POPUP_TITLE)
              .addMessage(Component.translatable("mco.compatibility.incompatible.series.popup.message", new Object[] { Component.literal(server.activeVersion).withColor(-171), 
                    Component.literal(SharedConstants.getCurrentVersion().name()).withColor(-171) })).addButton(CommonComponents.GUI_BACK, PopupScreen::onClose)
              .build());
          break;
        case RELEASE_TYPE_INCOMPATIBLE:
          (Minecraft.getInstance()).gui.setScreen(new PopupScreen.Builder(cancelScreen, INCOMPATIBLE_POPUP_TITLE)
              .addMessage(INCOMPATIBLE_RELEASE_TYPE_POPUP_MESSAGE)
              .addButton(CommonComponents.GUI_BACK, PopupScreen::onClose)
              .build());
          break;
      } 
    } 
  }
  
  private static void confirmToPlay(RealmsServer server, Screen lastScreen, Component title, Component message, Component confirmButton) {
    (Minecraft.getInstance()).gui.setScreen(new PopupScreen.Builder(lastScreen, title)
        
        .addMessage(message)
        .addButton(confirmButton, paramPopupScreen -> {
            (Minecraft.getInstance()).gui.setScreen(new RealmsLongRunningMcoTaskScreen(lastScreen, new LongRunningTask[] { new GetServerDetailsTask(lastScreen, server) }));
            refreshServerList();
          }).addButton(CommonComponents.GUI_CANCEL, PopupScreen::onClose)
        .build());
  }
  
  private static void upgradeRealmAndPlay(RealmsServer server, Screen cancelScreen) {
    Component title = Component.translatable("mco.compatibility.upgrade.title").withColor(-171);
    Component confirmButton = Component.translatable("mco.compatibility.upgrade");
    Component serverVersion = Component.literal(server.activeVersion).withColor(-171);
    Component clientVersion = Component.literal(SharedConstants.getCurrentVersion().name()).withColor(-171);
    Component message = isSelfOwnedServer(server) ? 
      Component.translatable("mco.compatibility.upgrade.description", new Object[] { serverVersion, clientVersion }) : Component.translatable("mco.compatibility.upgrade.friend.description", new Object[] { serverVersion, clientVersion });
    confirmToPlay(server, cancelScreen, title, message, confirmButton);
  }
  
  private class RealmSelectionList extends ObjectSelectionList<Entry> {
    public RealmSelectionList() {
      super(Minecraft.getInstance(), RealmsMainScreen.this.width, RealmsMainScreen.this.height, 0, 36);
    }
    
    public void setSelected(RealmsMainScreen.Entry selected) {
      super.setSelected(selected);
      RealmsMainScreen.this.updateButtonStates();
    }
    
    public int getRowWidth() {
      return 300;
    }
    
    private void refreshEntries(RealmsMainScreen realmsMainScreen) {
      RealmsMainScreen.Entry previouslySelected = getSelected();
      clearEntries();
      for (RealmsNotification notification : RealmsMainScreen.this.notifications) {
        if (notification instanceof RealmsNotification.VisitUrl) {
          RealmsNotification.VisitUrl visitUrl = (RealmsNotification.VisitUrl)notification;
          addEntriesForNotification(visitUrl, realmsMainScreen, previouslySelected);
          RealmsMainScreen.this.markNotificationsAsSeen(List.of(notification));
          break;
        } 
      } 
      refreshServerEntries(previouslySelected);
    }
    
    private void addEntriesForNotification(RealmsNotification.VisitUrl visitUrl, RealmsMainScreen realmsMainScreen, RealmsMainScreen.Entry previouslySelected) {
      Component message = visitUrl.getMessage();
      int messageHeight = RealmsMainScreen.this.font.wordWrapHeight(message, RealmsMainScreen.NotificationMessageEntry.textWidth(getRowWidth()));
      RealmsMainScreen.NotificationMessageEntry entry = new RealmsMainScreen.NotificationMessageEntry(RealmsMainScreen.this, realmsMainScreen, messageHeight, message, visitUrl);
      addEntry(entry, 38 + messageHeight);
      if (previouslySelected instanceof RealmsMainScreen.NotificationMessageEntry) {
        RealmsMainScreen.NotificationMessageEntry notificationMessageEntry = (RealmsMainScreen.NotificationMessageEntry)previouslySelected;
        if (notificationMessageEntry.getText().equals(message))
          setSelected(entry); 
      } 
    }
    
    private void refreshServerEntries(RealmsMainScreen.Entry previouslySelected) {
      for (RealmsServer eligibleForSnapshotServer : RealmsMainScreen.this.availableSnapshotServers)
        addEntry(new RealmsMainScreen.AvailableSnapshotEntry(eligibleForSnapshotServer)); 
      for (RealmsServer server : (Iterable<RealmsServer>)RealmsMainScreen.this.serverList) {
        RealmsMainScreen.Entry entry;
        if (RealmsMainScreen.isSnapshot() && !server.isSnapshotRealm()) {
          if (server.state == RealmsServer.State.UNINITIALIZED)
            continue; 
          entry = new RealmsMainScreen.ParentEntry(RealmsMainScreen.this, server);
        } else {
          entry = new RealmsMainScreen.ServerEntry(server);
        } 
        addEntry(entry);
        if (previouslySelected instanceof RealmsMainScreen.ServerEntry) {
          RealmsMainScreen.ServerEntry serverEntry = (RealmsMainScreen.ServerEntry)previouslySelected;
          if (serverEntry.serverData.id == server.id)
            setSelected(entry); 
        } 
      } 
    }
  }
  
  public static Component getVersionComponent(String version, boolean isCompatible) {
    return getVersionComponent(version, isCompatible ? -8355712 : -2142128);
  }
  
  public static Component getVersionComponent(String version, int color) {
    if (StringUtils.isBlank(version))
      return CommonComponents.EMPTY; 
    return Component.literal(version).withColor(color);
  }
  
  public static Component getGameModeComponent(int gameMode, boolean hardcore) {
    if (hardcore)
      return Component.translatable("gameMode.hardcore").withColor(-65536); 
    return GameType.byId(gameMode).getLongDisplayName();
  }
  
  private abstract class Entry extends ObjectSelectionList.Entry<Entry> {
    protected static final int STATUS_LIGHT_WIDTH = 10;
    
    private static final int STATUS_LIGHT_HEIGHT = 28;
    
    protected static final int PADDING_X = 7;
    
    protected static final int PADDING_Y = 2;
    
    protected void extractStatusLights(RealmsServer serverData, GuiGraphicsExtractor graphics, int rowRight, int rowTop, int mouseX, int mouseY) {
      int x = rowRight - 10 - 7;
      int y = rowTop + 2;
      if (serverData.expired) {
        extractRealmStatus(graphics, x, y, mouseX, mouseY, RealmsMainScreen.EXPIRED_SPRITE, () -> RealmsMainScreen.SERVER_EXPIRED_TOOLTIP);
      } else if (serverData.state == RealmsServer.State.CLOSED) {
        extractRealmStatus(graphics, x, y, mouseX, mouseY, RealmsMainScreen.CLOSED_SPRITE, () -> RealmsMainScreen.SERVER_CLOSED_TOOLTIP);
      } else if (RealmsMainScreen.isSelfOwnedServer(serverData) && serverData.daysLeft < 7) {
        extractRealmStatus(graphics, x, y, mouseX, mouseY, RealmsMainScreen.EXPIRES_SOON_SPRITE, () -> {
              if (serverData.daysLeft <= 0)
                return RealmsMainScreen.SERVER_EXPIRES_SOON_TOOLTIP; 
              if (serverData.daysLeft == 1)
                return RealmsMainScreen.SERVER_EXPIRES_IN_DAY_TOOLTIP; 
              return Component.translatable("mco.selectServer.expires.days", new Object[] { serverData.daysLeft });
            });
      } else if (serverData.state == RealmsServer.State.OPEN) {
        extractRealmStatus(graphics, x, y, mouseX, mouseY, RealmsMainScreen.OPEN_SPRITE, () -> RealmsMainScreen.SERVER_OPEN_TOOLTIP);
      } 
    }
    
    private void extractRealmStatus(GuiGraphicsExtractor graphics, int x, int y, int xm, int ym, Identifier sprite, Supplier<Component> tooltip) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 10, 28);
      if (RealmsMainScreen.this.realmSelectionList.isMouseOver((double)xm, (double)ym) && xm >= x && xm <= x + 10 && ym >= y && ym <= y + 28)
        graphics.setTooltipForNextFrame(tooltip.get(), xm, ym); 
    }
    
    protected void extractFirstLine(GuiGraphicsExtractor graphics, int rowTop, int rowLeft, int rowWidth, int serverNameColor, RealmsServer serverData) {
      int textX = textX(rowLeft);
      int firstLineY = firstLineY(rowTop);
      Component versionComponent = RealmsMainScreen.getVersionComponent(serverData.activeVersion, serverData.isCompatible());
      int versionTextX = versionTextX(rowLeft, rowWidth, versionComponent);
      extractClampedString(graphics, serverData.getName(), textX, firstLineY, versionTextX, serverNameColor);
      if (versionComponent != CommonComponents.EMPTY && !serverData.isMinigameActive())
        graphics.text(RealmsMainScreen.this.font, versionComponent, versionTextX, firstLineY, -8355712); 
    }
    
    protected void extractSecondLine(GuiGraphicsExtractor graphics, int rowTop, int rowLeft, int rowWidth, RealmsServer serverData) {
      int textX = textX(rowLeft);
      int firstLineY = firstLineY(rowTop);
      int secondLineY = secondLineY(firstLineY);
      String minigameName = serverData.getMinigameName();
      boolean minigameActive = serverData.isMinigameActive();
      if (minigameActive && minigameName != null) {
        Component minigameNameComponent = Component.literal(minigameName).withStyle(ChatFormatting.GRAY);
        graphics.text(RealmsMainScreen.this.font, Component.translatable("mco.selectServer.minigameName", new Object[] { minigameNameComponent }).withColor(-171), textX, secondLineY, -1);
      } else {
        int maxX = extractGameMode(serverData, graphics, rowLeft, rowWidth, firstLineY);
        extractClampedString(graphics, serverData.getDescription(), textX, secondLineY(firstLineY), maxX, -8355712);
      } 
    }
    
    protected void extractThirdLine(GuiGraphicsExtractor graphics, int rowTop, int rowLeft, RealmsServer server) {
      int textX = textX(rowLeft);
      int firstLineY = firstLineY(rowTop);
      int thirdLineY = thirdLineY(firstLineY);
      if (!RealmsMainScreen.isSelfOwnedServer(server)) {
        graphics.text(RealmsMainScreen.this.font, server.owner, textX, thirdLineY(firstLineY), -8355712);
      } else if (server.expired) {
        Component expirationText = server.expiredTrial ? RealmsMainScreen.TRIAL_EXPIRED_TEXT : RealmsMainScreen.SUBSCRIPTION_EXPIRED_TEXT;
        graphics.text(RealmsMainScreen.this.font, expirationText, textX, thirdLineY, -2142128);
      } 
    }
    
    protected void extractClampedString(GuiGraphicsExtractor graphics, String string, int x, int y, int maxX, int color) {
      if (string == null)
        return; 
      int availableSpace = maxX - x;
      if (RealmsMainScreen.this.font.width(string) > availableSpace) {
        String clampedName = RealmsMainScreen.this.font.plainSubstrByWidth(string, availableSpace - RealmsMainScreen.this.font.width("... "));
        graphics.text(RealmsMainScreen.this.font, clampedName + "...", x, y, color);
      } else {
        graphics.text(RealmsMainScreen.this.font, string, x, y, color);
      } 
    }
    
    protected int versionTextX(int rowLeft, int rowWidth, Component versionComponent) {
      return rowLeft + rowWidth - RealmsMainScreen.this.font.width(versionComponent) - 20;
    }
    
    protected int gameModeTextX(int rowLeft, int rowWidth, Component versionComponent) {
      return rowLeft + rowWidth - RealmsMainScreen.this.font.width(versionComponent) - 20;
    }
    
    protected int extractGameMode(RealmsServer server, GuiGraphicsExtractor graphics, int rowLeft, int rowWidth, int firstLineY) {
      boolean hardcore = server.isHardcore;
      int gameMode = server.gameMode;
      int x = rowLeft;
      if (GameType.isValidId(gameMode)) {
        Component gameModeComponent = RealmsMainScreen.getGameModeComponent(gameMode, hardcore);
        x = gameModeTextX(rowLeft, rowWidth, gameModeComponent);
        graphics.text(RealmsMainScreen.this.font, gameModeComponent, x, secondLineY(firstLineY), -8355712);
      } 
      if (hardcore) {
        x -= 10;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, RealmsMainScreen.HARDCORE_MODE_SPRITE, x, secondLineY(firstLineY), 8, 8);
      } 
      return x;
    }
    
    protected int firstLineY(int rowTop) {
      return rowTop + 1;
    }
    
    protected int lineHeight() {
      Objects.requireNonNull(RealmsMainScreen.this.font);
      return 2 + 9;
    }
    
    protected int textX(int rowLeft) {
      return rowLeft + 36 + 2;
    }
    
    protected int secondLineY(int firstLineY) {
      return firstLineY + lineHeight();
    }
    
    protected int thirdLineY(int firstLineY) {
      return firstLineY + lineHeight() * 2;
    }
  }
  
  private class NotificationMessageEntry extends Entry {
    private static final int SIDE_MARGINS = 40;
    
    public static final int PADDING = 7;
    
    public static final int HEIGHT_WITHOUT_TEXT = 38;
    
    private final Component text;
    
    private final List<AbstractWidget> children = new ArrayList<>();
    
    private final RealmsMainScreen.CrossButton dismissButton;
    
    private final MultiLineTextWidget textWidget;
    
    private final GridLayout gridLayout;
    
    private final FrameLayout textFrame;
    
    private final Button button;
    
    private int lastEntryWidth = -1;
    
    public NotificationMessageEntry(RealmsMainScreen this$0, RealmsMainScreen realmsMainScreen, int messageHeight, Component text, RealmsNotification.VisitUrl notification) {
      super(this$0);
      this.text = text;
      this.gridLayout = new GridLayout();
      this.gridLayout.addChild(ImageWidget.sprite(20, 20, RealmsMainScreen.INFO_SPRITE), 0, 0, this.gridLayout.newCellSettings().padding(7, 7, 0, 0));
      this.gridLayout.addChild(SpacerElement.width(40), 0, 0);
      this.textFrame = this.gridLayout.<FrameLayout>addChild(new FrameLayout(0, messageHeight), 0, 1, this.gridLayout.newCellSettings().paddingTop(7));
      this.textWidget = this.textFrame.<MultiLineTextWidget>addChild(new MultiLineTextWidget(text, this$0.font).setCentered(true), this.textFrame.newChildLayoutSettings().alignHorizontallyCenter().alignVerticallyTop());
      this.gridLayout.addChild(SpacerElement.width(40), 0, 2);
      if (notification.dismissable()) {
        this.dismissButton = this.gridLayout.<RealmsMainScreen.CrossButton>addChild(new RealmsMainScreen.CrossButton(b -> this$0.dismissNotification(notification.uuid()), Component.translatable("mco.notification.dismiss")), 0, 2, this.gridLayout.newCellSettings().alignHorizontallyRight().padding(0, 7, 7, 0));
      } else {
        this.dismissButton = null;
      } 
      this.button = this.gridLayout.<Button>addChild(notification.buildOpenLinkButton(realmsMainScreen), 1, 1, this.gridLayout.newCellSettings().alignHorizontallyCenter().padding(4));
      NotificationMessageEntry notificationMessageEntry = this;
      this.button.setOverrideRenderHighlightedSprite(() -> rec$.isFocused());
      Objects.requireNonNull(this.children);
      this.gridLayout.visitWidgets(this.children::add);
    }
    
    public boolean keyPressed(KeyEvent event) {
      if (this.button.keyPressed(event))
        return true; 
      if (this.dismissButton != null && this.dismissButton.keyPressed(event))
        return true; 
      return super.keyPressed(event);
    }
    
    private void updateEntryWidth() {
      int entryWidth = getWidth();
      if (this.lastEntryWidth != entryWidth) {
        refreshLayout(entryWidth);
        this.lastEntryWidth = entryWidth;
      } 
    }
    
    private void refreshLayout(int entryWidth) {
      int width = textWidth(entryWidth);
      this.textFrame.setMinWidth(width);
      this.textWidget.setMaxWidth(width);
      this.gridLayout.arrangeElements();
    }
    
    public static int textWidth(int rowWidth) {
      return rowWidth - 80;
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      this.gridLayout.setPosition(getContentX(), getContentY());
      updateEntryWidth();
      this.children.forEach(child -> child.extractRenderState(graphics, mouseX, mouseY, a));
    }
    
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.dismissButton != null && this.dismissButton.mouseClicked(event, doubleClick))
        return true; 
      if (this.button.mouseClicked(event, doubleClick))
        return true; 
      return super.mouseClicked(event, doubleClick);
    }
    
    public Component getText() {
      return this.text;
    }
    
    public Component getNarration() {
      return getText();
    }
  }
  
  private class AvailableSnapshotEntry extends Entry {
    private static final Component START_SNAPSHOT_REALM = Component.translatable("mco.snapshot.start");
    
    private static final int TEXT_PADDING = 5;
    
    private final WidgetTooltipHolder tooltip = new WidgetTooltipHolder();
    
    private final RealmsServer parent;
    
    public AvailableSnapshotEntry(RealmsServer parent) {
      this.parent = parent;
      this.tooltip.set(Tooltip.create(Component.translatable("mco.snapshot.tooltip")));
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, RealmsMainScreen.NEW_REALM_SPRITE, getContentX() - 5, getContentYMiddle() - 10, 40, 20);
      Objects.requireNonNull(RealmsMainScreen.this.font);
      int textYPos = getContentYMiddle() - 9 / 2;
      graphics.text(RealmsMainScreen.this.font, START_SNAPSHOT_REALM, getContentX() + 40 - 2, textYPos - 5, -8388737);
      graphics.text(RealmsMainScreen.this.font, Component.translatable("mco.snapshot.description", new Object[] { Objects.requireNonNullElse(this.parent.name, "unknown server") }), getContentX() + 40 - 2, textYPos + 5, -8355712);
      this.tooltip.refreshTooltipForNextRenderPass(graphics, mouseX, mouseY, hovered, (isFocused() && RealmsMainScreen.this.minecraft.gui.screen() == RealmsMainScreen.this), new ScreenRectangle(getContentX(), getContentY(), getContentWidth(), getContentHeight()));
    }
    
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      addSnapshotRealm();
      return true;
    }
    
    public boolean keyPressed(KeyEvent event) {
      if (event.isSelection()) {
        addSnapshotRealm();
        return false;
      } 
      return super.keyPressed(event);
    }
    
    private void addSnapshotRealm() {
      RealmsMainScreen.this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      RealmsMainScreen.this.minecraft.gui.setScreen(new PopupScreen.Builder(RealmsMainScreen.this, Component.translatable("mco.snapshot.createSnapshotPopup.title"))
          .addMessage(Component.translatable("mco.snapshot.createSnapshotPopup.text"))
          .addButton(Component.translatable("mco.selectServer.create"), param1PopupScreen -> 
            RealmsMainScreen.this.minecraft.gui.setScreen(new RealmsCreateRealmScreen(RealmsMainScreen.this, this.parent, true)))
          .addButton(CommonComponents.GUI_CANCEL, PopupScreen::onClose)
          .build());
    }
    
    public Component getNarration() {
      return Component.translatable("gui.narrate.button", new Object[] { CommonComponents.joinForNarration(START_SNAPSHOT_REALM, 
              Component.translatable("mco.snapshot.description", new Object[] { Objects.requireNonNullElse(this.parent.name, "unknown server") })) });
    }
  }
  
  private class ParentEntry extends Entry {
    private final RealmsServer server;
    
    private final WidgetTooltipHolder tooltip = new WidgetTooltipHolder();
    
    public ParentEntry(RealmsMainScreen this$0, RealmsServer server) {
      super(this$0);
      this.server = server;
      if (!server.expired)
        this.tooltip.set(Tooltip.create(Component.translatable("mco.snapshot.parent.tooltip"))); 
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      extractStatusLights(this.server, graphics, getContentRight(), getContentY(), mouseX, mouseY);
      RealmsUtil.extractPlayerFace(graphics, getContentX(), getContentY(), 32, this.server.ownerUUID);
      extractFirstLine(graphics, getContentY(), getContentX(), getContentWidth(), -8355712, this.server);
      extractSecondLine(graphics, getContentY(), getContentX(), getContentWidth(), this.server);
      extractThirdLine(graphics, getContentY(), getContentX(), this.server);
      this.tooltip.refreshTooltipForNextRenderPass(graphics, mouseX, mouseY, hovered, isFocused(), new ScreenRectangle(getContentX(), getContentY(), getContentWidth(), getContentHeight()));
    }
    
    public Component getNarration() {
      return Component.literal(Objects.<String>requireNonNullElse(this.server.name, "unknown server"));
    }
  }
  
  private class ServerEntry extends Entry {
    private static final Component ONLINE_PLAYERS_TOOLTIP_HEADER = Component.translatable("mco.onlinePlayers");
    
    private static final int PLAYERS_ONLINE_SPRITE_SIZE = 9;
    
    private static final int PLAYERS_ONLINE_SPRITE_SEPARATION = 3;
    
    private static final int SKIN_HEAD_LARGE_WIDTH = 36;
    
    private final RealmsServer serverData;
    
    private final WidgetTooltipHolder tooltip = new WidgetTooltipHolder();
    
    public ServerEntry(RealmsServer serverData) {
      this.serverData = serverData;
      boolean selfOwnedServer = RealmsMainScreen.isSelfOwnedServer(serverData);
      if (RealmsMainScreen.isSnapshot() && selfOwnedServer && serverData.isSnapshotRealm()) {
        this.tooltip.set(Tooltip.create(Component.translatable("mco.snapshot.paired", new Object[] { serverData.parentWorldName })));
      } else if (!selfOwnedServer && serverData.needsDowngrade()) {
        this.tooltip.set(Tooltip.create(Component.translatable("mco.snapshot.friendsRealm.downgrade", new Object[] { serverData.activeVersion })));
      } 
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      if (this.serverData.state == RealmsServer.State.UNINITIALIZED) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, RealmsMainScreen.NEW_REALM_SPRITE, getContentX() - 5, getContentYMiddle() - 10, 40, 20);
        Objects.requireNonNull(RealmsMainScreen.this.font);
        int textYPos = getContentYMiddle() - 9 / 2;
        graphics.text(RealmsMainScreen.this.font, RealmsMainScreen.SERVER_UNITIALIZED_TEXT, getContentX() + 40 - 2, textYPos, -8388737);
        return;
      } 
      RealmsUtil.extractPlayerFace(graphics, getContentX(), getContentY(), 32, this.serverData.ownerUUID);
      extractFirstLine(graphics, getContentY(), getContentX(), getContentWidth(), -1, this.serverData);
      extractSecondLine(graphics, getContentY(), getContentX(), getContentWidth(), this.serverData);
      extractThirdLine(graphics, getContentY(), getContentX(), this.serverData);
      extractStatusLights(this.serverData, graphics, getContentRight(), getContentY(), mouseX, mouseY);
      boolean hasTooltip = extractOnlinePlayers(graphics, getContentY(), getContentX(), getContentWidth(), getContentHeight(), mouseX, mouseY, a);
      if (!hasTooltip)
        this.tooltip.refreshTooltipForNextRenderPass(graphics, mouseX, mouseY, hovered, isFocused(), new ScreenRectangle(getContentX(), getContentY(), getContentWidth(), getContentHeight())); 
    }
    
    private boolean extractOnlinePlayers(GuiGraphicsExtractor graphics, int rowTop, int rowLeft, int rowWidth, int rowHeight, int mouseX, int mouseY, float a) {
      List<ResolvableProfile> profileResults = RealmsMainScreen.this.onlinePlayersPerRealm.getProfileResultsFor(this.serverData.id);
      int playerCount = profileResults.size();
      if (playerCount > 0) {
        List<PlayerSkinRenderCache.RenderInfo> tooltipEntries;
        int playersOnlineXEnd = rowLeft + rowWidth - 21;
        int playersOnlineY = rowTop + rowHeight - 9 - 2;
        int playerOnlineWidth = 9 * playerCount + 3 * (playerCount - 1);
        int playersOnlineXStart = playersOnlineXEnd - playerOnlineWidth;
        if (mouseX >= playersOnlineXStart && mouseX <= playersOnlineXEnd && mouseY >= playersOnlineY && mouseY <= playersOnlineY + 9) {
          tooltipEntries = new ArrayList<>(playerCount);
        } else {
          tooltipEntries = null;
        } 
        PlayerSkinRenderCache skinCache = RealmsMainScreen.this.minecraft.playerSkinRenderCache();
        for (int i = 0; i < profileResults.size(); i++) {
          ResolvableProfile profile = profileResults.get(i);
          PlayerSkinRenderCache.RenderInfo profileRenderInfo = skinCache.getOrDefault(profile);
          int xPos = playersOnlineXStart + 12 * i;
          PlayerFaceExtractor.extractRenderState(graphics, profileRenderInfo.playerSkin(), xPos, playersOnlineY, 9);
          if (tooltipEntries != null)
            tooltipEntries.add(profileRenderInfo); 
        } 
        if (tooltipEntries != null) {
          graphics.setTooltipForNextFrame(RealmsMainScreen.this.font, List.of(ONLINE_PLAYERS_TOOLTIP_HEADER), Optional.of(new ClientActivePlayersTooltip.ActivePlayersTooltip(tooltipEntries)), mouseX, mouseY);
          return true;
        } 
      } 
      return false;
    }
    
    private void playRealm() {
      RealmsMainScreen.this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      RealmsMainScreen.play(this.serverData, RealmsMainScreen.this);
    }
    
    private void createUnitializedRealm() {
      RealmsMainScreen.this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      RealmsCreateRealmScreen createScreen = new RealmsCreateRealmScreen(RealmsMainScreen.this, this.serverData, this.serverData.isSnapshotRealm());
      RealmsMainScreen.this.minecraft.gui.setScreen(createScreen);
    }
    
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.serverData.state == RealmsServer.State.UNINITIALIZED) {
        createUnitializedRealm();
      } else if (this.serverData.shouldPlayButtonBeActive() && 
        doubleClick && isFocused()) {
        playRealm();
      } 
      return true;
    }
    
    public boolean keyPressed(KeyEvent event) {
      if (event.isSelection()) {
        if (this.serverData.state == RealmsServer.State.UNINITIALIZED) {
          createUnitializedRealm();
          return true;
        } 
        if (this.serverData.shouldPlayButtonBeActive()) {
          playRealm();
          return true;
        } 
      } 
      return super.keyPressed(event);
    }
    
    public Component getNarration() {
      if (this.serverData.state == RealmsServer.State.UNINITIALIZED)
        return RealmsMainScreen.UNITIALIZED_WORLD_NARRATION; 
      return Component.translatable("narrator.select", new Object[] { Objects.requireNonNullElse(this.serverData.name, "unknown server") });
    }
    
    public RealmsServer getServer() {
      return this.serverData;
    }
  }
  
  private static boolean isSelfOwnedServer(RealmsServer serverData) {
    return Minecraft.getInstance().isLocalPlayer(serverData.ownerUUID);
  }
  
  private boolean isSelfOwnedNonExpiredServer(RealmsServer serverData) {
    return (isSelfOwnedServer(serverData) && !serverData.expired);
  }
  
  private void extractEnvironment(GuiGraphicsExtractor graphics, String text, int color) {
    graphics.pose().pushMatrix();
    graphics.pose().translate((float)(this.width / 2 - 25), 20.0F);
    graphics.pose().rotate(-0.34906584F);
    graphics.pose().scale(1.5F, 1.5F);
    graphics.text(this.font, text, 0, 0, color);
    graphics.pose().popMatrix();
  }
  
  private static class NotificationButton extends SpriteIconButton.CenteredIcon {
    private static final Identifier[] NOTIFICATION_ICONS = new Identifier[] { Identifier.withDefaultNamespace("notification/1"), 
        Identifier.withDefaultNamespace("notification/2"), 
        Identifier.withDefaultNamespace("notification/3"), 
        Identifier.withDefaultNamespace("notification/4"), 
        Identifier.withDefaultNamespace("notification/5"), 
        Identifier.withDefaultNamespace("notification/more") };
    
    private static final int UNKNOWN_COUNT = 2147483647;
    
    private static final int SIZE = 20;
    
    private static final int SPRITE_SIZE = 14;
    
    private int notificationCount;
    
    public NotificationButton(Component title, Identifier texture, Button.OnPress onPress, Component tooltip) {
      super(20, 20, title, 14, 14, 0, 0, new WidgetSprites(texture), onPress, tooltip, null, false);
    }
    
    private int notificationCount() {
      return this.notificationCount;
    }
    
    public void setNotificationCount(int notificationCount) {
      this.notificationCount = notificationCount;
    }
    
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      super.extractContents(graphics, mouseX, mouseY, a);
      if (isActive() && this.notificationCount != 0)
        extractNotificationCounter(graphics); 
    }
    
    private void extractNotificationCounter(GuiGraphicsExtractor graphics) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, NOTIFICATION_ICONS[Math.min(this.notificationCount, 6) - 1], getX() + getWidth() - 5, getY() - 3, 8, 8);
    }
  }
  
  private static class CrossButton extends ImageButton {
    private static final WidgetSprites SPRITES = new WidgetSprites(
        Identifier.withDefaultNamespace("widget/cross_button"), 
        Identifier.withDefaultNamespace("widget/cross_button_highlighted"));
    
    protected CrossButton(Button.OnPress onPress, Component tooltip) {
      super(0, 0, 14, 14, SPRITES, onPress);
      setTooltip(Tooltip.create(tooltip));
    }
  }
  
  private enum LayoutState {
    LOADING, NO_REALMS, LIST;
  }
  
  private static interface RealmsCall<T> {
    T request(RealmsClient param1RealmsClient) throws RealmsServiceException;
  }
}
