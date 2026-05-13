package net.minecraft.client.gui.components;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public class FriendsButton extends SpriteIconButton.CenteredIcon {
  private static final Component TOOLTIP = Component.translatable("gui.friends.open.tooltip");
  
  private static final Component MESSAGE = Component.translatable("gui.friends.open");
  
  private static final Button.CreateNarration NARRATION = paramSupplier -> Component.translatable("gui.friends.open.narration");
  
  private static final Identifier[] NOTIFICATION_ICONS = new Identifier[] { Identifier.withDefaultNamespace("notification/1"), 
      Identifier.withDefaultNamespace("notification/2"), 
      Identifier.withDefaultNamespace("notification/3"), 
      Identifier.withDefaultNamespace("notification/4"), 
      Identifier.withDefaultNamespace("notification/5"), 
      Identifier.withDefaultNamespace("notification/more") };
  
  private static final int SPRITE_SIZE = 15;
  
  private int incomingRequestCount;
  
  public FriendsButton(int width, Button.OnPress onPress) {
    super(width, 20, MESSAGE, 15, 15, 0, 0, new WidgetSprites(
          Identifier.withDefaultNamespace("friends/friends")), onPress, TOOLTIP, NARRATION, false);
    refreshIncomingRequestCount();
  }
  
  public void refreshIncomingRequestCount() {
    Minecraft minecraft = Minecraft.getInstance();
    PlayerSocialManager playerSocialManager = minecraft.getPlayerSocialManager();
    if (!playerSocialManager.isFriendListEnabled()) {
      this.incomingRequestCount = 0;
      return;
    } 
    this.incomingRequestCount = playerSocialManager.getIncomingRequests().size();
  }
  
  public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractContents(graphics, mouseX, mouseY, a);
    if (isActive() && this.incomingRequestCount > 0) {
      int iconIndex = Math.min(this.incomingRequestCount, 6) - 1;
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, NOTIFICATION_ICONS[iconIndex], 
          getX() + getWidth() - 5, getY() - 3, 8, 8, this.alpha);
    } 
  }
}
