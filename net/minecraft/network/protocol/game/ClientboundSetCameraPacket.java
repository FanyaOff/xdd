package net.minecraft.network.protocol.game;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public class ClientboundSetCameraPacket implements Packet<ClientGamePacketListener> {
  public static final StreamCodec<FriendlyByteBuf, ClientboundSetCameraPacket> STREAM_CODEC = Packet.codec(ClientboundSetCameraPacket::write, ClientboundSetCameraPacket::new);
  
  private final int cameraId;
  
  public ClientboundSetCameraPacket(Entity camera) {
    this.cameraId = camera.getId();
  }
  
  private ClientboundSetCameraPacket(FriendlyByteBuf input) {
    this.cameraId = input.readVarInt();
  }
  
  private void write(FriendlyByteBuf output) {
    output.writeVarInt(this.cameraId);
  }
  
  public PacketType<ClientboundSetCameraPacket> type() {
    return GamePacketTypes.CLIENTBOUND_SET_CAMERA;
  }
  
  public void handle(ClientGamePacketListener listener) {
    listener.handleSetCamera(this);
  }
  
  public Entity getEntity(Level level) {
    return level.getEntity(this.cameraId);
  }
}
