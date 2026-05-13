package net.minecraft.client.gui.screens.friends;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

class OutgoingEntry extends AbstractFriendsEntryContainerWidget {
  private static final WidgetSprites REVOKE_SPRITE = new WidgetSprites(
      Identifier.withDefaultNamespace("friends/cancel"));
  
  private static final Component REVOKE_INVITE = Component.translatable("gui.friends.cancel_request");
  
  private final SpriteIconButton revokeButton;
  
  public OutgoingEntry(Minecraft minecraft, FriendsOverlayScreen screen, PlayerSocialManager.PlayerData playerData, PlayerSkin playerSkin, Runnable revokeAction) {
    super(minecraft, screen, 0, 0, screen.getOverlayWidth() - 10, 28, playerData, playerSkin);
    Button.CreateNarration narration = getSpriteIconNarration(
        Component.translatable("gui.friends.narration.button.cancel_request", new Object[] { playerData.name() }));
    this







      
      .revokeButton = SpriteIconButton.builder(REVOKE_INVITE, paramButton -> {
          screen.startFriendAction();
          revokeAction.run();
        }, true).size(20, 20).sprite(REVOKE_SPRITE, 12, 12).tooltip(REVOKE_INVITE).narration(narration).switchToLoadingAfterPress().build();
    addChild(this.revokeButton);
  }
  
  void disable() {
    this.revokeButton.active = false;
  }
  
  protected Component getEntryNarration() {
    return Component.translatable("gui.friends.narration.entry.outgoing", new Object[] { this.playerName });
  }
  
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
    this.revokeButton.setPosition(getX() + getWidth() - this.revokeButton.getWidth() + 2, getY() + (getHeight() - this.revokeButton.getHeight()) / 2);
    this.revokeButton.extractRenderState(graphics, mouseX, mouseY, a);
  }
}
