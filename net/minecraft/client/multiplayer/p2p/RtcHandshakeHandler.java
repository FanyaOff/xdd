package net.minecraft.client.multiplayer.p2p;

import com.mojang.logging.LogUtils;
import dev.onvoid.webrtc.PeerConnectionFactory;
import dev.onvoid.webrtc.RTCConfiguration;
import dev.onvoid.webrtc.RTCIceCandidate;
import dev.onvoid.webrtc.RTCIceServer;
import dev.onvoid.webrtc.logging.LogSink;
import dev.onvoid.webrtc.logging.Logging;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.p2p.client.SignalingServiceClient;
import net.minecraft.client.network.webrtc.RtcChannel;
import net.minecraft.client.network.webrtc.RtcHandshake;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.telemetry.events.P2PTelemetryEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.login.LoginProtocols;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import org.slf4j.Logger;

final class RtcHandshakeHandler {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final long PENDING_HANDSHAKE_TIMEOUT_SECONDS = 10L;
  
  private final Minecraft minecraft;
  
  private final SignalingServiceClient signaling;
  
  private final P2PManager manager;
  
  private final ConcurrentHashMap<UUID, RtcHandshake> handshakes = new ConcurrentHashMap<>();
  
  private PeerConnectionFactory factory;
  
  private final SignalingServiceClient.ConnectionListener connectionListener = new SignalingServiceClient.ConnectionListener() {
      public void onSignalingError(UUID peerPmid, SignalingException cause) {
        if (peerPmid == null) {
          RtcHandshakeHandler.LOGGER.debug("Signaling error: {}", cause.getClass().getSimpleName());
          return;
        } 
        RtcHandshake handshake = RtcHandshakeHandler.this.getHandshake(peerPmid);
        if (handshake != null)
          handshake.abort("signaling error: " + cause.getClass().getSimpleName()); 
      }
    };
  
  public RtcHandshakeHandler(Minecraft minecraft, SignalingServiceClient signaling, P2PManager manager) {
    this.minecraft = minecraft;
    this.signaling = signaling;
    this.manager = manager;
    signaling.setWebRtcSignalingHandler(this::handleWebRtc);
    signaling.addConnectionListener(this.connectionListener);
  }
  
  private PeerConnectionFactory getPeerConnectionFactory() {
    if (this.factory == null) {
      if (SharedConstants.DEBUG_NATIVE_WEBRTC_LOGS)
        Logging.addLogSink(Logging.Severity.INFO, new WebRtcLogSink()); 
      this.factory = new PeerConnectionFactory();
    } 
    return this.factory;
  }
  
  public boolean hasHandshake(UUID peerPmid) {
    return this.handshakes.containsKey(peerPmid);
  }
  
  public RtcHandshake getHandshake(UUID peerPmid) {
    return this.handshakes.get(peerPmid);
  }
  
  public CompletableFuture<Void> startHandshake(UUID peerPmid, String sessionId) {
    return startHandshake(peerPmid, sessionId, true, handshake -> handshake.createOffer().thenApply(sdp -> SignalingMessage.offer(handshake.id(), sdp)));
  }
  
  public void closeHostHandshakes() {
    this.handshakes.values().forEach(h -> {
          if (!h.isInitiator())
            h.abort("Host stopped"); 
        });
  }
  
  public void cancelInitiatorHandshakes() {
    this.handshakes.values().forEach(h -> {
          if (h.isInitiator())
            h.abort("handshake cancelled"); 
        });
  }
  
  public synchronized void shutdown() {
    this.signaling.removeConnectionListener(this.connectionListener);
    this.handshakes.values().forEach(handshake -> handshake.abort("shutdown"));
    this.handshakes.clear();
    if (this.factory != null) {
      this.factory.dispose();
      this.factory = null;
    } 
  }
  
  private void handleWebRtc(UUID fromPmid, SignalingMessage.WebRtc msg) {
    assert false : "Decompilation failed at line #122 -> offsets [0]";
    assert false : "Decompilation failed at line #123 -> offsets [54]";
    assert false : "Decompilation failed at line #124 -> offsets [70]";
    assert false : "Decompilation failed at line #125 -> offsets [86]";
    assert false : "Decompilation failed at line #127 -> offsets [99]";
  }
  
