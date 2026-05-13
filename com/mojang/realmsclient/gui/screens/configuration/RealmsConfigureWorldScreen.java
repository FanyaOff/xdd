package com.mojang.realmsclient.gui.screens.configuration;

import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.client.RealmsError;
import com.mojang.realmsclient.dto.PlayerInfo;
import com.mojang.realmsclient.dto.PreferredRegionsDto;
import com.mojang.realmsclient.dto.RealmsRegion;
import com.mojang.realmsclient.dto.RealmsServer;
import com.mojang.realmsclient.dto.RealmsSlot;
import com.mojang.realmsclient.dto.RegionDataDto;
import com.mojang.realmsclient.dto.RegionSelectionPreference;
import com.mojang.realmsclient.dto.RegionSelectionPreferenceDto;
import com.mojang.realmsclient.dto.ServiceQuality;
import com.mojang.realmsclient.exception.RealmsServiceException;
import com.mojang.realmsclient.gui.screens.RealmsGenericErrorScreen;
import com.mojang.realmsclient.gui.screens.RealmsLongRunningMcoTaskScreen;
import com.mojang.realmsclient.util.RealmsUtil;
import com.mojang.realmsclient.util.task.CloseServerTask;
import com.mojang.realmsclient.util.task.LongRunningTask;
import com.mojang.realmsclient.util.task.OpenServerTask;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.LoadingTab;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.realms.RealmsScreen;
import net.minecraft.util.StringUtil;
import org.slf4j.Logger;

public class RealmsConfigureWorldScreen extends RealmsScreen {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Component PLAY_TEXT = Component.translatable("mco.selectServer.play");
  
  private final RealmsMainScreen lastScreen;
  
  private RealmsServer serverData;
  
  private PreferredRegionsDto regions;
  
  private final Map<RealmsRegion, ServiceQuality> regionServiceQuality = new LinkedHashMap<>();
  
  private final long serverId;
  
  private boolean stateChanged;
  
  private final TabManager tabManager;
  
  private Button playButton;
  
  private MenuTabBar tabNavigationBar;
  
  final HeaderAndFooterLayout layout;
  
  public RealmsConfigureWorldScreen(RealmsMainScreen lastScreen, long serverId, RealmsServer serverData, PreferredRegionsDto regions) {
    super(Component.empty());
    RealmsConfigureWorldScreen realmsConfigureWorldScreen = this;
    realmsConfigureWorldScreen = this;
    this.tabManager = new TabManager(x$0 -> rec$.addRenderableWidget(x$0), x$0 -> rec$.removeWidget(x$0), this::onTabSelected, this::onTabDeselected);
    this.layout = new HeaderAndFooterLayout(this);
    this.lastScreen = lastScreen;
    this.serverId = serverId;
    this.serverData = serverData;
    this.regions = regions;
  }
  
  public RealmsConfigureWorldScreen(RealmsMainScreen lastScreen, long serverId) {
    this(lastScreen, serverId, null, null);
  }
  
