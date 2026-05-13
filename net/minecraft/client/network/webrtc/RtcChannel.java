package net.minecraft.client.network.webrtc;

import com.mojang.logging.LogUtils;
import dev.onvoid.webrtc.RTCDataChannel;
import dev.onvoid.webrtc.RTCDataChannelBuffer;
import dev.onvoid.webrtc.RTCDataChannelObserver;
import dev.onvoid.webrtc.RTCDataChannelState;
import dev.onvoid.webrtc.RTCPeerConnection;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.AbstractChannel;
import io.netty.channel.Channel;
import io.netty.channel.ChannelConfig;
import io.netty.channel.ChannelMetadata;
import io.netty.channel.ChannelOutboundBuffer;
import io.netty.channel.ChannelPromise;
import io.netty.channel.DefaultChannelConfig;
import io.netty.channel.EventLoop;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import net.minecraft.network.Connection;
import org.slf4j.Logger;

public final class RtcChannel extends AbstractChannel {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final ChannelMetadata METADATA = new ChannelMetadata(false);
  
  private static final int MAX_CHUNK_SIZE = 262144;
  
  private static final long HIGH_WATER_MARK = 1048576L;
  
  private static final long LOW_WATER_MARK = 262144L;
  
  private static final int BACKPRESSURE_FLAG = 1;
  
  private final RtcHandshake.HandshakeResult handshakeResult;
  
  private final ChannelConfig config = new DefaultChannelConfig((Channel)this);
  
  private volatile boolean closed;
  
  private volatile boolean activated;
  
  private boolean writeStalled;
  
  public RtcChannel(RtcHandshake.HandshakeResult handshakeResult) {
    super(null);
    this.handshakeResult = handshakeResult;
    attr(Connection.SECURE_TRANSPORT).set(Boolean.TRUE);
  }
  
  public ChannelMetadata metadata() {
    return METADATA;
  }
  
  public ChannelConfig config() {
    return this.config;
  }
  
  protected AbstractChannel.AbstractUnsafe newUnsafe() {
    return new RtcUnsafe(this);
  }
  
  protected boolean isCompatible(EventLoop loop) {
    return loop instanceof io.netty.channel.SingleThreadEventLoop;
  }
  
  public boolean isOpen() {
    return !this.closed;
  }
  
  public boolean isActive() {
    return (this.activated && !this.closed);
  }
  
  protected SocketAddress localAddress0() {
    return new InetSocketAddress("rtc-local", 0);
  }
  
  protected SocketAddress remoteAddress0() {
    return new InetSocketAddress("rtc-remote", 0);
  }
  
  protected void doRegister(ChannelPromise promise) {
    LOGGER.debug("doRegister, DataChannel state={}", this.handshakeResult.dataChannel().getState());
    RTCDataChannelState initial = this.handshakeResult.dataChannel().getState();
    eventLoop().execute(() -> {
          handleStateChange(initial);
          this.handshakeResult.dataChannel().registerObserver(new RTCDataChannelObserver() {
                public void onMessage(RTCDataChannelBuffer buffer) {
                  ByteBuf copy = Unpooled.copiedBuffer(buffer.data);
                  RtcChannel.this.eventLoop().execute(() -> RtcChannel.this.handleMessage(copy));
                }
                
                public void onStateChange() {
                  RTCDataChannelState state = RtcChannel.this.handshakeResult.dataChannel().getState();
                  RtcChannel.LOGGER.debug("DataChannel state -> {}", state);
                  RtcChannel.this.eventLoop().execute(() -> RtcChannel.this.handleStateChange(state));
                }
                
                public void onBufferedAmountChange(long previousAmount) {
                  if (RtcChannel.this.handshakeResult.dataChannel().getBufferedAmount() <= 262144L)
                    RtcChannel.this.eventLoop().execute(() -> RtcChannel.this.setWriteStalled(false)); 
                }
              });
          promise.setSuccess();
        });
  }
  
  protected void doBind(SocketAddress localAddress) {
    throw new UnsupportedOperationException("RtcChannel cannot be bound");
  }
  
