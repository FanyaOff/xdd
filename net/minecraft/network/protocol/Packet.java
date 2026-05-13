package net.minecraft.network.protocol;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.codec.StreamMemberEncoder;

public interface Packet<T extends net.minecraft.network.PacketListener> {
  PacketType<? extends Packet<T>> type();
  
  void handle(T paramT);
  
  default boolean isSkippable() {
    return false;
  }
  
  default boolean isTerminal() {
    return false;
  }
  
  static <B extends io.netty.buffer.ByteBuf, T extends Packet<?>> StreamCodec<B, T> codec(StreamMemberEncoder<B, T> writer, StreamDecoder<B, T> reader) {
    return StreamCodec.ofMember(writer, reader);
  }
}
