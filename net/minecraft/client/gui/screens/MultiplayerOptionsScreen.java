package net.minecraft.client.gui.screens;

import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.CommonLayouts;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;

public class MultiplayerOptionsScreen extends Screen {
  private static final int PORT_LOWER_BOUND = 1024;
  
  private static final int PORT_HIGHER_BOUND = 65535;
  
  private static final Component TITLE = Component.translatable("options.multiplayer.title");
  
  private static final Component ALLOW_COMMANDS_LABEL = Component.translatable("selectWorld.allowCommands");
  
  private static final Component GAME_MODE_LABEL = Component.translatable("selectWorld.gameMode");
  
  private static final Component PORT_INFO_TEXT = Component.translatable("lanServer.port");
  
  private static final Component PORT_UNAVAILABLE = Component.translatable("lanServer.port.unavailable", new Object[] { 1024, 65535 });
  
  private static final Component INVALID_PORT = Component.translatable("lanServer.port.invalid", new Object[] { 1024, 65535 });
  
  private static final Component NETWORK_HEADER = Component.translatable("menu.multiplayerOptions.network.header").withStyle(new ChatFormatting[] { ChatFormatting.UNDERLINE, ChatFormatting.BOLD });
  
  private static final Component OTHER_PLAYERS_HEADER = Component.translatable("menu.multiplayerOptions.otherPlayers.header").withStyle(new ChatFormatting[] { ChatFormatting.UNDERLINE, ChatFormatting.BOLD });
  
  private static final Component APPLY_CHANGES = Component.translatable("menu.multiplayerOptions.applyChanges");
  
  private static final Identifier INWORLD_MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final Screen lastScreen;
  
  private IntegratedServer.MultiplayerScope wantedMultiplayerScope = IntegratedServer.MultiplayerScope.OFF;
  
  private GameType gameMode = GameType.SURVIVAL;
  
  private boolean commands;
  
  private int port = HttpUtil.getAvailablePort();
  
  private boolean portValid = true;
  
  private Button applyChanges;
  
  private EditBox portEdit;
  
  private IntegratedServer.MultiplayerScope initialMultiplayerScope = IntegratedServer.MultiplayerScope.OFF;
  
  private GameType initialGameMode = GameType.SURVIVAL;
  
  private boolean initialCommands;
  
  public MultiplayerOptionsScreen(Screen lastScreen) {
    super(TITLE);
    this.lastScreen = lastScreen;
  }
  
