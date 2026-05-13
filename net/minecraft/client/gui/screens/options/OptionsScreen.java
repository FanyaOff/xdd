package net.minecraft.client.gui.screens.options;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;

public class OptionsScreen extends Screen implements HasGamemasterPermissionReaction, HasDifficultyReaction {
  private static final Component TITLE = Component.translatable("options.title");
  
  private static final Component SKIN_CUSTOMIZATION = Component.translatable("options.skinCustomisation");
  
  private static final Component SOUNDS = Component.translatable("options.sounds");
  
  private static final Component VIDEO = Component.translatable("options.video");
  
  public static final Component CONTROLS = Component.translatable("options.controls");
  
  private static final Component LANGUAGE = Component.translatable("options.language");
  
  private static final Component CHAT = Component.translatable("options.chat");
  
  private static final Component RESOURCEPACK = Component.translatable("options.resourcepack");
  
  private static final Component ACCESSIBILITY = Component.translatable("options.accessibility");
  
  private static final Component TELEMETRY = Component.translatable("options.telemetry");
  
  private static final Tooltip TELEMETRY_DISABLED_TOOLTIP = Tooltip.create(Component.translatable("options.telemetry.disabled"));
  
  private static final Component CREDITS_AND_ATTRIBUTION = Component.translatable("options.credits_and_attribution");
  
  private static final int COLUMNS = 2;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this, 61, 33);
  
  private final Screen lastScreen;
  
  private final Options options;
  
  private final boolean inWorld;
  
  private DifficultyButtons difficultyButtons;
  
  public OptionsScreen(Screen lastScreen, Options options, boolean inWorld) {
    super(TITLE);
    this.lastScreen = lastScreen;
    this.options = options;
    this.inWorld = inWorld;
  }
  
  protected void init() {
    LinearLayout header = this.layout.<LinearLayout>addToHeader(LinearLayout.vertical().spacing(8));
    header.addChild(new StringWidget(TITLE, this.font), LayoutSettings::alignHorizontallyCenter);
    LinearLayout subHeader = header.<LinearLayout>addChild(LinearLayout.horizontal()).spacing(8);
    subHeader.addChild(this.options.fov().createButton(this.minecraft.options));
    if (this.inWorld) {
      subHeader.addChild(createWorldOptionsButtonOrDifficultyButton(Objects.<Level>requireNonNull(this.minecraft.level)));
    } else {
      subHeader.addChild(createOnlineButton());
    } 
    GridLayout gridLayout = new GridLayout();
    gridLayout.defaultCellSetting().paddingHorizontal(4).paddingBottom(4).alignHorizontallyCenter();
    GridLayout.RowHelper helper = gridLayout.createRowHelper(2);
    helper.addChild(openScreenButton(SKIN_CUSTOMIZATION, () -> new SkinCustomizationScreen(this, this.options)));
    helper.addChild(openScreenButton(SOUNDS, () -> new SoundOptionsScreen(this, this.options)));
    helper.addChild(openScreenButton(VIDEO, () -> new VideoSettingsScreen(this, this.minecraft, this.options)));
    helper.addChild(openScreenButton(CONTROLS, () -> new ControlsScreen(this, this.options)));
    helper.addChild(openScreenButton(LANGUAGE, () -> new LanguageSelectScreen(this, this.options, this.minecraft.getLanguageManager())));
    helper.addChild(openScreenButton(CHAT, () -> new ChatOptionsScreen(this, this.options)));
    helper.addChild(openScreenButton(RESOURCEPACK, () -> new PackSelectionScreen(this.minecraft.getResourcePackRepository(), this::applyPacks, this.minecraft.getResourcePackDirectory(), Component.translatable("resourcePack.title"))));
    helper.addChild(openScreenButton(ACCESSIBILITY, () -> new AccessibilityOptionsScreen(this, this.options)));
    Button telemetryButton = helper.<Button>addChild(openScreenButton(TELEMETRY, () -> new TelemetryInfoScreen(this, this.options)));
    if (!this.minecraft.allowsTelemetry()) {
      telemetryButton.active = false;
      telemetryButton.setTooltip(TELEMETRY_DISABLED_TOOLTIP);
    } 
    helper.addChild(openScreenButton(CREDITS_AND_ATTRIBUTION, () -> new CreditsAndAttributionScreen(this)));
    this.layout.addToContents(gridLayout);
    this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
    OptionsScreen optionsScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  public Screen getLastScreen() {
    return this.lastScreen;
  }
  
  private void applyPacks(PackRepository packRepository) {
    this.options.updateResourcePacks(packRepository);
    this.minecraft.gui.setScreen(this);
  }
  
  private LayoutElement createOnlineButton() {
    return Button.builder(Component.translatable("options.online"), paramButton -> this.minecraft.gui.setScreen(new OnlineOptionsScreen(this, this.options))).bounds(this.width / 2 + 5, this.height / 6 - 12 + 24, 150, 20).build();
  }
  
  private LayoutElement createWorldOptionsButtonOrDifficultyButton(Level level) {
    if (!canShowWorldOptions()) {
      this.difficultyButtons = DifficultyButtons.create(this.minecraft, level, this);
      return this.difficultyButtons.layout();
    } 
    return Button.builder(Component.translatable("options.worldOptions.button"), paramButton -> this.minecraft.gui.setScreen(new WorldOptionsScreen(this, level))).build();
  }
  
  private boolean canShowWorldOptions() {
    if (this.minecraft.player == null)
      return false; 
    return (this.minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER) || 
      this.minecraft.player.chatAbilities().hasAnyRestrictions());
  }
  
  public void removed() {
    this.options.save();
  }
  
  private Button openScreenButton(Component message, Supplier<Screen> screenToScreen) {
    return Button.builder(message, paramButton -> this.minecraft.gui.setScreen(screenToScreen.get())).build();
  }
  
  public void onGamemasterPermissionChanged(boolean hasGamemasterPermission) {
    this.minecraft.gui.setScreen(new OptionsScreen(this.lastScreen, this.minecraft.options, true));
  }
  
  public void added() {
    if (this.difficultyButtons != null)
      this.difficultyButtons.refresh(this.minecraft); 
  }
  
  public void onDifficultyChanged() {
    if (this.difficultyButtons != null)
      this.difficultyButtons.refresh(this.minecraft); 
  }
}
