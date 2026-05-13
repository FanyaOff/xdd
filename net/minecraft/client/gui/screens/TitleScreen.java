package net.minecraft.client.gui.screens;

import com.mojang.authlib.minecraft.BanDetails;
import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommonButtons;
import net.minecraft.client.gui.components.FriendsButton;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.friends.FriendsOverlayScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Panorama;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.slf4j.Logger;

public class TitleScreen extends Screen {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Component TITLE = Component.translatable("narrator.screen.title");
  
  private static final Component COPYRIGHT_TEXT = Component.translatable("title.credits");
  
  private static final String DEMO_LEVEL_ID = "Demo_World";
  
  private SplashRenderer splash;
  
  private RealmsNotificationsScreen realmsNotificationsScreen;
  
  private FriendsButton friends;
  
  private boolean fading;
  
  private long fadeInStart;
  
  private final LogoRenderer logoRenderer;
  
  public TitleScreen() {
    this(false);
  }
  
  public TitleScreen(boolean fading) {
    this(fading, null);
  }
  
  public TitleScreen(boolean fading, LogoRenderer logoRenderer) {
    super(TITLE);
    this.fading = fading;
    this.logoRenderer = Objects.<LogoRenderer>requireNonNullElseGet(logoRenderer, () -> new LogoRenderer(false));
  }
  
  private boolean realmsNotificationsEnabled() {
    return (this.realmsNotificationsScreen != null);
  }
  
  public void tick() {
    if (realmsNotificationsEnabled())
      this.realmsNotificationsScreen.tick(); 
    if (this.minecraft.getPlayerSocialManager().isFriendListEnabled() && this.friends != null)
      this.friends.refreshIncomingRequestCount(); 
  }
  
  public static void registerTextures(TextureManager textureManager) {
    textureManager.registerForNextReload(LogoRenderer.MINECRAFT_LOGO);
    textureManager.registerForNextReload(LogoRenderer.MINECRAFT_EDITION);
    textureManager.registerForNextReload(Panorama.PANORAMA_OVERLAY);
  }
  
