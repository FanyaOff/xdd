package net.minecraft.server.network;

import com.google.common.primitives.Ints;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationUnavailableException;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.logging.LogUtils;
import java.math.BigInteger;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.security.PrivateKey;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.TickablePacketListener;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import net.minecraft.network.protocol.login.ServerLoginPacketListener;
import net.minecraft.network.protocol.login.ServerboundCustomQueryAnswerPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundKeyPacket;
import net.minecraft.network.protocol.login.ServerboundLoginAcknowledgedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.notifications.ServerActivityMonitor;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Crypt;
import net.minecraft.util.CryptException;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import org.apache.commons.lang3.Validate;
import org.slf4j.Logger;

public class ServerLoginPacketListenerImpl implements ServerLoginPacketListener, TickablePacketListener {
  private static final AtomicInteger UNIQUE_THREAD_ID = new AtomicInteger(0);
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int MAX_TICKS_BEFORE_LOGIN = 600;
  
  private final byte[] challenge;
  
  private final MinecraftServer server;
  
  private final Connection connection;
  
  private final ServerActivityMonitor serverActivityMonitor;
  
  private volatile State state = State.HELLO;
  
  private int tick;
  
  private String requestedUsername;
  
  private GameProfile authenticatedProfile;
  
  private final String serverId = "";
  
  private final boolean transferred;
  
  public ServerLoginPacketListenerImpl(MinecraftServer minecraftserver, Connection connection, boolean transferred) {
    this.server = minecraftserver;
    this.connection = connection;
    this.serverActivityMonitor = this.server.getServerActivityMonitor();
    this.challenge = Ints.toByteArray(RandomSource.create().nextInt());
    this.transferred = transferred;
  }
  
  public void tick() {
    if (this.state == State.VERIFYING)
      verifyLoginAndFinishConnectionSetup(Objects.<GameProfile>requireNonNull(this.authenticatedProfile)); 
    if (this.state == State.WAITING_FOR_DUPE_DISCONNECT && 
      !isPlayerAlreadyInWorld(Objects.<GameProfile>requireNonNull(this.authenticatedProfile)))
      finishLoginAndWaitForClient(this.authenticatedProfile); 
    if (this.tick++ == 600)
      disconnect(Component.translatable("multiplayer.disconnect.slow_login")); 
  }
  
  public boolean isAcceptingMessages() {
    return this.connection.isConnected();
  }
  
  public void disconnect(Component component) {
    try {
      LOGGER.info("Disconnecting {}: {}", getUserName(), component.getString());
      this.connection.send(new ClientboundLoginDisconnectPacket(component));
      this.connection.disconnect(component);
    } catch (Exception e) {
      LOGGER.error("Error whilst disconnecting player", (Throwable)e);
    } 
  }
  
  private boolean isPlayerAlreadyInWorld(GameProfile gameProfile) {
    return (this.server.getPlayerList().getPlayer(gameProfile.id()) != null);
  }
  
  public void onDisconnect(DisconnectionDetails details) {
    LOGGER.info("{} lost connection: {}", getUserName(), details.reason().getString());
  }
  
  public String getUserName() {
    String loggableAddress = this.connection.getLoggableAddress(this.server.logIPs());
    if (this.requestedUsername != null)
      return this.requestedUsername + " (" + this.requestedUsername + ")"; 
    return loggableAddress;
  }
  
  public void handleHello(ServerboundHelloPacket packet) {
    Validate.validState((this.state == State.HELLO), "Unexpected hello packet");
    Validate.validState(StringUtil.isValidPlayerName(packet.name()), "Invalid characters in username");
    this.requestedUsername = packet.name();
    GameProfile singleplayerProfile = this.server.getSingleplayerProfile();
    if (singleplayerProfile != null && this.requestedUsername.equalsIgnoreCase(singleplayerProfile.name())) {
      startClientVerification(singleplayerProfile);
      return;
    } 
    if (this.server.usesAuthentication() && !this.connection.isMemoryConnection()) {
      this.state = State.KEY;
      this.connection.send(new ClientboundHelloPacket("", this.server.getKeyPair().getPublic().getEncoded(), this.challenge, true));
    } else {
      startClientVerification(UUIDUtil.createOfflineProfile(this.requestedUsername));
    } 
  }
  
  private void startClientVerification(GameProfile profile) {
    this.authenticatedProfile = profile;
    this.state = State.VERIFYING;
  }
  
  private void verifyLoginAndFinishConnectionSetup(GameProfile profile) {
    PlayerList playerList = this.server.getPlayerList();
    Component error = playerList.canPlayerLogin(this.connection.getRemoteAddress(), new NameAndId(profile));
    if (error != null) {
      disconnect(error);
    } else if (this.connection.getIntendedProfileId() != null && !profile.id().equals(this.connection.getIntendedProfileId())) {
      disconnect(CommonComponents.CONNECT_FAILED);
    } else {
      if (this.server.getCompressionThreshold() >= 0 && !this.connection.isMemoryConnection())
        this.connection.send(new ClientboundLoginCompressionPacket(this.server.getCompressionThreshold()), PacketSendListener.thenRun(() -> this.connection.setupCompression(this.server.getCompressionThreshold(), true))); 
      boolean waitForDisconnection = playerList.disconnectAllPlayersWithProfile(profile.id());
      if (waitForDisconnection) {
        this.state = State.WAITING_FOR_DUPE_DISCONNECT;
      } else {
        finishLoginAndWaitForClient(profile);
      } 
    } 
  }
  
