package net.minecraft.client.multiplayer.chat;

import com.mojang.serialization.Codec;
import java.time.Instant;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringRepresentable;

public enum ChatTrustLevel implements StringRepresentable {
  SECURE("secure"),
  MODIFIED("modified"),
  NOT_SECURE("not_secure");
  
  public static final Codec<ChatTrustLevel> CODEC = StringRepresentable.fromEnum(ChatTrustLevel::values);
  
  private final String serializedName;
  
  ChatTrustLevel(String serializedName) {
    this.serializedName = serializedName;
  }
  
  public static ChatTrustLevel evaluate(PlayerChatMessage message, Component decoratedMessage, Instant received) {
    if (!message.hasSignature() || message.hasExpiredClient(received))
      return NOT_SECURE; 
    if (isModified(message, decoratedMessage))
      return MODIFIED; 
    return SECURE;
  }
  
  private static boolean isModified(PlayerChatMessage message, Component decoratedMessage) {
    if (!decoratedMessage.getString().contains(message.signedContent()))
      return true; 
    Component decoratedContent = message.unsignedContent();
    if (decoratedContent == null)
      return false; 
    return containsModifiedStyle(decoratedContent);
  }
  
  private static boolean containsModifiedStyle(Component decoratedContent) {
    return decoratedContent.<Boolean>visit((style, contents) -> {
          if (isModifiedStyle(style))
            return Optional.of(Boolean.valueOf(true)); 
          return Optional.empty();
        }, Style.EMPTY).orElse(Boolean.valueOf(false));
  }
  
  private static boolean isModifiedStyle(Style style) {
    return !style.getFont().equals(FontDescription.DEFAULT);
  }
  
  public boolean isNotSecure() {
    return (this == NOT_SECURE);
  }
  
  public GuiMessageTag createTag(PlayerChatMessage message) {
    switch (ordinal()) {
      case 1:
      
      case 2:
      
      default:
        break;
    } 
    return 

      
      null;
  }
  
  public String getSerializedName() {
    return this.serializedName;
  }
}
