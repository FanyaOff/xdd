package net.minecraft.network.protocol.login;

import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.cookie.ServerCookiePacketListener;

public interface ServerLoginPacketListener extends ServerCookiePacketListener {
  default ConnectionProtocol protocol() {
    return ConnectionProtocol.LOGIN;
  }
  
  void handleHello(ServerboundHelloPacket paramServerboundHelloPacket);
  
  void handleKey(ServerboundKeyPacket paramServerboundKeyPacket);
  
  void handleCustomQueryPacket(ServerboundCustomQueryAnswerPacket paramServerboundCustomQueryAnswerPacket);
  
  void handleLoginAcknowledgement(ServerboundLoginAcknowledgedPacket paramServerboundLoginAcknowledgedPacket);
}
