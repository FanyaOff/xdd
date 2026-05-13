package com.mojang.realmsclient.client.worldupload;

import net.minecraft.network.chat.Component;

public class RealmsUploadFailedException extends RealmsUploadException {
  private final Component errorMessage;
  
  public RealmsUploadFailedException(Component errorMessage) {
    this.errorMessage = errorMessage;
  }
  
  public RealmsUploadFailedException(String errorMessage) {
    this(Component.literal(errorMessage));
  }
  
  public Component getStatusMessage() {
    return Component.translatable("mco.upload.failed", new Object[] { this.errorMessage });
  }
}
