package net.minecraft.client.gui.components.toasts;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.PlayerSkin;

public class FriendToast implements Toast {
  private static final WidgetSprites BACKGROUND_SPRITE = new WidgetSprites(Identifier.withDefaultNamespace("friends/toast_background"));
  
  private static final int FACE_SIZE = 20;
  
  private static final int TEXT_LEFT_WITH_FACE = 30;
  
  private static final int TEXT_LEFT_NO_FACE = 7;
  
  private static final int PADDING_TOP = 7;
  
  private static final int PADDING_BOTTOM = 3;
  
  private static final int LINE_SPACING = 11;
  
  private static final long DEFAULT_DISPLAY_TIME_MS = 5000L;
  
  private final PlayerSkin skin;
  
  private final List<FormattedCharSequence> messageLines;
  
  private final long displayTimeMs;
  
  private Toast.Visibility visibility = Toast.Visibility.SHOW;
  
  public FriendToast(Font font, PlayerSkin skin, Component message) {
    this(font, skin, message, 5000L);
  }
  
  public FriendToast(Font font, PlayerSkin skin, Component message, long displayTimeMs) {
    this.skin = skin;
    int textLeft = (skin != null) ? 30 : 7;
    this.messageLines = font.split(message, 160 - textLeft - 4);
    this.displayTimeMs = displayTimeMs;
  }
  
  public Toast.Visibility getWantedVisibility() {
    return this.visibility;
  }
  
  public void update(ToastManager manager, long fullyVisibleForMs) {
    if ((double)fullyVisibleForMs >= (double)this.displayTimeMs * manager.getNotificationDisplayTimeMultiplier())
      this.visibility = Toast.Visibility.HIDE; 
  }
  
  public int height() {
    return 7 + contentHeight() + 3;
  }
  
  private int contentHeight() {
    return Math.max(this.messageLines.size(), 2) * 11;
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
    int textLeft;
    int height = height();
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND_SPRITE.get(true, false), 0, 0, width(), height);
    if (this.skin != null) {
      PlayerFaceExtractor.extractRenderState(graphics, this.skin, 6, 6, 20);
      textLeft = 30;
    } else {
      textLeft = 7;
    } 
    int totalTextHeight = this.messageLines.size() * 11;
    int textTop = 7 + (contentHeight() - totalTextHeight) / 2;
    for (int i = 0; i < this.messageLines.size(); i++)
      graphics.text(font, this.messageLines.get(i), textLeft, textTop + i * 11, -1, false); 
  }
  
  public void hide() {
    this.visibility = Toast.Visibility.HIDE;
  }
  
  public static void add(ToastManager toastManager, Font font, PlayerSkin skin, Component message) {
    toastManager.addToast(new FriendToast(font, skin, message));
  }
  
  public static void showFriendRequestSent(Minecraft minecraft, String nickname) {
    add(
        minecraft.gui.toastManager(), minecraft.font, null, 

        
        Component.translatable("gui.friends.toast.request_sent.message", new Object[] { nickname }));
  }
  
  public static void showFriendRequestReceived(Minecraft minecraft, String nickname, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.request_received.message", new Object[] { nickname }));
  }
  
  public static void showFriendRequestAccepted(Minecraft minecraft, String nickname, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.request_accepted.message", new Object[] { nickname }));
  }
  
  public static void showFriendAdded(Minecraft minecraft, String nickname, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.friend_added.message", new Object[] { nickname }));
  }
  
  public static void showFriendJoinRequest(Minecraft minecraft, String profileName, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.join_request.message", new Object[] { profileName, minecraft.options.keyFriends.getTranslatedKeyMessage() }));
  }
  
  public static void showFriendInvited(Minecraft minecraft, String profileName, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.friend_invited.message", new Object[] { profileName }));
  }
  
  public static void showInviteFromFriend(Minecraft minecraft, String profileName, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.invite_from_friend.message", new Object[] { profileName, minecraft.options.keyFriends.getTranslatedKeyMessage() }));
  }
  
  public static void showRequestToJoinFriend(Minecraft minecraft, String profileName, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.request_to_join_friend.message", new Object[] { profileName }));
  }
  
  public static void showHostInviteExpired(Minecraft minecraft, String profileName, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.host_invite_expired.message", new Object[] { profileName }));
  }
  
  public static void showJoinInviteExpired(Minecraft minecraft, String profileName, PlayerSkin skin) {
    add(
        minecraft.gui.toastManager(), minecraft.font, skin, 

        
        Component.translatable("gui.friends.toast.join_invite_expired.message", new Object[] { profileName }));
  }
}