  public void init() {
    if (this.serverData == null)
      fetchServerData(this.serverId); 
    if (this.regions == null)
      fetchRegionData(); 
    Component loadingTitle = Component.translatable("mco.configure.world.loading");
    this




      
      .tabNavigationBar = MenuTabBar.builder(this.tabManager, this.width).addTabs(new Tab[] { new LoadingTab(getFont(), RealmsWorldsTab.TITLE, loadingTitle), new LoadingTab(getFont(), RealmsPlayersTab.TITLE, loadingTitle), new LoadingTab(getFont(), RealmsSubscriptionTab.TITLE, loadingTitle), new LoadingTab(getFont(), RealmsSettingsTab.TITLE, loadingTitle) }).build();
    this.tabNavigationBar.setTabActiveState(3, false);
    addRenderableWidget(this.tabNavigationBar);
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    this.playButton = footer.<Button>addChild(Button.builder(PLAY_TEXT, button -> {
            onClose();
            RealmsMainScreen.play(this.serverData, this);
          }).width(150).build());
    this.playButton.active = false;
    footer.addChild(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).build());
    this.layout.visitWidgets(button -> {
          button.setTabOrderGroup(1);
          addRenderableWidget(button);
        });
    this.tabNavigationBar.selectTab(0, false);
    repositionElements();
    if (this.serverData != null && this.regions != null)
      onRealmsDataFetched(); 
  }
  
  private void onTabSelected(Tab tab) {
    if (this.serverData != null && tab instanceof RealmsConfigurationTab) {
      RealmsConfigurationTab configurationTab = (RealmsConfigurationTab)tab;
      configurationTab.onSelected(this.serverData);
    } 
  }
  
  private void onTabDeselected(Tab tab) {
    if (this.serverData != null && tab instanceof RealmsConfigurationTab) {
      RealmsConfigurationTab configurationTab = (RealmsConfigurationTab)tab;
      configurationTab.onDeselected(this.serverData);
    } 
  }
  
  public int getContentHeight() {
    return this.layout.getContentHeight();
  }
  
  public int getHeaderHeight() {
    return this.layout.getHeaderHeight();
  }
  
  public Screen getLastScreen() {
    return this.lastScreen;
  }
  
  public Screen createErrorScreen(RealmsServiceException exception) {
    return new RealmsGenericErrorScreen(exception, this.lastScreen);
  }
  
  public void repositionElements() {
    if (this.tabNavigationBar == null)
      return; 
    this.tabNavigationBar.arrangeElements(this.width);
    int tabAreaTop = this.tabNavigationBar.getRectangle().bottom();
    ScreenRectangle tabArea = new ScreenRectangle(0, tabAreaTop, this.width, this.height - this.layout.getFooterHeight() - tabAreaTop);
    this.tabManager.setTabArea(tabArea);
    this.layout.setHeaderHeight(tabAreaTop);
    this.layout.arrangeElements();
  }
  
  private void updateButtonStates() {
    if (this.serverData != null && this.playButton != null) {
      this.playButton.active = this.serverData.shouldPlayButtonBeActive();
      if (!this.playButton.active && this.serverData.state == RealmsServer.State.CLOSED)
        this.playButton.setTooltip(Tooltip.create(RealmsServer.WORLD_CLOSED_COMPONENT)); 
    } 
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int xm, int ym, float a) {
    super.extractRenderState(graphics, xm, ym, a);
    graphics.blit(RenderPipelines.GUI_TEXTURED, Screen.FOOTER_SEPARATOR, 0, this.height - this.layout.getFooterHeight() - 2, 0.0F, 0.0F, this.width, 2, 32, 2);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.tabNavigationBar.keyPressed(event))
      return true; 
    return super.keyPressed(event);
  }
  
  protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
    graphics.blit(RenderPipelines.GUI_TEXTURED, CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0.0F, 0.0F, this.width, this.layout.getHeaderHeight(), 16, 16);
    extractMenuBackground(graphics, 0, this.layout.getHeaderHeight(), this.width, this.height);
  }
  
  public void onClose() {
    if (this.serverData != null) {
      Tab tab = this.tabManager.getCurrentTab();
      if (tab instanceof RealmsConfigurationTab) {
        RealmsConfigurationTab realmsConfigurationTab = (RealmsConfigurationTab)tab;
        realmsConfigurationTab.onDeselected(this.serverData);
      } 
    } 
    this.minecraft.gui.setScreen(this.lastScreen);
    if (this.stateChanged)
      this.lastScreen.resetScreen(); 
  }
  
  public void fetchRegionData() {
    RealmsUtil.supplyAsync(RealmsClient::getPreferredRegionSelections, 
        
        RealmsUtil.openScreenAndLogOnFailure(this::createErrorScreen, "Couldn't get realms region data"))
      .thenAcceptAsync(regions -> {
          this.regions = regions;
          onRealmsDataFetched();
        }, this.minecraft);
  }
  
  public void fetchServerData(long realmId) {
    RealmsUtil.supplyAsync(client -> 
        client.getOwnRealm(realmId), 
        RealmsUtil.openScreenAndLogOnFailure(this::createErrorScreen, "Couldn't get own world"))
      .thenAcceptAsync(serverData -> {
          this.serverData = serverData;
          onRealmsDataFetched();
        }, this.minecraft);
  }
  
  private void onRealmsDataFetched() {
    if (this.serverData == null || this.regions == null)
      return; 
    this.regionServiceQuality.clear();
    for (RegionDataDto region : this.regions.regionData()) {
      if (region.region() != RealmsRegion.INVALID_REGION)
        this.regionServiceQuality.put(region.region(), region.serviceQuality()); 
    } 
    int focusedTabIndex = -1;
    if (this.tabNavigationBar != null)
      focusedTabIndex = this.tabNavigationBar.getTabs().indexOf(this.tabManager.getCurrentTab()); 
    if (this.tabNavigationBar != null)
      removeWidget(this.tabNavigationBar); 
    this.tabNavigationBar = addRenderableWidget(MenuTabBar.builder(this.tabManager, this.width)
        .addTabs(new Tab[] { new RealmsWorldsTab(this, Objects.<Minecraft>requireNonNull(this.minecraft), this.serverData), new RealmsPlayersTab(this, this.minecraft, this.serverData), new RealmsSubscriptionTab(this, this.minecraft, this.serverData), new RealmsSettingsTab(this, this.minecraft, this.serverData, this.regionServiceQuality) }).build());
    setFocused(this.tabNavigationBar);
    if (focusedTabIndex != -1)
      this.tabNavigationBar.selectTab(focusedTabIndex, false); 
    this.tabNavigationBar.setTabActiveState(3, !this.serverData.expired);
    if (this.serverData.expired) {
      this.tabNavigationBar.setTabTooltip(3, Tooltip.create(Component.translatable("mco.configure.world.settings.expired")));
    } else {
      this.tabNavigationBar.setTabTooltip(3, null);
    } 
    updateButtonStates();
    repositionElements();
  }
  
  public void saveSlotSettings(RealmsSlot slot) {
    RealmsSlot oldSlot = this.serverData.slots.get(Integer.valueOf(this.serverData.activeSlot));
    slot.options.templateId = oldSlot.options.templateId;
    slot.options.templateImage = oldSlot.options.templateImage;
    RealmsClient client = RealmsClient.getOrCreate();
    try {
      if (this.serverData.activeSlot != slot.slotId)
        throw new RealmsServiceException(RealmsError.CustomError.configurationError()); 
      client.updateSlot(this.serverData.id, slot.slotId, slot.options, slot.settings);
      this.serverData.slots.put(Integer.valueOf(this.serverData.activeSlot), slot);
      if (slot.options.gameMode != oldSlot.options.gameMode || slot.isHardcore() != oldSlot.isHardcore())
        RealmsMainScreen.refreshServerList(); 
      stateChanged();
    } catch (RealmsServiceException e) {
      LOGGER.error("Couldn't save slot settings", (Throwable)e);
      this.minecraft.gui.setScreen(new RealmsGenericErrorScreen(e, this));
      return;
    } 
    this.minecraft.gui.setScreen(this);
  }
  
  public void saveSettings(String name, String desc, RegionSelectionPreference preference, RealmsRegion region) {
    String description = StringUtil.isBlank(desc) ? "" : desc;
    String finalName = StringUtil.isBlank(name) ? "" : name;
    RealmsClient client = RealmsClient.getOrCreate();
    try {
      RealmsSlot realmsSlot = this.serverData.slots.get(Integer.valueOf(this.serverData.activeSlot));
      RealmsRegion regionSelection = (preference == RegionSelectionPreference.MANUAL) ? region : null;
      RegionSelectionPreferenceDto regionSelectionPreference = new RegionSelectionPreferenceDto(preference, regionSelection);
      client.updateConfiguration(this.serverData.id, finalName, description, regionSelectionPreference, realmsSlot.slotId, realmsSlot.options, realmsSlot.settings);
      this.serverData.regionSelectionPreference = regionSelectionPreference;
      this.serverData.name = name;
      this.serverData.motd = description;
      stateChanged();
    } catch (RealmsServiceException e) {
      LOGGER.error("Couldn't save settings", (Throwable)e);
      this.minecraft.gui.setScreen(new RealmsGenericErrorScreen(e, this));
      return;
    } 
    this.minecraft.gui.setScreen(this);
  }
  
  public void openTheWorld(boolean join) {
    RealmsConfigureWorldScreen screenWithKnownData = getNewScreenWithKnownData(this.serverData);
    this.minecraft.gui.setScreen(new RealmsLongRunningMcoTaskScreen(getNewScreen(), new LongRunningTask[] { new OpenServerTask(this.serverData, screenWithKnownData, join, this.minecraft) }));
  }
  
  public void closeTheWorld() {
    RealmsConfigureWorldScreen screenWithKnownData = getNewScreenWithKnownData(this.serverData);
    this.minecraft.gui.setScreen(new RealmsLongRunningMcoTaskScreen(getNewScreen(), new LongRunningTask[] { new CloseServerTask(this.serverData, screenWithKnownData) }));
  }
  
  public void stateChanged() {
    this.stateChanged = true;
    if (this.tabNavigationBar != null)
      for (Tab child : this.tabNavigationBar.getTabs()) {
        if (child instanceof RealmsConfigurationTab) {
          RealmsConfigurationTab tab = (RealmsConfigurationTab)child;
          tab.updateData(this.serverData);
        } 
      }  
  }
  
  public boolean invitePlayer(long serverId, String name) {
    RealmsClient client = RealmsClient.getOrCreate();
    try {
      List<PlayerInfo> players = client.invite(serverId, name);
      if (this.serverData != null) {
        this.serverData.players = players;
      } else {
        this.serverData = client.getOwnRealm(serverId);
      } 
      stateChanged();
    } catch (RealmsServiceException e) {
      LOGGER.error("Couldn't invite user", (Throwable)e);
      return false;
    } 
    return true;
  }
  
  public RealmsConfigureWorldScreen getNewScreen() {
    RealmsConfigureWorldScreen realmsConfigureWorldScreen = new RealmsConfigureWorldScreen(this.lastScreen, this.serverId);
    realmsConfigureWorldScreen.stateChanged = this.stateChanged;
    return realmsConfigureWorldScreen;
  }
  
  public RealmsConfigureWorldScreen getNewScreenWithKnownData(RealmsServer serverData) {
    RealmsConfigureWorldScreen realmsConfigureWorldScreen = new RealmsConfigureWorldScreen(this.lastScreen, this.serverId, serverData, this.regions);
    realmsConfigureWorldScreen.stateChanged = this.stateChanged;
    return realmsConfigureWorldScreen;
  }
}
