package net.minecraft.client.resources.server;

import com.google.common.collect.Lists;
import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.Unit;
import com.mojang.util.UndashedUuid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.Proxy;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.minecraft.SharedConstants;
import net.minecraft.WorldVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.main.GameConfig;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.server.packs.DownloadQueue;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.util.HttpUtil;
import org.slf4j.Logger;

public class DownloadedPackSource implements AutoCloseable {
  private static final Component SERVER_NAME = Component.translatable("resourcePack.server.name");
  
  private static final Pattern SHA1 = Pattern.compile("^[a-fA-F0-9]{40}$");
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final RepositorySource EMPTY_SOURCE = result -> {
    
    };
  
  private static final PackSelectionConfig DOWNLOADED_PACK_SELECTION = new PackSelectionConfig(true, Pack.Position.TOP, true);
  
  private static final PackLoadFeedback LOG_ONLY_FEEDBACK = new PackLoadFeedback() {
      public void reportUpdate(UUID id, PackLoadFeedback.Update update) {
        DownloadedPackSource.LOGGER.debug("Downloaded pack {} changed state to {}", id, update);
      }
      
      public void reportFinalResult(UUID id, PackLoadFeedback.FinalResult result) {
        DownloadedPackSource.LOGGER.debug("Downloaded pack {} finished with state {}", id, result);
      }
    };
  
  private final Minecraft minecraft;
  
  private RepositorySource packSource = EMPTY_SOURCE;
  
  private PackReloadConfig.Callbacks pendingReload;
  
  private final ServerPackManager manager;
  
  private final DownloadQueue downloadQueue;
  
  private PackSource packType = PackSource.SERVER;
  
  private PackLoadFeedback packFeedback = LOG_ONLY_FEEDBACK;
  
  private int packIdSerialNumber;
  
  public DownloadedPackSource(Minecraft minecraft, Path packCache, GameConfig.UserData user) {
    this.minecraft = minecraft;
    try {
      this.downloadQueue = new DownloadQueue(packCache);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to open download queue in directory " + String.valueOf(packCache), e);
    } 
    Objects.requireNonNull(minecraft);
    Executor executor = minecraft::schedule;
    this













      
      .manager = new ServerPackManager(createDownloader(this.downloadQueue, executor, user.user, user.proxy), new PackLoadFeedback() {
          public void reportUpdate(UUID id, PackLoadFeedback.Update result) {
            DownloadedPackSource.this.packFeedback.reportUpdate(id, result);
          }
          
          public void reportFinalResult(UUID id, PackLoadFeedback.FinalResult result) {
            DownloadedPackSource.this.packFeedback.reportFinalResult(id, result);
          }
        },  createReloadConfig(), createUpdateScheduler(executor), ServerPackManager.PackPromptStatus.PENDING);
  }
  
  private HttpUtil.DownloadProgressListener createDownloadNotifier(final int totalCount) {
    return new HttpUtil.DownloadProgressListener() {
        private final SystemToast.SystemToastId toastId = new SystemToast.SystemToastId();
        
        private Component title = Component.empty();
        
        private Component message = null;
        
        private int count;
        
        private int failCount;
        
        private OptionalLong totalBytes = OptionalLong.empty();
        
        private void updateToast() {
          DownloadedPackSource.this.minecraft.execute(() -> SystemToast.addOrUpdate(DownloadedPackSource.this.minecraft.gui.toastManager(), this.toastId, this.title, this.message));
        }
        
        private void updateProgress(long bytesSoFar) {
          if (this.totalBytes.isPresent()) {
            this.message = Component.translatable("download.pack.progress.percent", new Object[] { bytesSoFar * 100L / this.totalBytes.getAsLong() });
          } else {
            this.message = Component.translatable("download.pack.progress.bytes", new Object[] { Unit.humanReadable(bytesSoFar) });
          } 
          updateToast();
        }
        
        public void requestStart() {
          this.count++;
          this.title = Component.translatable("download.pack.title", new Object[] { this.count, totalCount });
          updateToast();
          DownloadedPackSource.LOGGER.debug("Starting pack {}/{} download", Integer.valueOf(this.count), Integer.valueOf(totalCount));
        }
        
        public void downloadStart(OptionalLong sizeBytes) {
          DownloadedPackSource.LOGGER.debug("File size = {} bytes", sizeBytes);
          this.totalBytes = sizeBytes;
          updateProgress(0L);
        }
        
        public void downloadedBytes(long bytesSoFar) {
          DownloadedPackSource.LOGGER.debug("Progress for pack {}: {} bytes", Integer.valueOf(this.count), Long.valueOf(bytesSoFar));
          updateProgress(bytesSoFar);
        }
        
        public void requestFinished(boolean success) {
          if (!success) {
            DownloadedPackSource.LOGGER.info("Pack {} failed to download", Integer.valueOf(this.count));
            this.failCount++;
          } else {
            DownloadedPackSource.LOGGER.debug("Download ended for pack {}", Integer.valueOf(this.count));
          } 
          if (this.count == totalCount)
            if (this.failCount > 0) {
              this.title = Component.translatable("download.pack.failed", new Object[] { this.failCount, totalCount });
              this.message = null;
              updateToast();
            } else {
              SystemToast.forceHide(DownloadedPackSource.this.minecraft.gui.toastManager(), this.toastId);
            }  
        }
      };
  }
  
