package net.minecraft.client.gui.screens;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ConfirmScreen extends Screen {
  private final Component message;
  
  protected final LinearLayout layout = LinearLayout.vertical().spacing(8);
  
  protected Component yesButtonComponent;
  
  protected Component noButtonComponent;
  
  protected Button yesButton;
  
  protected Button noButton;
  
  private int delayTicker;
  
  protected final BooleanConsumer callback;
  
  public ConfirmScreen(BooleanConsumer callback, Component title, Component message) {
    this(callback, title, message, CommonComponents.GUI_YES, CommonComponents.GUI_NO);
  }
  
  public ConfirmScreen(BooleanConsumer callback, Component title, Component message, Component yesButtonComponent, Component noButtonComponent) {
    super(title);
    this.callback = callback;
    this.message = message;
    this.yesButtonComponent = yesButtonComponent;
    this.noButtonComponent = noButtonComponent;
  }
  
  public Component getNarrationMessage() {
    return CommonComponents.joinForNarration(super.getNarrationMessage(), this.message);
  }
  
  protected void init() {
    super.init();
    this.layout.defaultCellSetting().alignHorizontallyCenter();
    this.layout.addChild(new StringWidget(this.title, this.font));
    this.layout.addChild(new MultiLineTextWidget(this.message, this.font).setMaxWidth(this.width - 50).setMaxRows(15).setCentered(true));
    addAdditionalText();
    LinearLayout buttonLayout = this.layout.<LinearLayout>addChild(LinearLayout.horizontal().spacing(4));
    buttonLayout.defaultCellSetting().paddingTop(16);
    addButtons(buttonLayout);
    this.layout.visitWidgets(this::addRenderableWidget);
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    FrameLayout.centerInRectangle(this.layout, getRectangle());
  }
  
  protected void addAdditionalText() {}
  
  protected void addButtons(LinearLayout buttonLayout) {
    this.yesButton = buttonLayout.<Button>addChild(Button.builder(this.yesButtonComponent, button -> this.callback.accept(true)).build());
    this.noButton = buttonLayout.<Button>addChild(Button.builder(this.noButtonComponent, button -> this.callback.accept(false)).build());
  }
  
  public void setDelay(int delay) {
    this.delayTicker = delay;
    this.yesButton.active = false;
    this.noButton.active = false;
  }
  
  public void tick() {
    super.tick();
    if (--this.delayTicker == 0) {
      this.yesButton.active = true;
      this.noButton.active = true;
    } 
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.delayTicker <= 0 && event.isEscape()) {
      this.callback.accept(false);
      return true;
    } 
    return super.keyPressed(event);
  }
}
