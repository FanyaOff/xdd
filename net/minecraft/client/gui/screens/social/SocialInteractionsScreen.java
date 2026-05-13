package net.minecraft.client.gui.screens.social;

import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonLinks;

public class SocialInteractionsScreen extends Screen {
  private static final Component TITLE = Component.translatable("gui.socialInteractions.title");
  
  private static final Identifier BACKGROUND_SPRITE = Identifier.withDefaultNamespace("social_interactions/background");
  
  private static final Identifier SEARCH_SPRITE = Identifier.withDefaultNamespace("icon/search");
  
  private static final Component TAB_ALL = Component.translatable("gui.socialInteractions.tab_all");
  
  private static final Component TAB_HIDDEN = Component.translatable("gui.socialInteractions.tab_hidden");
  
  private static final Component TAB_BLOCKED = Component.translatable("gui.socialInteractions.tab_blocked");
  
  private static final Component TAB_ALL_SELECTED = TAB_ALL.plainCopy().withStyle(ChatFormatting.UNDERLINE);
  
  private static final Component TAB_HIDDEN_SELECTED = TAB_HIDDEN.plainCopy().withStyle(ChatFormatting.UNDERLINE);
  
  private static final Component TAB_BLOCKED_SELECTED = TAB_BLOCKED.plainCopy().withStyle(ChatFormatting.UNDERLINE);
  
  private static final Component SEARCH_HINT = Component.translatable("gui.socialInteractions.search_hint").withStyle(EditBox.SEARCH_HINT_STYLE);
  
  private static final Component EMPTY_SEARCH = Component.translatable("gui.socialInteractions.search_empty").withStyle(ChatFormatting.GRAY);
  
  private static final Component EMPTY_HIDDEN = Component.translatable("gui.socialInteractions.empty_hidden").withStyle(ChatFormatting.GRAY);
  
  private static final Component EMPTY_BLOCKED = Component.translatable("gui.socialInteractions.empty_blocked").withStyle(ChatFormatting.GRAY);
  
  private static final Component BLOCKING_HINT = Component.translatable("gui.socialInteractions.blocking_hint");
  
  private static final int BG_BORDER_SIZE = 8;
  
  private static final int BG_WIDTH = 236;
  
  private static final int SEARCH_HEIGHT = 16;
  
  private static final int MARGIN_Y = 64;
  
  public static final int SEARCH_START = 72;
  
  public static final int LIST_START = 88;
  
  private static final int IMAGE_WIDTH = 238;
  
  private static final int BUTTON_HEIGHT = 20;
  
  private static final int ITEM_HEIGHT = 36;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final Screen lastScreen;
  
  private SocialInteractionsPlayerList socialInteractionsPlayerList;
  
  private EditBox searchBox;
  
  private String lastSearch = "";
  
  private Page page = Page.ALL;
  
  private Button allButton;
  
  private Button hiddenButton;
  
  private Button blockedButton;
  
  private Button blockingHintButton;
  
  private Component serverLabel;
  
  private int playerCount;
  
  public SocialInteractionsScreen() {
    this(null);
  }
  
  public SocialInteractionsScreen(Screen lastScreen) {
    super(TITLE);
    this.lastScreen = lastScreen;
    updateServerLabel(Minecraft.getInstance());
  }
  
  private int windowHeight() {
    return Math.max(52, this.height - 128 - 16);
  }
  
  private int listEnd() {
    return 80 + windowHeight() - 8;
  }
  
  private int marginX() {
    return (this.width - 238) / 2;
  }
  
  public Component getNarrationMessage() {
    if (this.serverLabel != null)
      return CommonComponents.joinForNarration(new Component[] { super.getNarrationMessage(), this.serverLabel }); 
    return super.getNarrationMessage();
  }
  