  private PackDownloader createDownloader(final DownloadQueue downloadQueue, final Executor mainThreadExecutor, final User user, final Proxy proxy) {
    return new PackDownloader() {
        private static final int MAX_PACK_SIZE_BYTES = 262144000;
        
        private static final HashFunction CACHE_HASHING_FUNCTION = Hashing.sha1();
        
        private Map<String, String> createDownloadHeaders() {
          WorldVersion version = SharedConstants.getCurrentVersion();
          return Map.of("X-Minecraft-Username", 
              user.getName(), "X-Minecraft-UUID", 
              UndashedUuid.toString(user.getProfileId()), "X-Minecraft-Version", 
              version.name(), "X-Minecraft-Version-ID", 
              version.id(), "X-Minecraft-Pack-Format", 
              String.valueOf(version.packVersion(PackType.CLIENT_RESOURCES)), "User-Agent", "Minecraft Java/" + 
              version.name());
        }
        
        public void download(Map<UUID, DownloadQueue.DownloadRequest> requests, Consumer<DownloadQueue.BatchResult> output) {
          downloadQueue.downloadBatch(new DownloadQueue.BatchConfig(CACHE_HASHING_FUNCTION, 262144000, 


                
                createDownloadHeaders(), proxy, 
                
                DownloadedPackSource.this.createDownloadNotifier(requests.size())), requests)

            
            .thenAcceptAsync(output, mainThreadExecutor);
        }
      };
  }
  
  private Runnable createUpdateScheduler(final Executor mainThreadExecutor) {
    return new Runnable() {
        private boolean scheduledInMainExecutor;
        
        private boolean hasUpdates;
        
        public void run() {
          this.hasUpdates = true;
          if (!this.scheduledInMainExecutor) {
            this.scheduledInMainExecutor = true;
            mainThreadExecutor.execute(this::runAllUpdates);
          } 
        }
        
        private void runAllUpdates() {
          while (this.hasUpdates) {
            this.hasUpdates = false;
            DownloadedPackSource.this.manager.tick();
          } 
          this.scheduledInMainExecutor = false;
        }
      };
  }
  
  private PackReloadConfig createReloadConfig() {
    return this::startReload;
  }
  
  private List<Pack> loadRequestedPacks(List<PackReloadConfig.IdAndPath> packsToLoad) {
    List<Pack> packs = new ArrayList<>(packsToLoad.size());
    for (PackReloadConfig.IdAndPath idAndPath : (Iterable<PackReloadConfig.IdAndPath>)Lists.reverse(packsToLoad)) {
      String name = String.format(Locale.ROOT, "server/%08X/%s", this.packIdSerialNumber++, idAndPath.id());
      Path path = idAndPath.path();
      PackLocationInfo packLocationInfo = new PackLocationInfo(name, SERVER_NAME, this.packType, 


          
          Optional.empty());
      Pack.ResourcesSupplier resources = new FilePackResources.FileResourcesSupplier(path);
      PackFormat currentPackVersion = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
      Pack.Metadata metadata = Pack.readPackMetadata(packLocationInfo, resources, currentPackVersion, PackType.CLIENT_RESOURCES);
      if (metadata == null) {
        LOGGER.warn("Invalid pack metadata in {}, ignoring all", path);
        return null;
      } 
      packs.add(new Pack(packLocationInfo, resources, metadata, DOWNLOADED_PACK_SELECTION));
    } 
    return packs;
  }
  
  public RepositorySource createRepositorySource() {
    return output -> this.packSource.loadPacks(output);
  }
  
  private static RepositorySource configureSource(List<Pack> packs) {
    if (packs.isEmpty())
      return EMPTY_SOURCE; 
    Objects.requireNonNull(packs);
    return packs::forEach;
  }
  
  private void startReload(PackReloadConfig.Callbacks callbacks) {
    this.pendingReload = callbacks;
    List<PackReloadConfig.IdAndPath> normalPacks = callbacks.packsToLoad();
    List<Pack> packs = loadRequestedPacks(normalPacks);
    if (packs == null) {
      callbacks.onFailure(false);
      List<PackReloadConfig.IdAndPath> recoveryPacks = callbacks.packsToLoad();
      packs = loadRequestedPacks(recoveryPacks);
      if (packs == null) {
        LOGGER.warn("Double failure in loading server packs");
        packs = List.of();
      } 
    } 
    this.packSource = configureSource(packs);
    this.minecraft.reloadResourcePacks();
  }
  
