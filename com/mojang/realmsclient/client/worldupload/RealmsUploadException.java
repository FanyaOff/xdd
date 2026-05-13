package com.mojang.realmsclient.client.worldupload;

import net.minecraft.network.chat.Component;

public abstract class RealmsUploadException extends RuntimeException {
  public Component getStatusMessage() {
    return null;
  }
  
  public Component[] getErrorMessages() {
    return null;
  }
}