  protected void init() {
    IntegratedServer singleplayerServer = this.minecraft.getSingleplayerServer();
    if (singleplayerServer == null) {
      onClose();
      return;
    } 
    this.layout.addTitleHeader(this.title, this.font);
    LinearLayout content = this.layout.<LinearLayout>addToContents(LinearLayout.vertical().spacing(8));
    content.defaultCellSetting().alignHorizontallyCenter();
    content.addChild(new StringWidget(NETWORK_HEADER, this.font));
    content.addChild(CycleButton.<IntegratedServer.MultiplayerScope>builder(IntegratedServer.MultiplayerScope::getDisplayName, singleplayerServer.getMultiplayerScope())
        .withValues(this.minecraft.getPlayerSocialManager().isFriendListEnabled() ? 
          IntegratedServer.MultiplayerScope.values() : 
          (IntegratedServer.MultiplayerScope[])Arrays.<IntegratedServer.MultiplayerScope>stream(IntegratedServer.MultiplayerScope.values()).filter(scope -> (scope != IntegratedServer.MultiplayerScope.ONLINE)).toArray(x$0 -> new IntegratedServer.MultiplayerScope[x$0]))
        
        .withTooltip(IntegratedServer.MultiplayerScope::getTooltip)
        .create(Component.translatable("menu.multiplayerOptions.network"), (paramCycleButton, value) -> {
            this.wantedMultiplayerScope = value;
            updateApplyChangesActiveState();
          }));
    this.initialMultiplayerScope = singleplayerServer.getMultiplayerScope();
    this.wantedMultiplayerScope = this.initialMultiplayerScope;
    this









      
      .applyChanges = Button.builder(APPLY_CHANGES, paramButton -> {
          this.minecraft.gui.setScreen(null);
          if (this.gameMode != this.initialGameMode)
            singleplayerServer.applyDefaultGameMode(this.gameMode); 
          if (this.commands != this.initialCommands)
            singleplayerServer.setCommandsAllowedForAllPlayers(this.commands); 
          if (this.wantedMultiplayerScope != this.initialMultiplayerScope)
            changeMultiplayerScope(singleplayerServer); 
        }).build();
    this.applyChanges.active = false;
    this.portEdit = new EditBox(this.font, PORT_INFO_TEXT);
    this.portEdit.setResponder(value -> {
          Component errorMessage = tryParsePort(value);
          this.portEdit.setHint(Component.literal("" + this.port));
          if (errorMessage == null) {
            this.portValid = true;
            this.portEdit.setTextColor(-2039584);
            this.portEdit.setTooltip(null);
          } else {
            this.portValid = false;
            this.portEdit.setTextColor(-2142128);
            this.portEdit.setTooltip(Tooltip.create(errorMessage));
          } 
          updateApplyChangesActiveState();
        });
    this.portEdit.setHint(Component.literal("" + this.port));
    content.addChild(CommonLayouts.labeledElement(this.font, this.portEdit, PORT_INFO_TEXT));
    content.addChild(new StringWidget(OTHER_PLAYERS_HEADER, this.font));
    LinearLayout otherPlayerSettings = content.<LinearLayout>addChild(LinearLayout.horizontal().spacing(8));
    otherPlayerSettings.defaultCellSetting().alignHorizontallyCenter();
    GameType forcedGameMode = singleplayerServer.getForcedGameType();
    this.gameMode = (forcedGameMode != null) ? forcedGameMode : singleplayerServer.getDefaultGameType();
    this.initialGameMode = this.gameMode;
    otherPlayerSettings.addChild(CycleButton.<GameType>builder(GameType::getShortDisplayName, this.gameMode)
        .withValues(GameType.SURVIVAL, GameType.SPECTATOR, GameType.CREATIVE, GameType.ADVENTURE)
        .create(GAME_MODE_LABEL, (paramCycleButton, value) -> {
            this.gameMode = value;
            updateApplyChangesActiveState();
          }));
    this
      
      .commands = singleplayerServer.isPublished() ? singleplayerServer.getPlayerList().isAllowCommandsForAllPlayers() : singleplayerServer.getWorldData().isAllowCommands();
    this.initialCommands = this.commands;
    otherPlayerSettings.addChild(CycleButton.onOffBuilder(this.commands).create(ALLOW_COMMANDS_LABEL, (paramCycleButton, value) -> {
            this.commands = value;
            updateApplyChangesActiveState();
          }));
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    footer.addChild(this.applyChanges);
    footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, paramButton -> onClose()).build());
    this.layout.visitWidgets(this::addRenderableWidget);
    repositionElements();
  }
  
  private void changeMultiplayerScope(IntegratedServer singleplayerServer) {
    switch (this.wantedMultiplayerScope) {
      case OFF:
        if (singleplayerServer.unpublishServer()) {
          sendPublishMessage(Component.translatable("menu.multiplayerOptions.publish.stopped"));
          this.minecraft.getPlayerSocialManager().getPresenceHandler().clearInvites();
        } 
        break;
      case LAN:
        if (singleplayerServer.unpublishServer()) {
          sendPublishMessage(Component.translatable("menu.multiplayerOptions.publish.stopped"));
          this.minecraft.getPlayerSocialManager().getPresenceHandler().clearInvites();
        } 
        publish(singleplayerServer, IntegratedServer.MultiplayerScope.LAN);
        break;
      case ONLINE:
        if (singleplayerServer.unpublishServer()) {
          sendPublishMessage(Component.translatable("menu.multiplayerOptions.publish.stopped"));
          this.minecraft.getPlayerSocialManager().getPresenceHandler().clearInvites();
        } 
        publish(singleplayerServer, IntegratedServer.MultiplayerScope.ONLINE);
        break;
    } 
    this.minecraft.getPlayerSocialManager().getPresenceHandler().tryUpdatePresence();
  }
  
  private void updateApplyChangesActiveState() {
    if (this.applyChanges != null)
      this.applyChanges.active = (this.portValid && hasSettingsChanges()); 
  }
  
  private boolean hasSettingsChanges() {
    return (this.wantedMultiplayerScope != this.initialMultiplayerScope || this.gameMode != this.initialGameMode || this.commands != this.initialCommands);
  }
  
  private void publish(IntegratedServer singleplayerServer, IntegratedServer.MultiplayerScope scope) {
    String key = (scope == IntegratedServer.MultiplayerScope.LAN) ? 
      "menu.multiplayerOptions.publish.started.lan" : 
      "menu.multiplayerOptions.publish.started.online";
    if (singleplayerServer.isPublished()) {
      singleplayerServer.setMultiplayerScope(scope);
      sendPublishMessage(Component.translatable(key, new Object[] { ComponentUtils.copyOnClickText(String.valueOf(singleplayerServer.getPort())) }));
    } else {
      boolean published = singleplayerServer.publishServer(this.gameMode, this.commands, this.port);
      Component message = published ? 
        Component.translatable(key, new Object[] { ComponentUtils.copyOnClickText(String.valueOf(this.port)) }) : Component.translatable("commands.publish.failed");
      if (published)
        singleplayerServer.setMultiplayerScope(scope); 
      sendPublishMessage(message);
    } 
  }
  
  private void sendPublishMessage(Component message) {
    this.minecraft.gui.hud.getChat().addClientSystemMessage(message);
    this.minecraft.getNarrator().saySystemQueued(message);
    this.minecraft.updateTitle();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  private Component tryParsePort(String value) {
    if (value.isBlank()) {
      this.port = HttpUtil.getAvailablePort();
      return null;
    } 
    try {
      this.port = Integer.parseInt(value);
      if (this.port < 1024 || this.port > 65535)
        return INVALID_PORT; 
      if (!HttpUtil.isPortAvailable(this.port))
        return PORT_UNAVAILABLE; 
      return null;
    } catch (NumberFormatException e) {
      this.port = HttpUtil.getAvailablePort();
      return INVALID_PORT;
    } 
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractBackground(graphics, mouseX, mouseY, a);
    Identifier headerSeparator = (this.minecraft.level == null) ? Screen.HEADER_SEPARATOR : Screen.INWORLD_HEADER_SEPARATOR;
    Identifier footerSeparator = (this.minecraft.level == null) ? Screen.FOOTER_SEPARATOR : Screen.INWORLD_FOOTER_SEPARATOR;
    graphics.blit(RenderPipelines.GUI_TEXTURED, headerSeparator, 0, this.layout.getHeaderHeight() - 2, 0.0F, 0.0F, this.width, 2, 32, 2);
    graphics.blit(RenderPipelines.GUI_TEXTURED, footerSeparator, 0, this.height - this.layout.getFooterHeight() - 2, 0.0F, 0.0F, this.width, 2, 32, 2);
    graphics.blit(RenderPipelines.GUI_TEXTURED, INWORLD_MENU_LIST_BACKGROUND, 0, this.layout.getHeaderHeight(), (float)this.width, (float)(this.height - this.layout.getFooterHeight()), this.width, this.layout.getContentHeight() - 2, 32, 32);
  }
}
