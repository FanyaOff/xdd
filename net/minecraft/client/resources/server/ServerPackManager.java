package net.minecraft.client.resources.server;

import com.google.common.hash.HashCode;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.packs.DownloadQueue;

public class ServerPackManager {
  private final PackDownloader downloader;
  
  private final PackLoadFeedback packLoadFeedback;
  
  private final PackReloadConfig reloadConfig;
  
  private final Runnable updateRequest;
  
  private PackPromptStatus packPromptStatus;
  
  private final List<ServerPackData> packs = new ArrayList<>();
  
  public ServerPackManager(PackDownloader downloader, PackLoadFeedback packLoadFeedback, PackReloadConfig reloadConfig, Runnable updateRequest, PackPromptStatus packPromptStatus) {
    this.downloader = downloader;
    this.packLoadFeedback = packLoadFeedback;
    this.reloadConfig = reloadConfig;
    this.updateRequest = updateRequest;
    this.packPromptStatus = packPromptStatus;
  }
  
  private void registerForUpdate() {
    this.updateRequest.run();
  }
  
  public enum PackPromptStatus {
    PENDING, ALLOWED, DECLINED;
  }
  
  private enum PackDownloadStatus {
    REQUESTED, PENDING, DONE;
  }
  
  private enum RemovalReason {
    DOWNLOAD_FAILED(PackLoadFeedback.FinalResult.DOWNLOAD_FAILED),
    ACTIVATION_FAILED(PackLoadFeedback.FinalResult.ACTIVATION_FAILED),
    DECLINED(PackLoadFeedback.FinalResult.DECLINED),
    DISCARDED(PackLoadFeedback.FinalResult.DISCARDED),
    SERVER_REMOVED(null),
    SERVER_REPLACED(null);
    
    private final PackLoadFeedback.FinalResult serverResponse;
    
    RemovalReason(PackLoadFeedback.FinalResult serverResponse) {
      this.serverResponse = serverResponse;
    }
  }
  
  private enum ActivationStatus {
    INACTIVE, PENDING, ACTIVE;
  }
  
  private static class ServerPackData {
    private final UUID id;
    
    private final URL url;
    
    private final HashCode hash;
    
    private Path path;
    
    private ServerPackManager.RemovalReason removalReason;
    
    private ServerPackManager.PackDownloadStatus downloadStatus = ServerPackManager.PackDownloadStatus.REQUESTED;
    
    private ServerPackManager.ActivationStatus activationStatus = ServerPackManager.ActivationStatus.INACTIVE;
    
    private boolean promptAccepted;
    
    private ServerPackData(UUID id, URL url, HashCode hash) {
      this.id = id;
      this.url = url;
      this.hash = hash;
    }
    
    public void setRemovalReasonIfNotSet(ServerPackManager.RemovalReason removalReason) {
      if (this.removalReason == null)
        this.removalReason = removalReason; 
    }
    
    public boolean isRemoved() {
      return (this.removalReason != null);
    }
  }
  
  private void markExistingPacksAsRemoved(UUID id) {
    for (ServerPackData pack : this.packs) {
      if (pack.id.equals(id))
        pack.setRemovalReasonIfNotSet(RemovalReason.SERVER_REPLACED); 
    } 
  }
  
  public void pushPack(UUID id, URL url, HashCode hash) {
    if (this.packPromptStatus == PackPromptStatus.DECLINED) {
      this.packLoadFeedback.reportFinalResult(id, PackLoadFeedback.FinalResult.DECLINED);
      return;
    } 
    pushNewPack(id, new ServerPackData(id, url, hash));
  }
  
  public void pushLocalPack(UUID id, Path path) {
    URL url;
    if (this.packPromptStatus == PackPromptStatus.DECLINED) {
      this.packLoadFeedback.reportFinalResult(id, PackLoadFeedback.FinalResult.DECLINED);
      return;
    } 
    try {
      url = path.toUri().toURL();
    } catch (MalformedURLException e) {
      throw new IllegalStateException("Can't convert path to URL " + String.valueOf(path), e);
    } 
    ServerPackData pack = new ServerPackData(id, url, null);
    pack.downloadStatus = PackDownloadStatus.DONE;
    pack.path = path;
    pushNewPack(id, pack);
  }
  
