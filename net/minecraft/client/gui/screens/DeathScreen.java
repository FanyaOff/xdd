package net.minecraft.client.gui.screens;

import com.google.common.collect.Lists;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

public class DeathScreen extends Screen {
  private static final int TITLE_SCALE = 2;
  
  private static final Identifier DRAFT_REPORT_SPRITE = Identifier.withDefaultNamespace("icon/draft_report");
  
  private int delayTicker;
  
  private final Component causeOfDeath;
  
  private final boolean hardcore;
  
  private final LocalPlayer player;
  
  private final Component deathScore;
  
  private final List<Button> exitButtons = Lists.newArrayList();
  
  private Button exitToTitleButton;
  
  public DeathScreen(Component causeOfDeath, boolean hardcore, LocalPlayer player) {
    super(Component.translatable(hardcore ? "deathScreen.title.hardcore" : "deathScreen.title"));
    this.causeOfDeath = causeOfDeath;
    this.hardcore = hardcore;
    this.player = player;
    Component scoreValue = Component.literal(Integer.toString(player.getScore())).withStyle(ChatFormatting.YELLOW);
    this.deathScore = Component.translatable("deathScreen.score.value", new Object[] { scoreValue });
  }
  
  protected void init() {
    this.delayTicker = 0;
    this.exitButtons.clear();
    Component message = this.hardcore ? Component.translatable("deathScreen.spectate") : Component.translatable("deathScreen.respawn");
    this.exitButtons.add(addRenderableWidget(Button.builder(message, button -> {
              this.player.respawn();
              button.active = false;
            }).bounds(this.width / 2 - 100, this.height / 4 + 72, 200, 20).build()));
    this.exitToTitleButton = addRenderableWidget(Button.builder(Component.translatable("deathScreen.titleScreen"), button -> 
          this.minecraft.getReportingContext().draftReportHandled(this.minecraft, this, this::handleExitToTitleScreen, true))
        .bounds(this.width / 2 - 100, this.height / 4 + 96, 200, 20).build());
    this.exitButtons.add(this.exitToTitleButton);
    setButtonsActive(false);
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  private void handleExitToTitleScreen() {
    if (this.hardcore) {
      exitToTitleScreen();
      return;
    } 
    ConfirmScreen confirm = new TitleConfirmScreen(result -> {
          if (result) {
            exitToTitleScreen();
          } else {
            this.player.respawn();
            this.minecraft.gui.setScreen(null);
          } 
        }, Component.translatable("deathScreen.quit.confirm"), CommonComponents.EMPTY, Component.translatable("deathScreen.titleScreen"), Component.translatable("deathScreen.respawn"));
    this.minecraft.gui.setScreen(confirm);
    confirm.setDelay(20);
  }
  
  private void exitToTitleScreen() {
    if (this.minecraft.level != null)
      this.minecraft.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE); 
    this.minecraft.disconnectWithSavingScreen();
    this.minecraft.gui.setScreen(new TitleScreen());
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    visitText(graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR));
    if (this.exitToTitleButton != null && this.minecraft.getReportingContext().hasDraftReport())
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, DRAFT_REPORT_SPRITE, this.exitToTitleButton.getX() + this.exitToTitleButton.getWidth() - 17, this.exitToTitleButton.getY() + 3, 15, 15); 
  }
  
  private void visitText(ActiveTextCollector output) {
    ActiveTextCollector.Parameters normalParameters = output.defaultParameters();
    int middleLine = this.width / 2;
    output.defaultParameters(normalParameters.withScale(2.0F));
    output.accept(TextAlignment.CENTER, middleLine / 2, 30, this.title);
    output.defaultParameters(normalParameters);
    if (this.causeOfDeath != null)
      output.accept(TextAlignment.CENTER, middleLine, 85, this.causeOfDeath); 
    output.accept(TextAlignment.CENTER, middleLine, 100, this.deathScore);
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    extractDeathBackground(graphics, this.width, this.height);
  }
  
  private static void extractDeathBackground(GuiGraphicsExtractor graphics, int width, int height) {
    graphics.fillGradient(0, 0, width, height, 1615855616, -1602211792);
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    ActiveTextCollector.ClickableStyleFinder finder = new ActiveTextCollector.ClickableStyleFinder(getFont(), (int)event.x(), (int)event.y());
    visitText(finder);
    Style clickedStyle = finder.result();
    if (clickedStyle != null) {
      ClickEvent clickEvent = clickedStyle.getClickEvent();
      if (clickEvent instanceof ClickEvent.OpenUrl) {
        ClickEvent.OpenUrl openUrl = (ClickEvent.OpenUrl)clickEvent;
        return clickUrlAction(this.minecraft, this, openUrl.uri());
      } 
    } 
    return super.mouseClicked(event, doubleClick);
  }
  
  public boolean isPauseScreen() {
    return false;
  }
  
  public boolean isAllowedInPortal() {
    return true;
  }
  
  public void tick() {
    super.tick();
    this.delayTicker++;
    if (this.delayTicker == 20)
      setButtonsActive(true); 
  }
  
  private void setButtonsActive(boolean isActive) {
    for (Button button : this.exitButtons)
      button.active = isActive; 
  }
  
  public static class TitleConfirmScreen extends ConfirmScreen {
    public TitleConfirmScreen(BooleanConsumer callback, Component title, Component message, Component yesButton, Component noButton) {
      super(callback, title, message, yesButton, noButton);
    }
    
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      DeathScreen.extractDeathBackground(graphics, this.width, this.height);
    }
  }
}
