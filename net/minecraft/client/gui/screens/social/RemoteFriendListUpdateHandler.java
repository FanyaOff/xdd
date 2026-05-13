package net.minecraft.client.gui.screens.social;

import com.mojang.authlib.yggdrasil.FriendsService;
import com.mojang.authlib.yggdrasil.response.FriendData;
import com.mojang.authlib.yggdrasil.response.FriendDto;
import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.FriendToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.slf4j.Logger;

public final class RemoteFriendListUpdateHandler {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final long FOREGROUND_INTERVAL_NANOS = TimeUnit.MINUTES.toNanos(1L);
  
  private static final long BACKGROUND_INTERVAL_NANOS = TimeUnit.MINUTES.toNanos(5L);
  
  private static final long POLL_INTERVAL_SECONDS = 1L;
  
  private final FriendsService friendsService;
  
  private final Minecraft minecraft;
  
  private final ScheduledExecutorService scheduler;
  
  private final AtomicBoolean updateInProgress = new AtomicBoolean(false);
  
  private final AtomicBoolean enabled = new AtomicBoolean(false);
  
  private final Set<Runnable> updateListeners = new CopyOnWriteArraySet<>();
  
  private volatile long lastUpdateNanos = 0L;
  
  private volatile FriendData latestFriendData = FriendData.empty();
  
  private volatile State state = State.LOADING;
  
  private volatile Set<FriendDto> knownFriends = new HashSet<>();
  
  private volatile Set<FriendDto> knownIncoming = new HashSet<>();
  
  private volatile Set<FriendDto> knownOutgoing = new HashSet<>();
  
  private ScheduledFuture<?> scheduledTick;
  
