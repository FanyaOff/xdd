package net.minecraft.client.multiplayer;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.multiplayer.CodeOfConductScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.TickablePacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.configuration.ClientConfigurationPacketListener;
import net.minecraft.network.protocol.configuration.ClientboundCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ClientboundRegistryDataPacket;
import net.minecraft.network.protocol.configuration.ClientboundResetChatPacket;
import net.minecraft.network.protocol.configuration.ClientboundSelectKnownPacks;
import net.minecraft.network.protocol.configuration.ClientboundUpdateEnabledFeaturesPacket;
import net.minecraft.network.protocol.configuration.ServerboundAcceptCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ServerboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ServerboundSelectKnownPacks;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import org.slf4j.Logger;

public class ClientConfigurationPacketListenerImpl extends ClientCommonPacketListenerImpl implements ClientConfigurationPacketListener, TickablePacketListener {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final Component DISCONNECTED_MESSAGE = Component.translatable("multiplayer.disconnect.code_of_conduct");
  
  private final LevelLoadTracker levelLoadTracker;
  
  private final GameProfile localGameProfile;
  
  private FeatureFlagSet enabledFeatures;
  
  private final RegistryAccess.Frozen receivedRegistries;
  
  private final RegistryDataCollector registryDataCollector = new RegistryDataCollector();
  
  private KnownPacksManager knownPacks;
  
  protected ChatComponent.State chatState;
  
  private boolean seenCodeOfConduct;
  
  public ClientConfigurationPacketListenerImpl(Minecraft minecraft, Connection connection, CommonListenerCookie cookie) {
    super(minecraft, connection, cookie);
    this.levelLoadTracker = cookie.levelLoadTracker();
    this.localGameProfile = cookie.localGameProfile();
    this.receivedRegistries = cookie.receivedRegistries();
    this.enabledFeatures = cookie.enabledFeatures();
    this.chatState = cookie.chatState();
  }
  
  public boolean isAcceptingMessages() {
    return this.connection.isConnected();
  }
  
  protected void handleCustomPayload(CustomPacketPayload payload) {
    handleUnknownCustomPayload(payload);
  }
  
  private void handleUnknownCustomPayload(CustomPacketPayload payload) {
    LOGGER.warn("Unknown custom packet payload: {}", payload.type().id());
  }
  
  public void handleRegistryData(ClientboundRegistryDataPacket packet) {
    PacketUtils.ensureRunningOnSameThread((Packet<PacketListener>)packet, this, this.minecraft.packetProcessor());
    this.registryDataCollector.appendContents(packet.registry(), packet.entries());
  }
  
  public void handleUpdateTags(ClientboundUpdateTagsPacket packet) {
    PacketUtils.ensureRunningOnSameThread((Packet<PacketListener>)packet, this, this.minecraft.packetProcessor());
    this.registryDataCollector.appendTags(packet.getTags());
  }
  
  public void handleEnabledFeatures(ClientboundUpdateEnabledFeaturesPacket packet) {
    this.enabledFeatures = FeatureFlags.REGISTRY.fromNames(packet.features());
  }
  
  public void handleSelectKnownPacks(ClientboundSelectKnownPacks packet) {
    PacketUtils.ensureRunningOnSameThread((Packet<PacketListener>)packet, this, this.minecraft.packetProcessor());
    if (this.knownPacks == null)
      this.knownPacks = new KnownPacksManager(); 
    List<KnownPack> selected = this.knownPacks.trySelectingPacks(packet.knownPacks());
    send(new ServerboundSelectKnownPacks(selected));
  }
  
  public void handleResetChat(ClientboundResetChatPacket packet) {
    this.chatState = null;
  }
  
  private <T> T runWithResources(Function<ResourceProvider, T> operation) {
    if (this.knownPacks == null)
      return operation.apply(ResourceProvider.EMPTY); 
    try (CloseableResourceManager manager = this.knownPacks.createResourceManager()) {
      return operation.apply(manager);
    } 
  }
  
  public void handleCodeOfConduct(ClientboundCodeOfConductPacket packet) {
    PacketUtils.ensureRunningOnSameThread((Packet<PacketListener>)packet, this, this.minecraft.packetProcessor());
    if (this.seenCodeOfConduct)
      throw new IllegalStateException("Server sent duplicate Code of Conduct"); 
    this.seenCodeOfConduct = true;
    String codeOfConduct = packet.codeOfConduct();
    if (this.serverData != null && this.serverData.hasAcceptedCodeOfConduct(codeOfConduct)) {
      send(ServerboundAcceptCodeOfConductPacket.INSTANCE);
    } else {
      Screen lastScreen = this.minecraft.gui.screen();
      this.minecraft.gui.setScreen(new CodeOfConductScreen(this.serverData, lastScreen, codeOfConduct, accepted -> {
              if (accepted) {
                send(ServerboundAcceptCodeOfConductPacket.INSTANCE);
                this.minecraft.gui.setScreen(lastScreen);
              } else {
                createDialogAccess().disconnect(DISCONNECTED_MESSAGE);
              } 
            }));
    } 
  }
  
  public void handleConfigurationFinished(ClientboundFinishConfigurationPacket packet) {
    PacketUtils.ensureRunningOnSameThread((Packet<PacketListener>)packet, this, this.minecraft.packetProcessor());
    RegistryAccess.Frozen registries = runWithResources(knownPacksProvider -> this.registryDataCollector.collectGameRegistries(knownPacksProvider, this.receivedRegistries, this.connection.isMemoryConnection()));
    IntegratedServer localServer = this.minecraft.getSingleplayerServer();
    if (localServer != null)
      registries = filterRegistries(localServer.registryAccess(), registries.listRegistryKeys()); 
    this.connection.setupInboundProtocol((ProtocolInfo)GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(registries)), new ClientPacketListener(this.minecraft, this.connection, new CommonListenerCookie(this.levelLoadTracker, this.localGameProfile, this.telemetryManager, registries, this.enabledFeatures, this.serverBrand, this.serverData, this.postDisconnectScreen, this.serverCookies, this.chatState, this.customReportDetails, 













            
            serverLinks(), this.seenPlayers, this.seenInsecureChatWarning)));
    this.connection.send(ServerboundFinishConfigurationPacket.INSTANCE);
    this.connection.setupOutboundProtocol(GameProtocols.SERVERBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(registries), new GameProtocols.Context(this) {
            public boolean hasInfiniteMaterials() {
              return true;
            }
          }));
  }
  
  private static RegistryAccess.Frozen filterRegistries(RegistryAccess.Frozen original, Stream<ResourceKey<? extends Registry<?>>> keysToInclude) {
    Objects.requireNonNull(original);
    List<? extends Registry<?>> filteredRegistries = keysToInclude.<Registry<?>>map(original::lookupOrThrow).toList();
    return new RegistryAccess.ImmutableRegistryAccess(filteredRegistries).freeze();
  }
  
  public void tick() {
    sendDeferredPackets();
  }
  
  public void onDisconnect(DisconnectionDetails reason) {
    super.onDisconnect(reason);
    this.minecraft.clearDownloadedResourcePacks();
  }
  
  protected DialogConnectionAccess createDialogAccess() {
    return new ClientCommonPacketListenerImpl.CommonDialogAccess(this) {
        public void runCommand(String command, Screen activeScreen) {
          ClientConfigurationPacketListenerImpl.LOGGER.warn("Commands are not supported in configuration phase, trying to run '{}'", command);
        }
      };
  }
}
