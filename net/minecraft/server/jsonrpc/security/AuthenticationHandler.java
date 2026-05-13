package net.minecraft.server.jsonrpc.security;

import com.google.common.collect.Sets;
import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpRequest;
import io.netty.handler.codec.http.HttpResponse;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.util.AttributeKey;
import io.netty.util.concurrent.Future;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
import org.slf4j.Logger;

@io.netty.channel.ChannelHandler.Sharable
public class AuthenticationHandler extends ChannelDuplexHandler {
  private final Logger LOGGER = LogUtils.getLogger();
  
  private static final AttributeKey<Boolean> AUTHENTICATED_KEY = AttributeKey.valueOf("authenticated");
  
  private static final AttributeKey<Boolean> ATTR_WEBSOCKET_ALLOWED = AttributeKey.valueOf("websocket_auth_allowed");
  
  private static final String SUBPROTOCOL_VALUE = "minecraft-v1";
  
  private static final String SUBPROTOCOL_HEADER_PREFIX = "minecraft-v1,";
  
  public static final String BEARER_PREFIX = "Bearer ";
  
  private final SecurityConfig securityConfig;
  
  private final Set<String> allowedOrigins;
  
  public AuthenticationHandler(SecurityConfig securityConfig, String allowedOrigins) {
    this.securityConfig = securityConfig;
    this.allowedOrigins = Sets.newHashSet(allowedOrigins.split(","));
  }
  
  public void channelRead(ChannelHandlerContext context, Object msg) throws Exception {
    String clientIp = getClientIp(context);
    if (msg instanceof HttpRequest) {
      HttpRequest request = (HttpRequest)msg;
      SecurityCheckResult result = performSecurityChecks(request);
      if (result.isAllowed()) {
        context.channel().attr(AUTHENTICATED_KEY).set(Boolean.valueOf(true));
        if (result.isTokenSentInSecWebsocketProtocol())
          context.channel().attr(ATTR_WEBSOCKET_ALLOWED).set(Boolean.TRUE); 
      } else {
        this.LOGGER.debug("Authentication rejected for connection with ip {}: {}", clientIp, result.getReason());
        context.channel().attr(AUTHENTICATED_KEY).set(Boolean.valueOf(false));
        sendUnauthorizedResponse(context, result.getReason());
        return;
      } 
    } 
    Boolean isAuthenticated = (Boolean)context.channel().attr(AUTHENTICATED_KEY).get();
    if (Boolean.TRUE.equals(isAuthenticated)) {
      super.channelRead(context, msg);
    } else {
      this.LOGGER.debug("Dropping unauthenticated connection with ip {}", clientIp);
      context.close();
    } 
  }
  