  public boolean isPauseScreen() {
    return false;
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  protected void init() {
    if (this.splash == null)
      this.splash = this.minecraft.gui.splashManager().getSplash(); 
    int copyrightWidth = this.font.width(COPYRIGHT_TEXT);
    int copyrightX = this.width - copyrightWidth - 2;
    int spacing = 24;
    int topPos = this.height / 4 + 48;
    if (this.minecraft.isDemo()) {
      topPos = createDemoMenuOptions(topPos, 24);
    } else {
      topPos = createNormalMenuOptions(topPos, 24);
    } 
    topPos = createTestWorldButton(topPos, 24);
    boolean friendsListEnabled = this.minecraft.getPlayerSocialManager().isFriendListEnabled();
    boolean showFriendsListButton = showFriendsListButton(friendsListEnabled);
    int numberOfButtons = showFriendsListButton ? 3 : 2;
    int currentButton = 0;
    topPos += 24;
    if (showFriendsListButton) {
      this.friends = addRenderableWidget(CommonButtons.friends(20, paramButton -> 
            OnlineOptionsScreen.confirmFriendsListEnabled(this.minecraft, () -> 
              this.minecraft.gui.setScreen(new FriendsOverlayScreen(this)), this)));
      this.friends.setPosition(getHorizontalPosition(++currentButton, numberOfButtons, 20), topPos);
    } 
    SpriteIconButton language = addRenderableWidget(CommonButtons.language(20, paramButton -> this.minecraft.gui.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), true));
    language.setPosition(getHorizontalPosition(++currentButton, numberOfButtons, 20), topPos);
    SpriteIconButton accessibility = addRenderableWidget(CommonButtons.accessibility(20, paramButton -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), true));
    accessibility.setPosition(getHorizontalPosition(++currentButton, numberOfButtons, 20), topPos);
    topPos += 24;
    addRenderableWidget(Button.builder(Component.translatable("menu.options"), paramButton -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, false))).bounds(this.width / 2 - 100, topPos, 98, 20).build());
    addRenderableWidget(Button.builder(Component.translatable("menu.quit"), paramButton -> this.minecraft.stop()).bounds(this.width / 2 + 2, topPos, 98, 20).build());
    addRenderableWidget(new PlainTextButton(copyrightX, this.height - 10, copyrightWidth, 10, COPYRIGHT_TEXT, paramButton -> this.minecraft.gui.setScreen(new CreditsAndAttributionScreen(this)), this.font));
    if (this.realmsNotificationsScreen == null)
      this.realmsNotificationsScreen = new RealmsNotificationsScreen(); 
    if (realmsNotificationsEnabled())
      this.realmsNotificationsScreen.init(this.width, this.height); 
  }
  
  private boolean showFriendsListButton(boolean friendsListEnabled) {
    return (friendsListEnabled || !this.minecraft.options.skipFriendsListPromo);
  }
  
  private int getHorizontalPosition(int currentButton, int numberOfButtons, int buttonWidth) {
    int totalWidth = numberOfButtons * buttonWidth + (numberOfButtons - 1) * 4;
    return this.width / 2 - totalWidth / 2 + (currentButton - 1) * (buttonWidth + 4);
  }
  
  private int createTestWorldButton(int topPos, int spacing) {
    if (SharedConstants.IS_RUNNING_IN_IDE)
      addRenderableWidget(Button.builder(
            Component.literal("Create Test World"), paramButton -> 
            CreateWorldScreen.testWorld(this.minecraft, () -> this.minecraft.gui.setScreen(this)))
          .bounds(this.width / 2 - 100, topPos += spacing, 200, 20).build()); 
    return topPos;
  }
  
  private int createNormalMenuOptions(int topPos, int spacing) {
    addRenderableWidget(Button.builder(Component.translatable("menu.singleplayer"), paramButton -> this.minecraft.gui.setScreen(new SelectWorldScreen(this))).bounds(this.width / 2 - 100, topPos, 200, 20).build());
    Component multiplayerDisabledReason = getMultiplayerDisabledReason();
    boolean multiplayerAllowed = (multiplayerDisabledReason == null);
    Tooltip tooltip = (multiplayerDisabledReason != null) ? Tooltip.create(multiplayerDisabledReason) : null;
    ((Button)addRenderableWidget(Button.builder(Component.translatable("menu.multiplayer"), button -> {
            Screen screen = this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this);
            this.minecraft.gui.setScreen(screen);
          }).bounds(this.width / 2 - 100, topPos += spacing, 200, 20).tooltip(tooltip).build())).active = multiplayerAllowed;
    ((Button)addRenderableWidget(Button.builder(Component.translatable("menu.online"), paramButton -> this.minecraft.gui.setScreen(new RealmsMainScreen(this))).bounds(this.width / 2 - 100, topPos += spacing, 200, 20).tooltip(tooltip).build())).active = multiplayerAllowed;
    return topPos;
  }
  
  private Component getMultiplayerDisabledReason() {
    if (this.minecraft.allowsMultiplayer())
      return null; 
    if (this.minecraft.isNameBanned())
      return Component.translatable("title.multiplayer.disabled.banned.name"); 
    BanDetails multiplayerBan = this.minecraft.multiplayerBan();
    if (multiplayerBan != null) {
      if (multiplayerBan.expires() != null)
        return Component.translatable("title.multiplayer.disabled.banned.temporary"); 
      return Component.translatable("title.multiplayer.disabled.banned.permanent");
    } 
    return Component.translatable("title.multiplayer.disabled");
  }
  
  private int createDemoMenuOptions(int topPos, int spacing) {
    boolean demoWorldPresent = checkDemoWorldPresence();
    addRenderableWidget(Button.builder(Component.translatable("menu.playdemo"), button -> {
            if (demoWorldPresent) {
              this.minecraft.createWorldOpenFlows().openWorld("Demo_World", () -> this.minecraft.gui.setScreen(this));
            } else {
              this.minecraft.createWorldOpenFlows().createFreshLevel("Demo_World", MinecraftServer.DEMO_SETTINGS, WorldOptions.DEMO_OPTIONS, WorldPresets::createNormalWorldDimensions, this);
            } 
          }).bounds(this.width / 2 - 100, topPos, 200, 20).build());
    Button resetDemoButton = addRenderableWidget(Button.builder(Component.translatable("menu.resetdemo"), button -> {
            LevelStorageSource levelSource = this.minecraft.getLevelSource();
            try (LevelStorageSource.LevelStorageAccess levelAccess = levelSource.createAccess("Demo_World")) {
              if (levelAccess.hasWorldData())
                this.minecraft.gui.setScreen(new ConfirmScreen(this::confirmDemo, 
                      Component.translatable("selectWorld.deleteQuestion"), 
                      Component.translatable("selectWorld.deleteWarning", new Object[] { MinecraftServer.DEMO_SETTINGS.levelName() }), Component.translatable("selectWorld.deleteButton"), CommonComponents.GUI_CANCEL)); 
            } catch (IOException e) {
              SystemToast.onWorldAccessFailure(this.minecraft, "Demo_World");
              LOGGER.warn("Failed to access demo world", (Throwable)e);
            } 
          }).bounds(this.width / 2 - 100, topPos += spacing, 200, 20).build());
    resetDemoButton.active = demoWorldPresent;
    return topPos;
  }
  
  private boolean checkDemoWorldPresence() {
    try (LevelStorageSource.LevelStorageAccess levelSource = this.minecraft.getLevelSource().createAccess("Demo_World")) {
      return levelSource.hasWorldData();
    } catch (IOException e) {
      SystemToast.onWorldAccessFailure(this.minecraft, "Demo_World");
      LOGGER.warn("Failed to read demo world data", (Throwable)e);
      return false;
    } 
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (this.fadeInStart == 0L && this.fading)
      this.fadeInStart = Util.getMillis(); 
    float widgetFade = 1.0F;
    if (this.fading) {
      float fade = (float)(Util.getMillis() - this.fadeInStart) / 2000.0F;
      if (fade > 1.0F) {
        this.fading = false;
      } else {
        fade = Mth.clamp(fade, 0.0F, 1.0F);
        widgetFade = Mth.clampedMap(fade, 0.5F, 1.0F, 0.0F, 1.0F);
      } 
      fadeWidgets(widgetFade);
    } 
    extractPanorama(graphics, a);
    super.extractRenderState(graphics, mouseX, mouseY, a);
    this.logoRenderer.extractRenderState(graphics, this.width, this.logoRenderer.keepLogoThroughFade() ? 1.0F : widgetFade);
    if (this.splash != null && !this.minecraft.options.hideSplashTexts().get())
      this.splash.extractRenderState(graphics, this.width, this.font, widgetFade); 
    String versionString = "Minecraft " + SharedConstants.getCurrentVersion().name();
    if (this.minecraft.isDemo())
      versionString = versionString + " Demo"; 
    if (Minecraft.checkModStatus().shouldReportAsModified())
      versionString = versionString + versionString; 
    graphics.text(this.font, versionString, 2, this.height - 10, ARGB.white(widgetFade));
    if (realmsNotificationsEnabled() && widgetFade >= 1.0F)
      this.realmsNotificationsScreen.extractRenderState(graphics, mouseX, mouseY, a); 
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {}
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (super.mouseClicked(event, doubleClick))
      return true; 
    if (realmsNotificationsEnabled() && this.realmsNotificationsScreen.mouseClicked(event, doubleClick))
      return true; 
    return false;
  }
  
  public void removed() {
    if (this.realmsNotificationsScreen != null)
      this.realmsNotificationsScreen.removed(); 
  }
  
  public void added() {
    super.added();
    if (this.realmsNotificationsScreen != null)
      this.realmsNotificationsScreen.added(); 
  }
  
  private void confirmDemo(boolean result) {
    if (result)
      try (LevelStorageSource.LevelStorageAccess levelSource = this.minecraft.getLevelSource().createAccess("Demo_World")) {
        levelSource.deleteLevel();
      } catch (IOException e) {
        SystemToast.onWorldDeleteFailure(this.minecraft, "Demo_World");
        LOGGER.warn("Failed to delete demo world", (Throwable)e);
      }  
    this.minecraft.gui.setScreen(this);
  }
  
  public boolean canInterruptWithAnotherScreen() {
    return true;
  }
}