  protected void init() {
    this.layout.addTitleHeader(TITLE, this.font);
    this.socialInteractionsPlayerList = new SocialInteractionsPlayerList(this, this.minecraft, this.width, listEnd() - 88, 88, 36);
    int buttonWidth = this.socialInteractionsPlayerList.getRowWidth() / 3;
    int buttonLeft = this.socialInteractionsPlayerList.getRowLeft();
    int buttonRight = this.socialInteractionsPlayerList.getRowRight();
    this.allButton = addRenderableWidget(Button.builder(TAB_ALL, button -> showPage(Page.ALL)).bounds(buttonLeft, 45, buttonWidth, 20).build());
    this.hiddenButton = addRenderableWidget(Button.builder(TAB_HIDDEN, button -> showPage(Page.HIDDEN)).bounds((buttonLeft + buttonRight - buttonWidth) / 2 + 1, 45, buttonWidth, 20).build());
    this.blockedButton = addRenderableWidget(Button.builder(TAB_BLOCKED, button -> showPage(Page.BLOCKED)).bounds(buttonRight - buttonWidth + 1, 45, buttonWidth, 20).build());
    String oldEdit = (this.searchBox != null) ? this.searchBox.getValue() : "";
    this.searchBox = addRenderableWidget(new EditBox(this.font, marginX() + 28, 74, 200, 15, SEARCH_HINT) {
          protected MutableComponent createNarrationMessage() {
            if (!SocialInteractionsScreen.this.searchBox.getValue().isEmpty() && SocialInteractionsScreen.this.socialInteractionsPlayerList.isEmpty())
              return super.createNarrationMessage().append(", ").append(SocialInteractionsScreen.EMPTY_SEARCH); 
            return super.createNarrationMessage();
          }
        });
    this.searchBox.setMaxLength(16);
    this.searchBox.setVisible(true);
    this.searchBox.setTextColor(-1);
    this.searchBox.setValue(oldEdit);
    this.searchBox.setHint(SEARCH_HINT);
    this.searchBox.setResponder(this::checkSearchStringUpdate);
    this.blockingHintButton = addRenderableWidget(Button.builder(BLOCKING_HINT, ConfirmLinkScreen.confirmLink(this, CommonLinks.BLOCKING_HELP))
        .bounds(this.width / 2 - 100, 64 + windowHeight(), 200, 20)
        .build());
    addWidget(this.socialInteractionsPlayerList);
    showPage(this.page);
    this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
    SocialInteractionsScreen socialInteractionsScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  public void added() {
    if (this.socialInteractionsPlayerList != null)
      this.socialInteractionsPlayerList.refreshHasDraftReport(); 
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    this.socialInteractionsPlayerList.updateSizeAndPosition(this.width, listEnd() - 88, 88);
    this.searchBox.setPosition(marginX() + 28, 74);
    int buttonLeft = this.socialInteractionsPlayerList.getRowLeft();
    int buttonRight = this.socialInteractionsPlayerList.getRowRight();
    int buttonWidth = this.socialInteractionsPlayerList.getRowWidth() / 3;
    this.allButton.setPosition(buttonLeft, 45);
    this.hiddenButton.setPosition((buttonLeft + buttonRight - buttonWidth) / 2 + 1, 45);
    this.blockedButton.setPosition(buttonRight - buttonWidth + 1, 45);
    this.blockingHintButton.setPosition(this.width / 2 - 100, 64 + windowHeight());
  }
  
  protected void setInitialFocus() {
    setInitialFocus(this.searchBox);
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  private void showPage(Page page) {
    Collection<UUID> onlinePlayerIds;
    Set<UUID> hiddenPlayers;
    PlayerSocialManager socialManager;
    Set<UUID> blockedPlayers;
    this.page = page;
    this.allButton.setMessage(TAB_ALL);
    this.hiddenButton.setMessage(TAB_HIDDEN);
    this.blockedButton.setMessage(TAB_BLOCKED);
    boolean isEmpty = false;
    switch (page.ordinal()) {
      case 0:
        this.allButton.setMessage(TAB_ALL_SELECTED);
        onlinePlayerIds = this.minecraft.player.connection.getOnlinePlayerIds();
        this.socialInteractionsPlayerList.updatePlayerList(onlinePlayerIds, this.socialInteractionsPlayerList.scrollAmount(), true);
        break;
      case 1:
        this.hiddenButton.setMessage(TAB_HIDDEN_SELECTED);
        hiddenPlayers = this.minecraft.getPlayerSocialManager().getHiddenPlayers();
        isEmpty = hiddenPlayers.isEmpty();
        this.socialInteractionsPlayerList.updatePlayerList(hiddenPlayers, this.socialInteractionsPlayerList.scrollAmount(), false);
        break;
      case 2:
        this.blockedButton.setMessage(TAB_BLOCKED_SELECTED);
        socialManager = this.minecraft.getPlayerSocialManager();
        Objects.requireNonNull(socialManager);
        blockedPlayers = (Set<UUID>)this.minecraft.player.connection.getOnlinePlayerIds().stream().filter(socialManager::isBlocked).collect(Collectors.toSet());
        isEmpty = blockedPlayers.isEmpty();
        this.socialInteractionsPlayerList.updatePlayerList(blockedPlayers, this.socialInteractionsPlayerList.scrollAmount(), false);
        break;
    } 
    GameNarrator narrator = this.minecraft.getNarrator();
    if (!this.searchBox.getValue().isEmpty() && this.socialInteractionsPlayerList.isEmpty() && !this.searchBox.isFocused()) {
      narrator.saySystemNow(EMPTY_SEARCH);
    } else if (isEmpty) {
      if (page == Page.HIDDEN) {
        narrator.saySystemNow(EMPTY_HIDDEN);
      } else if (page == Page.BLOCKED) {
        narrator.saySystemNow(EMPTY_BLOCKED);
      } 
    } 
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractBackground(graphics, mouseX, mouseY, a);
    int marginX = marginX() + 3;
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND_SPRITE, marginX, 64, 236, windowHeight() + 16);
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SEARCH_SPRITE, marginX + 10, 76, 12, 12);
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    updateServerLabel(this.minecraft);
    if (this.serverLabel != null)
      graphics.text(this.minecraft.font, this.serverLabel, marginX() + 8, 35, -1); 
    if (!this.socialInteractionsPlayerList.isEmpty()) {
      this.socialInteractionsPlayerList.extractRenderState(graphics, mouseX, mouseY, a);
    } else if (!this.searchBox.getValue().isEmpty()) {
      graphics.centeredText(this.minecraft.font, EMPTY_SEARCH, this.width / 2, (72 + listEnd()) / 2, -1);
    } else if (this.page == Page.HIDDEN) {
      graphics.centeredText(this.minecraft.font, EMPTY_HIDDEN, this.width / 2, (72 + listEnd()) / 2, -1);
    } else if (this.page == Page.BLOCKED) {
      graphics.centeredText(this.minecraft.font, EMPTY_BLOCKED, this.width / 2, (72 + listEnd()) / 2, -1);
    } 
    this.blockingHintButton.visible = (this.page == Page.BLOCKED);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (!this.searchBox.isFocused() && this.minecraft.options.keySocialInteractions.matches(event)) {
      onClose();
      return true;
    } 
    return super.keyPressed(event);
  }
  
