package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public class LockIconButton extends Button {
  private boolean locked;
  
  public LockIconButton(int x, int y, Button.OnPress onPress) {
    super(x, y, 20, 20, Component.translatable("narrator.button.difficulty_lock"), onPress, DEFAULT_NARRATION);
  }
  
  protected MutableComponent createNarrationMessage() {
    return CommonComponents.joinForNarration(super.createNarrationMessage(), isLocked() ? Component.translatable("narrator.button.difficulty_lock.locked") : Component.translatable("narrator.button.difficulty_lock.unlocked"));
  }
  
  public boolean isLocked() {
    return this.locked;
  }
  
  public void setLocked(boolean locked) {
    this.locked = locked;
  }
  
  public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    Icon icon;
    if (!this.active) {
      icon = this.locked ? Icon.LOCKED_DISABLED : Icon.UNLOCKED_DISABLED;
    } else if (isHoveredOrFocused()) {
      icon = this.locked ? Icon.LOCKED_HOVER : Icon.UNLOCKED_HOVER;
    } else {
      icon = this.locked ? Icon.LOCKED : Icon.UNLOCKED;
    } 
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon.sprite, getX(), getY(), this.width, this.height);
  }
  
  private enum Icon {
    LOCKED(Identifier.withDefaultNamespace("widget/locked_button")),
    LOCKED_HOVER(Identifier.withDefaultNamespace("widget/locked_button_highlighted")),
    LOCKED_DISABLED(Identifier.withDefaultNamespace("widget/locked_button_disabled")),
    UNLOCKED(Identifier.withDefaultNamespace("widget/unlocked_button")),
    UNLOCKED_HOVER(Identifier.withDefaultNamespace("widget/unlocked_button_highlighted")),
    UNLOCKED_DISABLED(Identifier.withDefaultNamespace("widget/unlocked_button_disabled"));
    
    private final Identifier sprite;
    
    Icon(Identifier sprite) {
      this.sprite = sprite;
    }
  }
}
