package net.minecraft.client.gui.screens.options.controls;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public class KeyBindsScreen extends OptionsSubScreen {
  private static final Component TITLE = Component.translatable("controls.keybinds.title");
  
  public KeyMapping selectedKey;
  
  public long lastKeySelection;
  
  private KeyBindsList keyBindsList;
  
  private Button resetButton;
  
  public KeyBindsScreen(Screen lastScreen, Options options) {
    super(lastScreen, options, TITLE);
  }
  
  protected void addContents() {
    this.keyBindsList = this.layout.<KeyBindsList>addToContents(new KeyBindsList(this, this.minecraft));
  }
  
  protected void addOptions() {}
  
  protected void addFooter() {
    this



      
      .resetButton = Button.builder(Component.translatable("controls.resetAll"), button -> {
          for (KeyMapping key : this.options.keyMappings)
            key.setKey(key.getDefaultKey()); 
          this.keyBindsList.resetMappingAndUpdateButtons();
        }).build();
    LinearLayout bottomButtons = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    bottomButtons.addChild(this.resetButton);
    bottomButtons.addChild(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).build());
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    this.keyBindsList.updateSize(this.width, this.layout);
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (this.selectedKey != null) {
      this.selectedKey.setKey(InputConstants.Type.MOUSE.getOrCreate(event.button()));
      this.selectedKey = null;
      this.keyBindsList.resetMappingAndUpdateButtons();
      return true;
    } 
    return super.mouseClicked(event, doubleClick);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.selectedKey != null) {
      if (event.isEscape()) {
        this.selectedKey.setKey(InputConstants.UNKNOWN);
      } else {
        this.selectedKey.setKey(InputConstants.getKey(event));
      } 
      this.selectedKey = null;
      this.lastKeySelection = Util.getMillis();
      this.keyBindsList.resetMappingAndUpdateButtons();
      return true;
    } 
    return super.keyPressed(event);
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    boolean canReset = false;
    for (KeyMapping key : this.options.keyMappings) {
      if (!key.isDefault()) {
        canReset = true;
        break;
      } 
    } 
    this.resetButton.active = canReset;
  }
}
