package net.minecraft.client.gui.screens.options;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public abstract class OptionsSubScreen extends Screen {
  protected final Screen lastScreen;
  
  protected final Options options;
  
  protected OptionsList list;
  
  public final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  public OptionsSubScreen(Screen lastScreen, Options options, Component title) {
    super(title);
    this.lastScreen = lastScreen;
    this.options = options;
  }
  
  protected void init() {
    addTitle();
    addContents();
    addFooter();
    OptionsSubScreen optionsSubScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void addTitle() {
    this.layout.addTitleHeader(this.title, this.font);
  }
  
  protected void addContents() {
    this.list = this.layout.<OptionsList>addToContents(new OptionsList(this.minecraft, this.width, this));
    addOptions();
    AbstractWidget abstractWidget = this.list.findOption(this.options.narrator());
    if (abstractWidget instanceof CycleButton) {
      CycleButton<?> cycleButton = (CycleButton)abstractWidget;
      this.narratorButton = (CycleButton)cycleButton;
      this.narratorButton.active = this.minecraft.getNarrator().isActive();
    } 
  }
  
  protected void addFooter() {
    this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    if (this.list != null)
      this.list.updateSize(this.width, this.layout); 
  }
  
  public void removed() {
    this.minecraft.options.save();
  }
  
  public void onClose() {
    if (this.list != null)
      this.list.applyUnsavedChanges(); 
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  public void resetOption(OptionInstance<?> option) {
    if (this.list != null)
      this.list.resetOption(option); 
  }
  
  protected abstract void addOptions();
}
