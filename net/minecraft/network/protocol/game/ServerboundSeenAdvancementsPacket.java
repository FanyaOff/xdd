package net.minecraft.network.protocol.game;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.resources.Identifier;

public class ServerboundSeenAdvancementsPacket implements Packet<ServerGamePacketListener> {
  public static final StreamCodec<FriendlyByteBuf, ServerboundSeenAdvancementsPacket> STREAM_CODEC = Packet.codec(ServerboundSeenAdvancementsPacket::write, ServerboundSeenAdvancementsPacket::new);
  
  private final Action action;
  
  private final Identifier tab;
  
  public ServerboundSeenAdvancementsPacket(Action action, Identifier tab) {
    this.action = action;
    this.tab = tab;
  }
  
  public static ServerboundSeenAdvancementsPacket openedTab(AdvancementHolder tab) {
    return new ServerboundSeenAdvancementsPacket(Action.OPENED_TAB, tab.id());
  }
  
  public static ServerboundSeenAdvancementsPacket closedScreen() {
    return new ServerboundSeenAdvancementsPacket(Action.CLOSED_SCREEN, null);
  }
  
  private ServerboundSeenAdvancementsPacket(FriendlyByteBuf input) {
    this.action = input.<Action>readEnum(Action.class);
    if (this.action == Action.OPENED_TAB) {
      this.tab = input.readIdentifier();
    } else {
      this.tab = null;
    } 
  }
  
  private void write(FriendlyByteBuf output) {
    output.writeEnum(this.action);
    if (this.action == Action.OPENED_TAB)
      output.writeIdentifier(this.tab); 
  }
  
  public PacketType<ServerboundSeenAdvancementsPacket> type() {
    return GamePacketTypes.SERVERBOUND_SEEN_ADVANCEMENTS;
  }
  
  public void handle(ServerGamePacketListener listener) {
    listener.handleSeenAdvancements(this);
  }
  
  public Action getAction() {
    return this.action;
  }
  
  public Identifier getTab() {
    return this.tab;
  }
  
  public enum Action {
    OPENED_TAB, CLOSED_SCREEN;
  }
}
