package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.entity.player.PlayerSkin;

public class PlayerFaceWidget extends AbstractWidget {
  private final PlayerSkin skin;
  
  public PlayerFaceWidget(int size, PlayerSkin skin) {
    super(0, 0, size, size, CommonComponents.EMPTY);
    this.skin = skin;
    this.active = false;
  }
  
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    PlayerFaceExtractor.extractRenderState(graphics, this.skin, getX(), getY(), getWidth());
  }
  
  public void playDownSound(SoundManager soundManager) {}
  
  protected void updateWidgetNarration(NarrationElementOutput output) {}
}