  protected void doDisconnect() {
    closeFromTransport();
  }
  
  protected void doClose() {
    if (this.closed)
      return; 
    this.closed = true;
    dispose(this.handshakeResult);
  }
  
  public static void dispose(RtcHandshake.HandshakeResult handshakeResult) {
    dispose(handshakeResult.peerConnection(), handshakeResult.dataChannel());
  }
  
  public static void dispose(RTCPeerConnection peerConnection, RTCDataChannel dataChannel) {
    if (dataChannel != null) {
      try {
        dataChannel.unregisterObserver();
      } catch (RuntimeException e) {
        LOGGER.warn("RtcChannel.unregisterObserver threw", (Throwable)e);
      } 
      try {
        dataChannel.close();
      } catch (RuntimeException e) {
        LOGGER.warn("RtcChannel.close threw", (Throwable)e);
      } 
      try {
        dataChannel.dispose();
      } catch (RuntimeException e) {
        LOGGER.warn("RtcChannel.dispose threw", (Throwable)e);
      } 
    } 
    try {
      peerConnection.close();
    } catch (RuntimeException e) {
      LOGGER.warn("RtcChannel.peerConnection.close threw", (Throwable)e);
    } 
  }
  
  protected void doBeginRead() {}
  
  protected void doWrite(ChannelOutboundBuffer in) throws Exception {
    Object msg;
    while ((msg = in.current()) != null) {
      if (msg instanceof ByteBuf) {
        ByteBuf buf = (ByteBuf)msg;
        writeByteBuf(buf);
      } 
      in.remove();
      if (this.handshakeResult.dataChannel().getBufferedAmount() >= 1048576L) {
        setWriteStalled(true);
        return;
      } 
    } 
  }
  
  private void writeByteBuf(ByteBuf buf) throws Exception {
    int remaining = buf.readableBytes();
    int idx = buf.readerIndex();
    while (remaining > 0) {
      int chunk = Math.min(remaining, 262144);
      byte[] bytes = new byte[chunk];
      buf.getBytes(idx, bytes);
      try {
        this.handshakeResult.dataChannel().send(new RTCDataChannelBuffer(ByteBuffer.wrap(bytes), true));
      } catch (Exception e) {
        LOGGER.error("[P2P-Netty] Failed to send DataChannel message", (Throwable)e);
        throw e;
      } 
      idx += chunk;
      remaining -= chunk;
    } 
  }
  
  private void setWriteStalled(boolean stalled) {
    if (this.closed || stalled == this.writeStalled)
      return; 
    this.writeStalled = stalled;
    ChannelOutboundBuffer outbound = unsafe().outboundBuffer();
    if (outbound != null)
      outbound.setUserDefinedWritability(1, !stalled); 
    if (!stalled)
      unsafe().flush(); 
  }
  
  private void handleMessage(ByteBuf buf) {
    if (this.closed || !this.activated || !this.config.isAutoRead()) {
      buf.release();
      return;
    } 
    pipeline().fireChannelRead(buf);
    pipeline().fireChannelReadComplete();
  }
  
  private void handleStateChange(RTCDataChannelState state) {
    if (this.closed)
      return; 
    switch (state) {
      case OPEN:
        if (!this.activated) {
          LOGGER.info("DataChannel OPEN, activating channel");
          this.activated = true;
          pipeline().fireChannelActive();
        } 
        break;
      case CLOSING:
      case CLOSED:
        closeFromTransport();
        break;
    } 
  }
  
  private void closeFromTransport() {
    if (this.closed)
      return; 
    LOGGER.debug("Closing RtcChannel from transport");
    unsafe().close(voidPromise());
  }
  
  private final class RtcUnsafe extends AbstractChannel.AbstractUnsafe {
    private RtcUnsafe(RtcChannel this$0) {
      super(this$0);
    }
    
    public void connect(SocketAddress remote, SocketAddress local, ChannelPromise promise) {
      promise.setFailure(new UnsupportedOperationException("RtcChannel is already connected to its RTCDataChannel"));
    }
  }
}
