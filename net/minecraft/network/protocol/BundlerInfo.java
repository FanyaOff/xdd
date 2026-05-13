package net.minecraft.network.protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public interface BundlerInfo {
  public static final int BUNDLE_SIZE_LIMIT = 4096;
  
  static <T extends net.minecraft.network.PacketListener, P extends BundlePacket<? super T>> BundlerInfo createForPacket(final PacketType<P> bundlePacketType, final Function<Iterable<Packet<? super T>>, P> constructor, final BundleDelimiterPacket<? super T> delimiterPacket) {
    return new BundlerInfo() {
        public void unbundlePacket(Packet<?> packet, Consumer<Packet<?>> output) {
          if (packet.type() == bundlePacketType) {
            BundlePacket bundlePacket = (BundlePacket)packet;
            output.accept(delimiterPacket);
            bundlePacket.subPackets().forEach(output);
            output.accept(delimiterPacket);
          } else {
            output.accept(packet);
          } 
        }
        
        public BundlerInfo.Bundler startPacketBundling(Packet<?> packet) {
          if (packet == delimiterPacket)
            return new BundlerInfo.Bundler(this) {
                private final List<Packet<? super T>> bundlePackets = new ArrayList<>();
                
                public Packet<?> addPacket(Packet<?> packet) {
                  if (packet == delimiterPacket)
                    return constructor.apply(this.bundlePackets); 
                  Packet<T> castPacket = (Packet<T>)packet;
                  if (this.bundlePackets.size() >= 4096)
                    throw new IllegalStateException("Too many packets in a bundle"); 
                  this.bundlePackets.add(castPacket);
                  return null;
                }
              }; 
          return null;
        }
      };
  }
  
  void unbundlePacket(Packet<?> paramPacket, Consumer<Packet<?>> paramConsumer);
  
  Bundler startPacketBundling(Packet<?> paramPacket);
  
  public static interface Bundler {
    Packet<?> addPacket(Packet<?> param1Packet);
  }
}
