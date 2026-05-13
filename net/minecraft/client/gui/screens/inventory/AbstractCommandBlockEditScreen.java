package net.minecraft.client.gui.screens.inventory;

import java.util.Objects;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.BaseCommandBlock;

public abstract class AbstractCommandBlockEditScreen extends Screen {
  private static final Component SET_COMMAND_LABEL = Component.translatable("advMode.setCommand");
  
  private static final Component COMMAND_LABEL = Component.translatable("advMode.command");
  
  private static final Component PREVIOUS_OUTPUT_LABEL = Component.translatable("advMode.previousOutput");
  
  protected EditBox commandEdit;
  
  protected EditBox previousEdit;
  
  protected Button doneButton;
  
  protected Button cancelButton;
  
  protected CycleButton<Boolean> outputButton;
  
  private CommandSuggestions commandSuggestions;
  
  public AbstractCommandBlockEditScreen() {
    super(GameNarrator.NO_TITLE);
  }
  
  public void tick() {
    if (!getCommandBlock().isValid())
      onClose(); 
  }
  
  protected void init() {
    boolean trackOutput = getCommandBlock().isTrackOutput();
    this.commandEdit = new EditBox(this.font, this.width / 2 - 150, 50, 300, 20, Component.translatable("advMode.command")) {
        protected MutableComponent createNarrationMessage() {
          return super.createNarrationMessage().append(AbstractCommandBlockEditScreen.this.commandSuggestions.getNarrationMessage());
        }
      };
    this.commandEdit.setMaxLength(32500);
    this.commandEdit.setResponder(this::onEdited);
    addWidget(this.commandEdit);
    this.previousEdit = new EditBox(this.font, this.width / 2 - 150, getPreviousY(), 276, 20, Component.translatable("advMode.previousOutput"));
    this.previousEdit.setMaxLength(32500);
    this.previousEdit.setEditable(false);
    this.previousEdit.setValue("-");
    addWidget(this.previousEdit);
    this.outputButton = addRenderableWidget(CycleButton.booleanBuilder(Component.literal("O"), Component.literal("X"), trackOutput)
        .displayOnlyValue()
        .create(this.width / 2 + 150 - 20, getPreviousY(), 20, 20, Component.translatable("advMode.trackOutput"), (button, value) -> {
            BaseCommandBlock commandBlock = getCommandBlock();
            commandBlock.setTrackOutput(value.booleanValue());
            updatePreviousOutput(value.booleanValue());
          }));
    addExtraControls();
    this.doneButton = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onDone()).bounds(this.width / 2 - 4 - 150, this.height / 4 + 120 + 12, 150, 20).build());
    this.cancelButton = addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).bounds(this.width / 2 + 4, this.height / 4 + 120 + 12, 150, 20).build());
    this.commandSuggestions = new CommandSuggestions(this.minecraft, this, this.commandEdit, this.font, true, true, 0, 7, false, Integer.MIN_VALUE);
    this.commandSuggestions.setAllowSuggestions(true);
    this.commandSuggestions.updateCommandInfo();
    updatePreviousOutput(trackOutput);
  }
  
  protected void addExtraControls() {}
  
  protected void setInitialFocus() {
    setInitialFocus(this.commandEdit);
  }
  
  protected Component getUsageNarration() {
    if (this.commandSuggestions.isVisible())
      return this.commandSuggestions.getUsageNarration(); 
    return super.getUsageNarration();
  }
  
  public void resize(int width, int height) {
    String oldText = this.commandEdit.getValue();
    init(width, height);
    this.commandEdit.setValue(oldText);
    this.commandSuggestions.updateCommandInfo();
  }
  
  protected void updatePreviousOutput(boolean isTracking) {
    this.previousEdit.setValue(isTracking ? getCommandBlock().getLastOutput().getString() : "-");
  }
  
  protected void onDone() {
    populateAndSendPacket();
    BaseCommandBlock commandBlock = getCommandBlock();
    if (!commandBlock.isTrackOutput())
      commandBlock.setLastOutput(null); 
    this.minecraft.gui.setScreen(null);
  }
  
  private void onEdited(String value) {
    this.commandSuggestions.updateCommandInfo();
  }
  
  public boolean isInGameUi() {
    return true;
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.commandSuggestions.keyPressed(event))
      return true; 
    if (super.keyPressed(event))
      return true; 
    if (event.isConfirmation()) {
      onDone();
      return true;
    } 
    return false;
  }
  
  public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
    if (this.commandSuggestions.mouseScrolled(scrollY))
      return true; 
    return super.mouseScrolled(x, y, scrollX, scrollY);
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (this.commandSuggestions.mouseClicked(event))
      return true; 
    return super.mouseClicked(event, doubleClick);
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    graphics.centeredText(this.font, SET_COMMAND_LABEL, this.width / 2, 20, -1);
    graphics.text(this.font, COMMAND_LABEL, this.width / 2 - 150 + 1, 40, -6250336);
    this.commandEdit.extractRenderState(graphics, mouseX, mouseY, a);
    int y = 75;
    if (!this.previousEdit.getValue().isEmpty()) {
      Objects.requireNonNull(this.font);
      y += 5 * 9 + 1 + getPreviousY() - 135;
      graphics.text(this.font, PREVIOUS_OUTPUT_LABEL, this.width / 2 - 150 + 1, y + 4, -6250336);
      this.previousEdit.extractRenderState(graphics, mouseX, mouseY, a);
    } 
    this.commandSuggestions.extractRenderState(graphics, mouseX, mouseY);
  }
  
  protected abstract BaseCommandBlock getCommandBlock();
  
  protected abstract int getPreviousY();
  
  protected abstract void populateAndSendPacket();
}