  private void finishLoginAndWaitForClient(GameProfile gameProfile) {
    this.state = State.PROTOCOL_SWITCHING;
    this.connection.send(new ClientboundLoginFinishedPacket(gameProfile));
  }
  
  public void handleKey(ServerboundKeyPacket packet) {
    final String digest;
    Validate.validState((this.state == State.KEY), "Unexpected key packet");
    try {
      PrivateKey serverPrivateKey = this.server.getKeyPair().getPrivate();
      if (!packet.isChallengeValid(this.challenge, serverPrivateKey))
        throw new IllegalStateException("Protocol error"); 
      SecretKey secretKey = packet.getSecretKey(serverPrivateKey);
      digest = new BigInteger(Crypt.digestData("", this.server.getKeyPair().getPublic(), secretKey)).toString(16);
      this.state = State.AUTHENTICATING;
      if (!this.connection.isSecureTransport()) {
        Cipher decryptCipher = Crypt.getCipher(2, secretKey);
        Cipher encryptCipher = Crypt.getCipher(1, secretKey);
        this.connection.setEncryptionKey(decryptCipher, encryptCipher);
      } 
    } catch (CryptException e) {
      throw new IllegalStateException("Protocol error", e);
    } 
    Thread thread = new Thread("User Authenticator #" + UNIQUE_THREAD_ID.incrementAndGet()) {
        public void run() {
          String name = Objects.<String>requireNonNull(ServerLoginPacketListenerImpl.this.requestedUsername, "Player name not initialized");
          try {
            ProfileResult result = ServerLoginPacketListenerImpl.this.server.services().sessionService().hasJoinedServer(name, digest, getAddress());
            if (result != null) {
              GameProfile profile = result.profile();
              ServerLoginPacketListenerImpl.LOGGER.info("UUID of player {} is {}", profile.name(), profile.id());
              ServerLoginPacketListenerImpl.this.serverActivityMonitor.reportLoginActivity();
              ServerLoginPacketListenerImpl.this.startClientVerification(profile);
            } else if (ServerLoginPacketListenerImpl.this.server.isSingleplayer() && !ServerLoginPacketListenerImpl.this.connection.isSecureTransport()) {
              ServerLoginPacketListenerImpl.LOGGER.warn("Failed to verify username but will let them in anyway!");
              ServerLoginPacketListenerImpl.this.startClientVerification(UUIDUtil.createOfflineProfile(name));
            } else {
              ServerLoginPacketListenerImpl.this.disconnect(Component.translatable("multiplayer.disconnect.unverified_username"));
              ServerLoginPacketListenerImpl.LOGGER.error("Username '{}' tried to join with an invalid session", name);
            } 
          } catch (AuthenticationUnavailableException ignored) {
            if (ServerLoginPacketListenerImpl.this.server.isSingleplayer() && !ServerLoginPacketListenerImpl.this.connection.isSecureTransport()) {
              ServerLoginPacketListenerImpl.LOGGER.warn("Authentication servers are down but will let them in anyway!");
              ServerLoginPacketListenerImpl.this.startClientVerification(UUIDUtil.createOfflineProfile(name));
            } else {
              ServerLoginPacketListenerImpl.this.disconnect(Component.translatable("multiplayer.disconnect.authservers_down"));
              ServerLoginPacketListenerImpl.LOGGER.error("Couldn't verify username because servers are unavailable");
            } 
          } 
        }
        
        private InetAddress getAddress() {
          SocketAddress remoteAddress = ServerLoginPacketListenerImpl.this.connection.getRemoteAddress();
          InetSocketAddress inetSocketAddress = (InetSocketAddress)remoteAddress;
          return (ServerLoginPacketListenerImpl.this.server.getPreventProxyConnections() && remoteAddress instanceof InetSocketAddress) ? inetSocketAddress.getAddress() : null;
        }
      };
    thread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(LOGGER));
    thread.start();
  }
  
  public void handleCustomQueryPacket(ServerboundCustomQueryAnswerPacket packet) {
    disconnect(ServerCommonPacketListenerImpl.DISCONNECT_UNEXPECTED_QUERY);
  }
  
  public void handleLoginAcknowledgement(ServerboundLoginAcknowledgedPacket packet) {
    Validate.validState((this.state == State.PROTOCOL_SWITCHING), "Unexpected login acknowledgement packet");
    this.connection.setupOutboundProtocol(ConfigurationProtocols.CLIENTBOUND);
    CommonListenerCookie cookie = CommonListenerCookie.createInitial(Objects.<GameProfile>requireNonNull(this.authenticatedProfile), this.transferred);
    ServerConfigurationPacketListenerImpl configPacketListener = new ServerConfigurationPacketListenerImpl(this.server, this.connection, cookie);
    this.connection.setupInboundProtocol(ConfigurationProtocols.SERVERBOUND, configPacketListener);
    configPacketListener.startConfiguration();
    this.state = State.ACCEPTED;
  }
  
  public void fillListenerSpecificCrashDetails(CrashReport report, CrashReportCategory connectionDetails) {
    connectionDetails.setDetail("Login phase", (CrashReportDetail<String>)(() -> this.state.toString()));
  }
  
  public void handleCookieResponse(ServerboundCookieResponsePacket packet) {
    disconnect(ServerCommonPacketListenerImpl.DISCONNECT_UNEXPECTED_QUERY);
  }
  
  private enum State {
    HELLO, KEY, AUTHENTICATING, NEGOTIATING, VERIFYING, WAITING_FOR_DUPE_DISCONNECT, PROTOCOL_SWITCHING, ACCEPTED;
  }
}