  public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
    if (msg instanceof HttpResponse) {
      HttpResponse response = (HttpResponse)msg;
      if (response.status().code() == HttpResponseStatus.SWITCHING_PROTOCOLS.code() && 
        ctx.channel().attr(ATTR_WEBSOCKET_ALLOWED).get() != null && ((Boolean)ctx.channel().attr(ATTR_WEBSOCKET_ALLOWED).get()).equals(Boolean.TRUE))
        response.headers().set((CharSequence)HttpHeaderNames.SEC_WEBSOCKET_PROTOCOL, "minecraft-v1"); 
    } 
    super.write(ctx, msg, promise);
  }
  
  private SecurityCheckResult performSecurityChecks(HttpRequest request) {
    String tokenInAuthorizationHeader = parseTokenInAuthorizationHeader(request);
    if (tokenInAuthorizationHeader != null) {
      if (isValidApiKey(tokenInAuthorizationHeader))
        return SecurityCheckResult.allowed(); 
      return SecurityCheckResult.denied("Invalid API key");
    } 
    String tokenInSecWebsocketProtocolHeader = parseTokenInSecWebsocketProtocolHeader(request);
    if (tokenInSecWebsocketProtocolHeader != null) {
      if (!isAllowedOriginHeader(request))
        return SecurityCheckResult.denied("Origin Not Allowed"); 
      if (isValidApiKey(tokenInSecWebsocketProtocolHeader))
        return SecurityCheckResult.allowed(true); 
      return SecurityCheckResult.denied("Invalid API key");
    } 
    return SecurityCheckResult.denied("Missing API key");
  }
  
  private boolean isAllowedOriginHeader(HttpRequest request) {
    String originHeader = request.headers().get((CharSequence)HttpHeaderNames.ORIGIN);
    if (originHeader == null || originHeader.isEmpty())
      return false; 
    return this.allowedOrigins.contains(originHeader);
  }
  
  private String parseTokenInAuthorizationHeader(HttpRequest request) {
    String authHeader = request.headers().get((CharSequence)HttpHeaderNames.AUTHORIZATION);
    if (authHeader != null && authHeader.startsWith("Bearer "))
      return authHeader.substring("Bearer ".length()).trim(); 
    return null;
  }
  
  private String parseTokenInSecWebsocketProtocolHeader(HttpRequest request) {
    String authHeader = request.headers().get((CharSequence)HttpHeaderNames.SEC_WEBSOCKET_PROTOCOL);
    if (authHeader != null && authHeader.startsWith("minecraft-v1,"))
      return authHeader.substring("minecraft-v1,".length()).trim(); 
    return null;
  }
  
  public boolean isValidApiKey(String suppliedKey) {
    if (suppliedKey.isEmpty())
      return false; 
    byte[] suppliedKeyBytes = suppliedKey.getBytes(StandardCharsets.UTF_8);
    byte[] configuredKeyBytes = this.securityConfig.secretKey().getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(suppliedKeyBytes, configuredKeyBytes);
  }
  
  private String getClientIp(ChannelHandlerContext context) {
    InetSocketAddress remoteAddress = (InetSocketAddress)context.channel().remoteAddress();
    return remoteAddress.getAddress().getHostAddress();
  }
  
  private void sendUnauthorizedResponse(ChannelHandlerContext context, String reason) {
    String responseBody = "{\"error\":\"Unauthorized\",\"message\":\"" + reason + "\"}";
    byte[] content = responseBody.getBytes(StandardCharsets.UTF_8);
    DefaultFullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.UNAUTHORIZED, 

        
        Unpooled.wrappedBuffer(content));
    response.headers().set((CharSequence)HttpHeaderNames.CONTENT_TYPE, "application/json");
    response.headers().set((CharSequence)HttpHeaderNames.CONTENT_LENGTH, Integer.valueOf(content.length));
    response.headers().set((CharSequence)HttpHeaderNames.CONNECTION, "close");
    context.writeAndFlush(response).addListener(future -> context.close());
  }
  
  private static class SecurityCheckResult {
    private final boolean allowed;
    
    private final String reason;
    
    private final boolean tokenSentInSecWebsocketProtocol;
    
    private SecurityCheckResult(boolean allowed, String reason, boolean tokenSentInSecWebsocketProtocol) {
      this.allowed = allowed;
      this.reason = reason;
      this.tokenSentInSecWebsocketProtocol = tokenSentInSecWebsocketProtocol;
    }
    
    public static SecurityCheckResult allowed() {
      return new SecurityCheckResult(true, null, false);
    }
    
    public static SecurityCheckResult allowed(boolean tokenSentInSecWebsocketProtocol) {
      return new SecurityCheckResult(true, null, tokenSentInSecWebsocketProtocol);
    }
    
    public static SecurityCheckResult denied(String reason) {
      return new SecurityCheckResult(false, reason, false);
    }
    
    public boolean isAllowed() {
      return this.allowed;
    }
    
    public String getReason() {
      return this.reason;
    }
    
    public boolean isTokenSentInSecWebsocketProtocol() {
      return this.tokenSentInSecWebsocketProtocol;
    }
  }
}
