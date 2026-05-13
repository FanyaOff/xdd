package com.mojang.realmsclient.util.task;

import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.dto.WorldDownload;
import com.mojang.realmsclient.exception.RealmsServiceException;
import com.mojang.realmsclient.exception.RetryCallException;
import com.mojang.realmsclient.gui.screens.RealmsDownloadLatestWorldScreen;
import com.mojang.realmsclient.gui.screens.RealmsGenericErrorScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

public class DownloadTask extends LongRunningTask {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Component TITLE = Component.translatable("mco.download.preparing");
  
  private final long realmId;
  
  private final int slot;
  
  private final Screen lastScreen;
  
  private final String downloadName;
  
  public DownloadTask(long realmId, int slot, String downloadName, Screen lastScreen) {
    this.realmId = realmId;
    this.slot = slot;
    this.lastScreen = lastScreen;
    this.downloadName = downloadName;
  }
  
  public void run() {
    RealmsClient client = RealmsClient.getOrCreate();
    for (int i = 0; i < 25; i++) {
      try {
        if (aborted())
          return; 
        WorldDownload worldDownload = client.requestDownloadInfo(this.realmId, this.slot);
        pause(1L);
        if (aborted())
          return; 
        setScreen(new RealmsDownloadLatestWorldScreen(this.lastScreen, worldDownload, this.downloadName, result -> {
              
              }));
        return;
      } catch (RetryCallException e) {
        if (aborted())
          return; 
        pause((long)e.delaySeconds);
      } catch (RealmsServiceException e) {
        if (aborted())
          return; 
        LOGGER.error("Couldn't download world data", (Throwable)e);
        setScreen(new RealmsGenericErrorScreen(e, this.lastScreen));
        return;
      } catch (Exception e) {
        if (aborted())
          return; 
        LOGGER.error("Couldn't download world data", (Throwable)e);
        error(e);
        return;
      } 
    } 
  }
  
  public Component getTitle() {
    return TITLE;
  }
}