  public RemoteFriendListUpdateHandler(FriendsService friendsService, Minecraft minecraft) {
    this.friendsService = friendsService;
    this.minecraft = minecraft;
    this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
          Thread thread = new Thread(runnable, "Friends List");
          thread.setDaemon(true);
          return thread;
        });
  }
  
  private void runBackgroundTick() {
    if (this.updateInProgress.get() || !this.enabled.get())
      return; 
    long now = System.nanoTime();
    if (this.lastUpdateNanos == 0L || now - this.lastUpdateNanos >= getUpdateIntervalNanos())
      runUpdateFriendDataInternal(); 
  }
  
  public FriendData getLatestFriendData() {
    return this.latestFriendData;
  }
  
  public State getState() {
    return this.state;
  }
  
  public void addUpdateListener(Runnable listener) {
    this.updateListeners.add(listener);
  }
  
  public void removeUpdateListener(Runnable listener) {
    this.updateListeners.remove(listener);
  }
  
  private long getUpdateIntervalNanos() {
    Screen screen = this.minecraft.gui.screen();
    if (screen instanceof net.minecraft.client.gui.screens.friends.FriendsOverlayScreen)
      return FOREGROUND_INTERVAL_NANOS; 
    return BACKGROUND_INTERVAL_NANOS;
  }
  
  void runUpdateFriendDataInternal() {
    if (!this.updateInProgress.compareAndSet(false, true)) {
      LOGGER.debug("Attempted to run Friends List update but update is already in progress");
      return;
    } 
    LOGGER.debug("Performing Friends List update");
    AtomicReference<FriendData> friendData = new AtomicReference<>(FriendData.empty());
    boolean shouldNotifyListeners = false;
    try {
      Objects.requireNonNull(friendData);
      FriendsService.ResultCode resultCode = this.friendsService.getFriendData(friendData::set);
      State newState = mapResultCodeToState(resultCode);
      State previousState = this.state;
      boolean stateTransition = (previousState != newState);
      this.state = newState;
      if (resultCode != FriendsService.ResultCode.SUCCESS) {
        LOGGER.warn("Friends List update failed with result code: {}", resultCode);
        shouldNotifyListeners = true;
        return;
      } 
      FriendData data = friendData.get();
      this.latestFriendData = data;
      boolean dataChanged = detectChangesAndShowToast(data, previousState);
      shouldNotifyListeners = (dataChanged || stateTransition);
    } catch (Throwable e) {
      LOGGER.warn("Failed to update friend data", e);
    } finally {
      this.updateInProgress.set(false);
      this.lastUpdateNanos = System.nanoTime();
      if (shouldNotifyListeners)
        notifyListeners(); 
    } 
  }
  
  private static State mapResultCodeToState(FriendsService.ResultCode resultCode) {
    switch (resultCode) {
      default:
        throw new MatchException(null, null);
      case TEMPORARY_UNAVAILABLE:
      case FORBIDDEN:
      case SERVICE_NOT_AVAILABLE:
      case TOO_MANY_REQUESTS:
      
      case CONNECTION_ISSUE:
      
      case UPGRADE_NEEDED:
      
      case UNKNOWN_PROFILE:
      
      case GENERIC_ERROR:
      case ERROR:
      
      case SUCCESS:
        break;
    } 
    return 




      
      State.SUCCESS;
  }
  
  @FunctionalInterface
  private static interface SkinToastEmitter {
    void emit(Minecraft param1Minecraft, String param1String, PlayerSkin param1PlayerSkin);
  }
  
  private void notifyListeners() {
    if (this.updateListeners.isEmpty())
      return; 
    LOGGER.debug("Notifying {} Friends List update listeners", Integer.valueOf(this.updateListeners.size()));
    this.minecraft.execute(() -> {
          for (Runnable listener : this.updateListeners) {
            try {
              listener.run();
            } catch (Throwable e) {
              LOGGER.warn("Friends List callback failed", e);
            } 
          } 
        });
  }
  
  private boolean detectChangesAndShowToast(FriendData friendData, State previousState) {
    Set<FriendDto> currentFriends = new HashSet<>(friendData.friends());
    Set<FriendDto> currentIncoming = new HashSet<>(friendData.incomingRequests());
    Set<FriendDto> currentOutgoing = new HashSet<>(friendData.outgoingRequests());
    if (previousState != State.SUCCESS) {
      this.knownFriends = currentFriends;
      this.knownIncoming = currentIncoming;
      this.knownOutgoing = currentOutgoing;
      return true;
    } 
    if (!isInGameAndToastsDisabled()) {
      for (FriendDto friendDto : currentFriends) {
        if (!this.knownFriends.contains(friendDto)) {
          if (this.knownOutgoing.contains(friendDto) || this.knownIncoming.contains(friendDto)) {
            emitToastWithSkin(friendDto.profileId(), friendDto.name(), FriendToast::showFriendRequestAccepted);
            continue;
          } 
          emitToastWithSkin(friendDto.profileId(), friendDto.name(), FriendToast::showFriendAdded);
        } 
      } 
      for (FriendDto friendDto : currentIncoming) {
        if (!this.knownIncoming.contains(friendDto) && !currentFriends.contains(friendDto))
          emitToastWithSkin(friendDto.profileId(), friendDto.name(), FriendToast::showFriendRequestReceived); 
      } 
      for (FriendDto friendDto : currentOutgoing) {
        if (!this.knownOutgoing.contains(friendDto) && !currentFriends.contains(friendDto))
          this.minecraft.execute(() -> FriendToast.showFriendRequestSent(this.minecraft, friendDto.name())); 
      } 
    } 
    boolean hasChanges = (!this.knownFriends.equals(currentFriends) || !this.knownIncoming.equals(currentIncoming) || !this.knownOutgoing.equals(currentOutgoing));
    this.knownFriends = currentFriends;
    this.knownIncoming = currentIncoming;
    this.knownOutgoing = currentOutgoing;
    return hasChanges;
  }
  
  private boolean isInGameAndToastsDisabled() {
    return (this.minecraft.level != null && !this.minecraft.options.inGameNotification().get());
  }
  
  private void emitToastWithSkin(UUID playerId, String playerName, SkinToastEmitter emitter) {
    this.minecraft.execute(() -> {
          PlayerSkin skin = this.minecraft.playerSkinRenderCache().getOrDefault(ResolvableProfile.createUnresolved(playerId)).playerSkin();
          emitter.emit(this.minecraft, playerName, skin);
        });
  }
  
  public CompletableFuture<Void> forceUpdate() {
    if (!this.enabled.get() || this.scheduler.isShutdown())
      return CompletableFuture.completedFuture(null); 
    CompletableFuture<Void> future = new CompletableFuture<>();
    try {
      this.scheduler.execute(() -> {
            try {
              runUpdateFriendDataInternal();
            } finally {
              future.complete(null);
            } 
          });
    } catch (Throwable e) {
      LOGGER.warn("Failed to schedule forced Friends List update", e);
      future.complete(null);
    } 
    return future;
  }
  
  public synchronized void start() {
    if (this.scheduler.isShutdown()) {
      LOGGER.warn("Attempted to start Friends List updater but scheduler is already shut down");
      return;
    } 
    if (!this.enabled.compareAndSet(false, true))
      return; 
    if (this.scheduledTick == null || this.scheduledTick.isCancelled() || this.scheduledTick.isDone())
      this.scheduledTick = this.scheduler.scheduleWithFixedDelay(this::runBackgroundTick, 0L, 1L, TimeUnit.SECONDS); 
  }
  
  public synchronized void stop() {
    this.enabled.set(false);
    if (this.scheduledTick != null) {
      this.scheduledTick.cancel(false);
      this.scheduledTick = null;
    } 
  }
  
  public synchronized void close() {
    stop();
    this.scheduler.shutdownNow();
  }
  
  public enum State {
    LOADING, UPGRADE_NEEDED, CONNECTION_ISSUE, USER_MAY_LACK_ACTIVE_PROFILE, TEMPORARY_UNAVAILABLE, GENERIC_ERROR, SUCCESS;
  }
}
