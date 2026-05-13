package net.minecraft.util;

import com.mojang.authlib.yggdrasil.ServicesKeyInfo;
import com.mojang.authlib.yggdrasil.ServicesKeySet;
import com.mojang.authlib.yggdrasil.ServicesKeyType;
import com.mojang.logging.LogUtils;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.util.Collection;
import java.util.Objects;
import org.slf4j.Logger;

public interface SignatureValidator {
  public static final SignatureValidator NO_VALIDATION = (payload, signature) -> true;
  
  public static final Logger LOGGER = LogUtils.getLogger();
  
  default boolean validate(byte[] payload, byte[] signature) {
    return validate(output -> output.update(payload), signature);
  }
  
  private static boolean verifySignature(SignatureUpdater updater, byte[] signature, Signature verifier) throws SignatureException {
    Objects.requireNonNull(verifier);
    updater.update(verifier::update);
    return verifier.verify(signature);
  }
  
  static SignatureValidator from(PublicKey publicKey, String algorithm) {
    return (updater, signature) -> {
        try {
          Signature verifier = Signature.getInstance(algorithm);
          verifier.initVerify(publicKey);
          return verifySignature(updater, signature, verifier);
        } catch (Exception e) {
          LOGGER.error("Failed to verify signature", (Throwable)e);
          return false;
        } 
      };
  }
  
  static SignatureValidator from(ServicesKeySet keySet, ServicesKeyType type) {
    Collection<ServicesKeyInfo> keys = keySet.keys(type);
    if (keys.isEmpty())
      return null; 
    return (updater, signature) -> keys.stream().anyMatch(key -> {
          Signature verifier = key.signature();
          try {
            return verifySignature(updater, signature, verifier);
          } catch (SignatureException e) {
            LOGGER.error("Failed to verify Services signature", (Throwable)e);
            return false;
          } 
        });
  }
  
  boolean validate(SignatureUpdater paramSignatureUpdater, byte[] paramArrayOfbyte);
}
