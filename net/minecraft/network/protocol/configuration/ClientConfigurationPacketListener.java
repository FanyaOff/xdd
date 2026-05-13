package net.minecraft.network.protocol.configuration;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;

public interface ClientConfigurationPacketListener extends ClientCommonPacketListener {
  default ConnectionProtocol protocol() {
    return ConnectionProtocol.CONFIGURATION;
  }
  
  void handleCodeOfConduct(ClientboundCodeOfConductPacket paramClientboundCodeOfConductPacket);
  
  void handleConfigurationFinished(ClientboundFinishConfigurationPacket paramClientboundFinishConfigurationPacket);
  
  void handleRegistryData(ClientboundRegistryDataPacket paramClientboundRegistryDataPacket);
  
  void handleEnabledFeatures(ClientboundUpdateEnabledFeaturesPacket paramClientboundUpdateEnabledFeaturesPacket);
  
  void handleSelectKnownPacks(ClientboundSelectKnownPacks paramClientboundSelectKnownPacks);
  
  void handleResetChat(ClientboundResetChatPacket paramClientboundResetChatPacket);
}