  private void handleOffer(UUID fromPmid, SignalingMessage.WebRtc.Offer msg) {
    if (!this.manager.isHostingP2P()) {
      LOGGER.debug("Ignoring offer (not hosting)");
      return;
    } 
    if (!this.minecraft.getPlayerSocialManager().isFriendsPmid(fromPmid)) {
      LOGGER.debug("Ignoring offer (not a friend)");
      return;
    } 
    if (!this.manager.consumeAcceptedJoinRequest(fromPmid, msg.sessionId())) {
      LOGGER.debug("Ignoring offer for session {} (join request was not accepted)", msg.sessionId());
      return;
    } 
    startHandshake(fromPmid, msg.sessionId(), false, handshake -> 
        handshake.acceptOffer(msg.sdp()).thenApply(sdp -> SignalingMessage.answer(handshake.id(), sdp)))
      .exceptionally(paramThrowable -> null);
  }
  
  private void handleAnswer(UUID fromPmid, SignalingMessage.WebRtc.Answer msg) {
    RtcHandshake existing = getHandshake(fromPmid);
    if (existing == null || !existing.isInitiator()) {
      LOGGER.debug("Ignoring answer for session {} (no initiator handshake)", msg.sessionId());
      return;
    } 
    if (!existing.id().equals(msg.sessionId())) {
      LOGGER.debug("Ignoring stale answer for session {} (current={})", msg.sessionId(), existing.id());
      return;
    } 
    existing.applyAnswer(msg.sdp()).exceptionally(err -> {
          existing.abort("answer failed: " + err.getMessage());
          return null;
        });
  }
  
  private void handleIceCandidate(UUID fromPmid, SignalingMessage.WebRtc.IceCandidate msg) {
    RtcHandshake handshake = getHandshake(fromPmid);
    if (handshake == null) {
      LOGGER.trace("Dropping ICE candidate for session {} (no handshake)", msg.sessionId());
      return;
    } 
    if (!handshake.id().equals(msg.sessionId())) {
      LOGGER.trace("Dropping stale ICE candidate for session {} (current={})", msg.sessionId(), handshake.id());
      return;
    } 
    RTCIceCandidate candidate = msg.candidate().toRtcIceCandidate();
    handshake.addRemoteIceCandidate(candidate).exceptionally(err -> {
          LOGGER.warn("Failed to add remote ICE candidate for session {}: {}", msg.sessionId(), err.getMessage());
          return null;
        });
  }
  
  private CompletableFuture<Void> startHandshake(UUID peerPmid, String sessionId, boolean initiator, Function<RtcHandshake, CompletableFuture<SignalingMessage>> sdpOp) {
    if (this.handshakes.containsKey(peerPmid))
      return CompletableFuture.failedFuture(new IllegalStateException("Handshake already in progress")); 
    CompletableFuture<Void> result = new CompletableFuture<>();
    Instant attemptStart = Instant.now();
    AtomicReference<Instant> signalingDoneAt = new AtomicReference<>();
    P2PTelemetryEvent.State telemetry = new P2PTelemetryEvent.State();
    this.signaling.requestTurnAuth()
      .thenCompose(turnAuth -> {
          RtcHandshake handshake = createHandshake(peerPmid, sessionId, initiator, turnAuth, result, telemetry);
          if (handshake == null) {
            result.completeExceptionally(new IllegalStateException("Failed to establish P2P handshake"));
            return CompletableFuture.completedFuture(null);
          } 
          if (initiator)
            result.whenComplete((paramVoid, error) -> P2PTelemetryEvent.INSTANCE.send((error == null), telemetry, attemptStart, 
                  signalingDoneAt.get(), Instant.now())); 
          return sdpOp.apply(handshake)
            .thenCompose(sdpMsg -> this.signaling.sendClientMessage(peerPmid, sdpMsg))
            .whenComplete((paramVoid, error) -> {
                if (error != null) {
                  telemetry.setFailureStage(P2PTelemetryEvent.FailureStage.SIGNALING);
                  handshake.abort("SDP exchange failed: " + error.getMessage());
                  result.completeExceptionally(error);
                } else {
                  signalingDoneAt.set(Instant.now());
                } 
              });
        }).whenComplete((paramVoid, error) -> {
          if (error != null) {
            LOGGER.warn("P2P handshake failed for session {}: {}", sessionId, error.toString());
            telemetry.setFailureStage(P2PTelemetryEvent.FailureStage.SIGNALING);
            result.completeExceptionally(error);
          } 
        });
    return result;
  }
  
