package net.minecraft.network.chat;

import com.mojang.logging.LogUtils;
import java.security.SignatureException;
import java.time.Instant;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.util.SignatureUpdater;
import net.minecraft.util.SignatureValidator;
import net.minecraft.util.Signer;
import net.minecraft.world.entity.player.ProfilePublicKey;
import org.slf4j.Logger;

public class SignedMessageChain {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private SignedMessageLink nextLink;
  
  private Instant lastTimeStamp = Instant.EPOCH;
  
  public SignedMessageChain(UUID profileId, UUID sessionId) {
    this.nextLink = SignedMessageLink.root(profileId, sessionId);
  }
  
  public Encoder encoder(Signer signer) {
    return body -> {
        SignedMessageLink link = this.nextLink;
        if (link == null)
          return null; 
        this.nextLink = link.advance();
        return new MessageSignature(signer.sign(output -> PlayerChatMessage.updateSignature(output, link, body)));
      };
  }
  
  public Decoder decoder(final ProfilePublicKey profilePublicKey) {
    final SignatureValidator signatureValidator = profilePublicKey.createSignatureValidator();
    return new Decoder() {
        public PlayerChatMessage unpack(MessageSignature signature, SignedMessageBody body) throws SignedMessageChain.DecodeException {
          if (signature == null)
            throw new SignedMessageChain.DecodeException(SignedMessageChain.DecodeException.MISSING_PROFILE_KEY); 
          if (profilePublicKey.data().hasExpired())
            throw new SignedMessageChain.DecodeException(SignedMessageChain.DecodeException.EXPIRED_PROFILE_KEY); 
          SignedMessageLink link = SignedMessageChain.this.nextLink;
          if (link == null)
            throw new SignedMessageChain.DecodeException(SignedMessageChain.DecodeException.CHAIN_BROKEN); 
          if (body.timeStamp().isBefore(SignedMessageChain.this.lastTimeStamp)) {
            setChainBroken();
            throw new SignedMessageChain.DecodeException(SignedMessageChain.DecodeException.OUT_OF_ORDER_CHAT);
          } 
          SignedMessageChain.this.lastTimeStamp = body.timeStamp();
          PlayerChatMessage unpacked = new PlayerChatMessage(link, signature, body, null, FilterMask.PASS_THROUGH);
          if (!unpacked.verify(signatureValidator)) {
            setChainBroken();
            throw new SignedMessageChain.DecodeException(SignedMessageChain.DecodeException.INVALID_SIGNATURE);
          } 
          if (unpacked.hasExpiredServer(Instant.now()))
            SignedMessageChain.LOGGER.warn("Received expired chat: '{}'. Is the client/server system time unsynchronized?", body.content()); 
          SignedMessageChain.this.nextLink = link.advance();
          return unpacked;
        }
        
        public void setChainBroken() {
          SignedMessageChain.this.nextLink = null;
        }
      };
  }
  
  @FunctionalInterface
  public static interface Encoder {
    public static final Encoder UNSIGNED = body -> null;
    
    MessageSignature pack(SignedMessageBody param1SignedMessageBody);
  }
  
  @FunctionalInterface
  public static interface Decoder {
    static Decoder unsigned(UUID profileId, BooleanSupplier enforcesSecureChat) {
      return (signature, body) -> {
          if (enforcesSecureChat.getAsBoolean())
            throw new SignedMessageChain.DecodeException(SignedMessageChain.DecodeException.MISSING_PROFILE_KEY); 
          return PlayerChatMessage.unsigned(profileId, body.content());
        };
    }
    
    default void setChainBroken() {}
    
    PlayerChatMessage unpack(MessageSignature param1MessageSignature, SignedMessageBody param1SignedMessageBody) throws SignedMessageChain.DecodeException;
  }
  
  public static class DecodeException extends ThrowingComponent {
    private static final Component MISSING_PROFILE_KEY = Component.translatable("chat.disabled.missingProfileKey");
    
    private static final Component CHAIN_BROKEN = Component.translatable("chat.disabled.chain_broken");
    
    private static final Component EXPIRED_PROFILE_KEY = Component.translatable("chat.disabled.expiredProfileKey");
    
    private static final Component INVALID_SIGNATURE = Component.translatable("chat.disabled.invalid_signature");
    
    private static final Component OUT_OF_ORDER_CHAT = Component.translatable("chat.disabled.out_of_order_chat");
    
    public DecodeException(Component component) {
      super(component);
    }
  }
}
