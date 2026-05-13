package net.minecraft.client.gui.screens.dialog;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class WaitingForResponseScreen extends Screen {
  private static final Component TITLE = Component.translatable("gui.waitingForResponse.title");
  
  private static final Component[] BUTTON_LABELS = new Component[] { Component.empty(), 
      Component.translatable("gui.waitingForResponse.button.inactive", new Object[] { 4 }), Component.translatable("gui.waitingForResponse.button.inactive", new Object[] { 3 }), Component.translatable("gui.waitingForResponse.button.inactive", new Object[] { 2 }), Component.translatable("gui.waitingForResponse.button.inactive", new Object[] { 1 }), CommonComponents.GUI_BACK };
  
  private static final int BUTTON_VISIBLE_AFTER = 1;
  
  private static final int BUTTON_ACTIVE_AFTER = 5;
  
  private final Screen previousScreen;
  
  private final HeaderAndFooterLayout layout;
  
  private final Button closeButton;
  
  private int ticks;
  
  public WaitingForResponseScreen(Screen nextScreen) {
    super(TITLE);
    this.previousScreen = nextScreen;
    this.layout = new HeaderAndFooterLayout(this, 33, 0);
    this.closeButton = Button.builder(CommonComponents.GUI_BACK, button -> onClose()).width(200).build();
  }
  
  protected void init() {
    super.init();
    this.layout.addTitleHeader(TITLE, this.font);
    this.layout.addToContents(this.closeButton);
    this.closeButton.visible = false;
    this.closeButton.active = false;
    WaitingForResponseScreen waitingForResponseScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    FrameLayout.centerInRectangle(this.layout, getRectangle());
  }
  
  public void tick() {
    super.tick();
    if (!this.closeButton.active) {
      int secondsVisible = this.ticks++ / 20;
      this.closeButton.visible = (secondsVisible >= 1);
      this.closeButton.setMessage(BUTTON_LABELS[secondsVisible]);
      if (secondsVisible == 5) {
        this.closeButton.active = true;
        triggerImmediateNarration(true);
      } 
    } 
  }
  
  public boolean isPauseScreen() {
    return false;
  }
  
  public boolean shouldCloseOnEsc() {
    return this.closeButton.active;
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.previousScreen);
  }
  
  public Screen previousScreen() {
    return this.previousScreen;
  }
}
