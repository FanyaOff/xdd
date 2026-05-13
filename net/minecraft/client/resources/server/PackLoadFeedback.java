package net.minecraft.client.resources.server;

import java.util.UUID;

public interface PackLoadFeedback {
  void reportUpdate(UUID paramUUID, Update paramUpdate);
  
  void reportFinalResult(UUID paramUUID, FinalResult paramFinalResult);
  
  public enum Update {
    ACCEPTED, DOWNLOADED;
  }
  
  public enum FinalResult {
    DECLINED, APPLIED, DISCARDED, DOWNLOAD_FAILED, ACTIVATION_FAILED;
  }
}
