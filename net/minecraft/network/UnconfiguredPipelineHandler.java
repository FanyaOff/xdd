package net.minecraft.network;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandler;
import io.netty.channel.ChannelOutboundHandler;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import io.netty.util.ReferenceCountUtil;

public class UnconfiguredPipelineHandler {
  public static class Inbound extends ChannelDuplexHandler {
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
      if (msg instanceof io.netty.buffer.ByteBuf || msg instanceof net.minecraft.network.protocol.Packet) {
        ReferenceCountUtil.release(msg);
        throw new DecoderException("Pipeline has no inbound protocol configured, can't process packet " + String.valueOf(msg));
      } 
      ctx.fireChannelRead(msg);
    }
    
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
      if (msg instanceof UnconfiguredPipelineHandler.InboundConfigurationTask) {
        UnconfiguredPipelineHandler.InboundConfigurationTask configurationTask = (UnconfiguredPipelineHandler.InboundConfigurationTask)msg;
        try {
          configurationTask.run(ctx);
        } finally {
          ReferenceCountUtil.release(msg);
        } 
        promise.setSuccess();
      } else {
        ctx.write(msg, promise);
      } 
    }
  }
  
  public static class Outbound extends ChannelOutboundHandlerAdapter {
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
      if (msg instanceof net.minecraft.network.protocol.Packet) {
        ReferenceCountUtil.release(msg);
        throw new EncoderException("Pipeline has no outbound protocol configured, can't process packet " + String.valueOf(msg));
      } 
      if (msg instanceof UnconfiguredPipelineHandler.OutboundConfigurationTask) {
        UnconfiguredPipelineHandler.OutboundConfigurationTask configurationTask = (UnconfiguredPipelineHandler.OutboundConfigurationTask)msg;
        try {
          configurationTask.run(ctx);
        } finally {
          ReferenceCountUtil.release(msg);
        } 
        promise.setSuccess();
      } else {
        ctx.write(msg, promise);
      } 
    }
  }
  
  @FunctionalInterface
  public static interface InboundConfigurationTask {
    void run(ChannelHandlerContext param1ChannelHandlerContext);
    
    default InboundConfigurationTask andThen(InboundConfigurationTask otherTask) {
      return ctx -> {
          run(ctx);
          otherTask.run(ctx);
        };
    }
  }
  
  @FunctionalInterface
  public static interface OutboundConfigurationTask {
    void run(ChannelHandlerContext param1ChannelHandlerContext);
    
    default OutboundConfigurationTask andThen(OutboundConfigurationTask otherTask) {
      return ctx -> {
          run(ctx);
          otherTask.run(ctx);
        };
    }
  }
  
  public static <T extends PacketListener> InboundConfigurationTask setupInboundProtocol(ProtocolInfo<T> protocolInfo) {
    return setupInboundHandler(new PacketDecoder<>(protocolInfo));
  }
  
  private static InboundConfigurationTask setupInboundHandler(ChannelInboundHandler newHandler) {
    return ctx -> {
        ctx.pipeline().replace(ctx.name(), "decoder", (ChannelHandler)newHandler);
        ctx.channel().config().setAutoRead(true);
      };
  }
  
  public static <T extends PacketListener> OutboundConfigurationTask setupOutboundProtocol(ProtocolInfo<T> codecData) {
    return setupOutboundHandler(new PacketEncoder<>(codecData));
  }
  
  private static OutboundConfigurationTask setupOutboundHandler(ChannelOutboundHandler newHandler) {
    return ctx -> ctx.pipeline().replace(ctx.name(), "encoder", (ChannelHandler)newHandler);
  }
}