  public void onRecovery() {
    if (this.pendingReload != null) {
      this.pendingReload.onFailure(false);
      List<Pack> packs = loadRequestedPacks(this.pendingReload.packsToLoad());
      if (packs == null) {
        LOGGER.warn("Double failure in loading server packs");
        packs = List.of();
      } 
      this.packSource = configureSource(packs);
    } 
  }
  
  public void onRecoveryFailure() {
    if (this.pendingReload != null) {
      this.pendingReload.onFailure(true);
      this.pendingReload = null;
      this.packSource = EMPTY_SOURCE;
    } 
  }
  
  public void onReloadSuccess() {
    if (this.pendingReload != null) {
      this.pendingReload.onSuccess();
      this.pendingReload = null;
    } 
  }
  
  private static HashCode tryParseSha1Hash(String hash) {
    if (hash != null && SHA1.matcher(hash).matches())
      return HashCode.fromString(hash.toLowerCase(Locale.ROOT)); 
    return null;
  }
  
  public void pushPack(UUID id, URL url, String hash) {
    HashCode parsedHash = tryParseSha1Hash(hash);
    this.manager.pushPack(id, url, parsedHash);
  }
  
  public void pushLocalPack(UUID id, Path path) {
    this.manager.pushLocalPack(id, path);
  }
  
  public void popPack(UUID id) {
    this.manager.popPack(id);
  }
  
  public void popAll() {
    this.manager.popAll();
  }
  
  private static PackLoadFeedback createPackResponseSender(final Connection connection) {
    return new PackLoadFeedback() {
        public void reportUpdate(UUID id, PackLoadFeedback.Update result) {
          DownloadedPackSource.LOGGER.debug("Pack {} changed status to {}", id, result);
          switch (result) {
            default:
              throw new MatchException(null, null);
            case ACCEPTED:
            
            case DOWNLOADED:
              break;
          } 
          ServerboundResourcePackPacket.Action response = ServerboundResourcePackPacket.Action.DOWNLOADED;
          connection.send(new ServerboundResourcePackPacket(id, response));
        }
        
        public void reportFinalResult(UUID id, PackLoadFeedback.FinalResult result) {
          DownloadedPackSource.LOGGER.debug("Pack {} changed status to {}", id, result);
          switch (result) {
            default:
              throw new MatchException(null, null);
            case APPLIED:
            
            case DOWNLOAD_FAILED:
            
            case DECLINED:
            
            case DISCARDED:
            
            case ACTIVATION_FAILED:
              break;
          } 
          ServerboundResourcePackPacket.Action response = ServerboundResourcePackPacket.Action.FAILED_RELOAD;
          connection.send(new ServerboundResourcePackPacket(id, response));
        }
      };
  }
  
  public void configureForServerControl(Connection connection, ServerPackManager.PackPromptStatus packPromptStatus) {
    this.packType = PackSource.SERVER;
    this.packFeedback = createPackResponseSender(connection);
    switch (packPromptStatus) {
      case ALLOWED:
        this.manager.allowServerPacks();
        break;
      case DECLINED:
        this.manager.rejectServerPacks();
        break;
      case PENDING:
        this.manager.resetPromptStatus();
        break;
    } 
  }
  
  public void configureForLocalWorld() {
    this.packType = PackSource.WORLD;
    this.packFeedback = LOG_ONLY_FEEDBACK;
    this.manager.allowServerPacks();
  }
  
  public void allowServerPacks() {
    this.manager.allowServerPacks();
  }
  
  public void rejectServerPacks() {
    this.manager.rejectServerPacks();
  }
  
  public CompletableFuture<Void> waitForPackFeedback(final UUID packId) {
    final CompletableFuture<Void> result = new CompletableFuture<>();
    final PackLoadFeedback original = this.packFeedback;
    this.packFeedback = new PackLoadFeedback() {
        public void reportUpdate(UUID id, PackLoadFeedback.Update result) {
          original.reportUpdate(id, result);
        }
        
        public void reportFinalResult(UUID id, PackLoadFeedback.FinalResult status) {
          if (packId.equals(id)) {
            DownloadedPackSource.this.packFeedback = original;
            if (status == PackLoadFeedback.FinalResult.APPLIED) {
              result.complete(null);
            } else {
              result.completeExceptionally(new IllegalStateException("Failed to apply pack " + String.valueOf(id) + ", reason: " + String.valueOf(status)));
            } 
          } 
          original.reportFinalResult(id, status);
        }
      };
    return result;
  }
  
  public void cleanupAfterDisconnect() {
    this.manager.popAll();
    this.packFeedback = LOG_ONLY_FEEDBACK;
    this.manager.resetPromptStatus();
  }
  
  public void close() throws IOException {
    this.downloadQueue.close();
  }
}