  private void pushNewPack(UUID id, ServerPackData pack) {
    markExistingPacksAsRemoved(id);
    this.packs.add(pack);
    if (this.packPromptStatus == PackPromptStatus.ALLOWED)
      acceptPack(pack); 
    registerForUpdate();
  }
  
  private void acceptPack(ServerPackData pack) {
    this.packLoadFeedback.reportUpdate(pack.id, PackLoadFeedback.Update.ACCEPTED);
    pack.promptAccepted = true;
  }
  
  private ServerPackData findPackInfo(UUID id) {
    for (ServerPackData pack : this.packs) {
      if (!pack.isRemoved() && pack.id.equals(id))
        return pack; 
    } 
    return null;
  }
  
  public void popPack(UUID id) {
    ServerPackData packInfo = findPackInfo(id);
    if (packInfo != null) {
      packInfo.setRemovalReasonIfNotSet(RemovalReason.SERVER_REMOVED);
      registerForUpdate();
    } 
  }
  
  public void popAll() {
    for (ServerPackData pack : this.packs)
      pack.setRemovalReasonIfNotSet(RemovalReason.SERVER_REMOVED); 
    registerForUpdate();
  }
  
  public void allowServerPacks() {
    this.packPromptStatus = PackPromptStatus.ALLOWED;
    for (ServerPackData pack : this.packs) {
      if (!pack.promptAccepted && !pack.isRemoved())
        acceptPack(pack); 
    } 
    registerForUpdate();
  }
  
  public void rejectServerPacks() {
    this.packPromptStatus = PackPromptStatus.DECLINED;
    for (ServerPackData pack : this.packs) {
      if (!pack.promptAccepted)
        pack.setRemovalReasonIfNotSet(RemovalReason.DECLINED); 
    } 
    registerForUpdate();
  }
  
  public void resetPromptStatus() {
    this.packPromptStatus = PackPromptStatus.PENDING;
  }
  
  public void tick() {
    boolean downloadsPending = updateDownloads();
    if (!downloadsPending)
      triggerReloadIfNeeded(); 
    cleanupRemovedPacks();
  }
  
  private void cleanupRemovedPacks() {
    this.packs.removeIf(data -> {
          if (data.activationStatus != ActivationStatus.INACTIVE)
            return false; 
          if (data.removalReason != null) {
            PackLoadFeedback.FinalResult response = data.removalReason.serverResponse;
            if (response != null)
              this.packLoadFeedback.reportFinalResult(data.id, response); 
            return true;
          } 
          return false;
        });
  }
  
  private void onDownload(Collection<ServerPackData> data, DownloadQueue.BatchResult result) {
    if (!result.failed().isEmpty())
      for (ServerPackData pack : this.packs) {
        if (pack.activationStatus != ActivationStatus.ACTIVE) {
          if (result.failed().contains(pack.id)) {
            pack.setRemovalReasonIfNotSet(RemovalReason.DOWNLOAD_FAILED);
            continue;
          } 
          pack.setRemovalReasonIfNotSet(RemovalReason.DISCARDED);
        } 
      }  
    for (ServerPackData pack : data) {
      Path packFile = result.downloaded().get(pack.id);
      if (packFile != null) {
        pack.downloadStatus = PackDownloadStatus.DONE;
        pack.path = packFile;
        if (!pack.isRemoved())
          this.packLoadFeedback.reportUpdate(pack.id, PackLoadFeedback.Update.DOWNLOADED); 
      } 
    } 
    registerForUpdate();
  }
  
