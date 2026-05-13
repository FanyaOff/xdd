package net.minecraft.network.protocol.handshake;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.resources.Identifier;

public class HandshakePacketTypes {
  public static final PacketType<ClientIntentionPacket> CLIENT_INTENTION = createServerbound("intention");
  
  private static <T extends net.minecraft.network.protocol.Packet<ServerHandshakePacketListener>> PacketType<T> createServerbound(String id) {
    return new PacketType(PacketFlow.SERVERBOUND, Identifier.withDefaultNamespace(id));
  }
}
