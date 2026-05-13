package net.minecraft.network.chat;

import com.mojang.logging.LogUtils;
import java.util.function.BooleanSupplier;
import net.minecraft.util.SignatureValidator;
import org.slf4j.Logger;

@FunctionalInterface
public interface SignedMessageValidator {
  public static final Logger LOGGER = LogUtils.getLogger();
  
  public static final SignedMessageValidator ACCEPT_UNSIGNED = PlayerChatMessage::removeSignature;
  
  public static final SignedMessageValidator REJECT_ALL = message -> {
      LOGGER.error("Received chat message from {}, but they have no chat session initialized and secure chat is enforced", message.sender());
      return null;
    };
  
  PlayerChatMessage updateAndValidate(PlayerChatMessage paramPlayerChatMessage);
  
  public static class KeyBased implements SignedMessageValidator {
    private final SignatureValidator validator;
    
    private final BooleanSupplier expired;
    
    private PlayerChatMessage lastMessage;
    
    private boolean isChainValid = true;
    
    public KeyBased(SignatureValidator validator, BooleanSupplier expired) {
      this.validator = validator;
      this.expired = expired;
    }
    
    private boolean validateChain(PlayerChatMessage message) {
      if (message.equals(this.lastMessage))
        return true; 
      if (this.lastMessage != null && !message.link().isDescendantOf(this.lastMessage.link())) {
        LOGGER.error("Received out-of-order chat message from {}: expected index > {} for session {}, but was {} for session {}", message.sender(), this.lastMessage.link().index(), this.lastMessage.link().sessionId(), message.link().index(), message.link().sessionId());
        return false;
      } 
      return true;
    }
    
    private boolean validate(PlayerChatMessage message) {
      if (this.expired.getAsBoolean()) {
        LOGGER.error("Received message with expired profile public key from {} with session {}", message.sender(), message.link().sessionId());
        return false;
      } 
      if (!message.verify(this.validator)) {
        LOGGER.error("Received message with invalid signature (is the session wrong, or signature cache out of sync?): {}", PlayerChatMessage.describeSigned(message));
        return false;
      } 
      return validateChain(message);
    }
    
    public PlayerChatMessage updateAndValidate(PlayerChatMessage message) {
      this.isChainValid = (this.isChainValid && validate(message));
      if (!this.isChainValid)
        return null; 
      this.lastMessage = message;
      return message;
    }
  }
}