  private boolean updateDownloads() {
    List<ServerPackData> downloadPacks = new ArrayList<>();
    boolean downloadsInProgress = false;
    for (ServerPackData pack : this.packs) {
      if (pack.isRemoved() || !pack.promptAccepted)
        continue; 
      if (pack.downloadStatus != PackDownloadStatus.DONE)
        downloadsInProgress = true; 
      if (pack.downloadStatus == PackDownloadStatus.REQUESTED) {
        pack.downloadStatus = PackDownloadStatus.PENDING;
        downloadPacks.add(pack);
      } 
    } 
    if (!downloadPacks.isEmpty()) {
      Map<UUID, DownloadQueue.DownloadRequest> downloadRequests = new HashMap<>();
      for (ServerPackData pack : downloadPacks)
        downloadRequests.put(pack.id, new DownloadQueue.DownloadRequest(pack.url, pack.hash)); 
      this.downloader.download(downloadRequests, result -> onDownload(downloadPacks, result));
    } 
    return downloadsInProgress;
  }
  
  private void triggerReloadIfNeeded() {
    boolean needsReload = false;
    final List<ServerPackData> packsToLoad = new ArrayList<>();
    final List<ServerPackData> packsToUnload = new ArrayList<>();
    for (ServerPackData pack : this.packs) {
      if (pack.activationStatus == ActivationStatus.PENDING)
        return; 
      boolean shouldBeActive = (pack.promptAccepted && pack.downloadStatus == PackDownloadStatus.DONE && !pack.isRemoved());
      if (shouldBeActive && pack.activationStatus == ActivationStatus.INACTIVE) {
        packsToLoad.add(pack);
        needsReload = true;
      } 
      if (pack.activationStatus == ActivationStatus.ACTIVE) {
        if (!shouldBeActive) {
          needsReload = true;
          packsToUnload.add(pack);
          continue;
        } 
        packsToLoad.add(pack);
      } 
    } 
    if (needsReload) {
      for (ServerPackData pack : packsToLoad) {
        if (pack.activationStatus != ActivationStatus.ACTIVE)
          pack.activationStatus = ActivationStatus.PENDING; 
      } 
      for (ServerPackData pack : packsToUnload)
        pack.activationStatus = ActivationStatus.PENDING; 
      this.reloadConfig.scheduleReload(new PackReloadConfig.Callbacks() {
            public void onSuccess() {
              for (ServerPackManager.ServerPackData pack : (Iterable<ServerPackManager.ServerPackData>)packsToLoad) {
                pack.activationStatus = ServerPackManager.ActivationStatus.ACTIVE;
                if (pack.removalReason == null)
                  ServerPackManager.this.packLoadFeedback.reportFinalResult(pack.id, PackLoadFeedback.FinalResult.APPLIED); 
              } 
              for (ServerPackManager.ServerPackData pack : (Iterable<ServerPackManager.ServerPackData>)packsToUnload)
                pack.activationStatus = ServerPackManager.ActivationStatus.INACTIVE; 
              ServerPackManager.this.registerForUpdate();
            }
            
            public void onFailure(boolean isRecovery) {
              if (!isRecovery) {
                packsToLoad.clear();
                for (ServerPackManager.ServerPackData pack : ServerPackManager.this.packs) {
                  switch (pack.activationStatus.ordinal()) {
                    case 2:
                      packsToLoad.add(pack);
                    case 1:
                      pack.activationStatus = ServerPackManager.ActivationStatus.INACTIVE;
                      pack.setRemovalReasonIfNotSet(ServerPackManager.RemovalReason.ACTIVATION_FAILED);
                    case 0:
                      pack.setRemovalReasonIfNotSet(ServerPackManager.RemovalReason.DISCARDED);
                  } 
                } 
                ServerPackManager.this.registerForUpdate();
              } else {
                for (ServerPackManager.ServerPackData pack : ServerPackManager.this.packs) {
                  if (pack.activationStatus == ServerPackManager.ActivationStatus.PENDING)
                    pack.activationStatus = ServerPackManager.ActivationStatus.INACTIVE; 
                } 
              } 
            }
            
            public List<PackReloadConfig.IdAndPath> packsToLoad() {
              return packsToLoad.stream().map(pack -> new PackReloadConfig.IdAndPath(pack.id, pack.path)).toList();
            }
          });
    } 
  }
}
