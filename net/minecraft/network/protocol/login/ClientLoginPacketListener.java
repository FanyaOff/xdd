package net.minecraft.network.protocol.login;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.cookie.ClientCookiePacketListener;

public interface ClientLoginPacketListener extends ClientCookiePacketListener {
  default ConnectionProtocol protocol() {
    return ConnectionProtocol.LOGIN;
  }
  
  void handleHello(ClientboundHelloPacket paramClientboundHelloPacket);
  
  void handleLoginFinished(ClientboundLoginFinishedPacket paramClientboundLoginFinishedPacket);
  
  void handleDisconnect(ClientboundLoginDisconnectPacket paramClientboundLoginDisconnectPacket);
  
  void handleCompression(ClientboundLoginCompressionPacket paramClientboundLoginCompressionPacket);
  
  void handleCustomQuery(ClientboundCustomQueryPacket paramClientboundCustomQueryPacket);
}
