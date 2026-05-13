package com.mojang.realmsclient.util.task;

import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.exception.RealmsServiceException;
import com.mojang.realmsclient.exception.RetryCallException;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

public abstract class ResettingWorldTask extends LongRunningTask {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final long serverId;
  
  private final Component title;
  
  private final Runnable callback;
  
  public ResettingWorldTask(long serverId, Component title, Runnable callback) {
    this.serverId = serverId;
    this.title = title;
    this.callback = callback;
  }
  
  protected abstract void sendResetRequest(RealmsClient paramRealmsClient, long paramLong) throws RealmsServiceException;
  
  public void run() {
    RealmsClient client = RealmsClient.getOrCreate();
    for (int i = 0; i < 25; i++) {
      try {
        if (aborted())
          return; 
        sendResetRequest(client, this.serverId);
        if (aborted())
          return; 
        this.callback.run();
        return;
      } catch (RetryCallException e) {
        if (aborted())
          return; 
        pause((long)e.delaySeconds);
      } catch (Exception e) {
        if (aborted())
          return; 
        LOGGER.error("Couldn't reset world");
        error(e);
        return;
      } 
    } 
  }
  
  public Component getTitle() {
    return this.title;
  }
}