  private RtcHandshake createHandshake(UUID peerPmid, String sessionId, boolean initiator, RTCIceServer turnAuth, CompletableFuture<Void> result, P2PTelemetryEvent.State telemetry) {
    RtcHandshake handshake;
    RTCConfiguration config = new RTCConfiguration();
    config.iceServers.add(turnAuth);
    config.portAllocatorConfig.setDisableTcp(true).setEnableIpv6(true).setEnableIpv6OnWifi(true);
    synchronized (this) {
      handshake = new RtcHandshake(getPeerConnectionFactory(), config, sessionId, initiator, candidate -> 
          this.signaling.sendClientMessage(peerPmid, SignalingMessage.iceCandidate(sessionId, candidate)).exceptionally(err -> {
              LOGGER.warn("Failed to send ICE candidate for session {}: {}", sessionId, err.getMessage());
              return null;
            }));
      if (this.handshakes.putIfAbsent(peerPmid, handshake) != null) {
        handshake.abort("Duplicate");
        return null;
      } 
    } 
    CompletableFuture.delayedExecutor(10L, TimeUnit.SECONDS).execute(() -> {
          if (result.isDone())
            return; 
          telemetry.setFailureStage(P2PTelemetryEvent.FailureStage.TIMEOUT);
          handshake.abort("Handshake timeout");
        });
    handshake.onIceInfo(info -> telemetry.setIceInfo(info.local(), info.remote()));
    handshake.future().whenComplete((handshakeResult, err) -> {
          this.handshakes.remove(peerPmid, handshake);
          this.manager.notifyJoinStateChanged();
          if (err != null) {
            if (!result.isDone()) {
              telemetry.setFailureStage(P2PTelemetryEvent.FailureStage.ICE_CONNECT);
              result.completeExceptionally(err);
            } 
            return;
          } 
          if (!result.complete(null)) {
            RtcChannel.dispose(handshakeResult);
            return;
          } 
          if (handshake.isInitiator()) {
            joinHost(handshakeResult);
          } else {
            UUID profileId = this.minecraft.getPlayerSocialManager().getPresenceHandler().getProfileIdFromPmid(peerPmid);
            if (profileId == null) {
              handshake.abort("No profile ID for peer");
              return;
            } 
            acceptGuest(handshakeResult, profileId);
          } 
        });
    return handshake;
  }
  
  private void joinHost(RtcHandshake.HandshakeResult handshakeResult) {
    this.minecraft.execute(() -> {
          if (this.minecraft.level != null || this.minecraft.getSingleplayerServer() != null)
            this.minecraft.disconnectWithProgressScreen(false); 
          Connection connection = Connection.fromChannel(new RtcChannel(handshakeResult), PacketFlow.CLIENTBOUND, this.minecraft.getDebugOverlay().getBandwidthLogger());
          connection.initiateServerboundPlayConnection("rtc-peer", 0, LoginProtocols.SERVERBOUND, LoginProtocols.CLIENTBOUND, new ClientHandshakePacketListenerImpl(connection, this.minecraft, new ServerData("Online", "rtc-peer", ServerData.Type.ONLINE), null, false, null, paramComponent -> {
                
                }, new LevelLoadTracker(), null), false);
          connection.send(new ServerboundHelloPacket(this.minecraft.getUser().getName(), this.minecraft.getUser().getProfileId()));
          this.minecraft.setPendingConnection(connection);
        });
  }
  
  private void acceptGuest(RtcHandshake.HandshakeResult handshakeResult, UUID profileId) {
    IntegratedServer server = this.minecraft.getSingleplayerServer();
    if (server == null) {
      RtcChannel.dispose(handshakeResult);
      return;
    } 
    server.execute(() -> {
          if (server.isPublishedOnline()) {
            server.getConnection().acceptChannel(new RtcChannel(handshakeResult), profileId);
          } else {
            RtcChannel.dispose(handshakeResult);
          } 
        });
  }
  
  private static final class WebRtcLogSink implements LogSink {
    private static final Logger LOGGER = LogUtils.getLogger();
    
    public void onLogMessage(Logging.Severity severity, String message) {
      switch (severity) {
        case VERBOSE:
          LOGGER.trace(message);
          break;
        case INFO:
          LOGGER.info(message);
          break;
        case WARNING:
          LOGGER.warn(message);
          break;
        case ERROR:
          LOGGER.error(message);
          break;
      } 
    }
  }
}
