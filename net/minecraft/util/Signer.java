package net.minecraft.util;

import com.mojang.logging.LogUtils;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.SignatureException;
import java.util.Objects;
import org.slf4j.Logger;

public interface Signer {
  public static final Logger LOGGER = LogUtils.getLogger();
  
  default byte[] sign(byte[] payload) {
    return sign(output -> output.update(payload));
  }
  
  static Signer from(PrivateKey privateKey, String algorithm) {
    return updater -> {
        try {
          Signature signer = Signature.getInstance(algorithm);
          signer.initSign(privateKey);
          Objects.requireNonNull(signer);
          updater.update(signer::update);
          return signer.sign();
        } catch (Exception e) {
          throw new IllegalStateException("Failed to sign message", e);
        } 
      };
  }
  
  byte[] sign(SignatureUpdater paramSignatureUpdater);
}