  public boolean isPauseScreen() {
    return false;
  }
  
  private void checkSearchStringUpdate(String searchText) {
    searchText = searchText.toLowerCase(Locale.ROOT);
    if (!searchText.equals(this.lastSearch)) {
      this.socialInteractionsPlayerList.setFilter(searchText);
      this.lastSearch = searchText;
      showPage(this.page);
    } 
  }
  
  private void updateServerLabel(Minecraft minecraft) {
    int playerCount = minecraft.getConnection().getOnlinePlayers().size();
    if (this.playerCount != playerCount) {
      String serverName = "";
      ServerData currentServer = minecraft.getCurrentServer();
      if (minecraft.isLocalServer()) {
        serverName = minecraft.getSingleplayerServer().getMotd();
      } else if (currentServer != null) {
        serverName = currentServer.name;
      } 
      if (playerCount > 1) {
        this.serverLabel = Component.translatable("gui.socialInteractions.server_label.multiple", new Object[] { serverName, playerCount });
      } else {
        this.serverLabel = Component.translatable("gui.socialInteractions.server_label.single", new Object[] { serverName, playerCount });
      } 
      this.playerCount = playerCount;
    } 
  }
  
  public void onAddPlayer(PlayerInfo info) {
    this.socialInteractionsPlayerList.addPlayer(info, this.page);
  }
  
  public void onRemovePlayer(UUID id) {
    this.socialInteractionsPlayerList.removePlayer(id);
  }
  
  public enum Page {
    ALL, HIDDEN, BLOCKED;
  }
}
