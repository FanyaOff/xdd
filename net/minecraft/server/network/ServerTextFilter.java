package net.minecraft.server.network;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.internal.Streams;
import com.google.gson.stream.JsonWriter;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.FilterMask;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.LenientJsonParser;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import net.minecraft.util.thread.ConsecutiveExecutor;
import org.slf4j.Logger;

public abstract class ServerTextFilter implements AutoCloseable {
  protected static final Logger LOGGER = LogUtils.getLogger();
  
  private static final AtomicInteger WORKER_COUNT = new AtomicInteger(1);
  
  private static final ThreadFactory THREAD_FACTORY = runnable -> new Thread(runnable, "Chat-Filter-Worker-" + WORKER_COUNT.getAndIncrement());
  
  private final URL chatEndpoint;
  
  private final MessageEncoder chatEncoder;
  
  private final IgnoreStrategy chatIgnoreStrategy;
  
  private final ExecutorService workerPool;
  
  protected static ExecutorService createWorkerPool(int maxConcurrentRequests) {
    return Executors.newFixedThreadPool(maxConcurrentRequests, THREAD_FACTORY);
  }
  
  protected ServerTextFilter(URL chatEndpoint, MessageEncoder chatEncoder, IgnoreStrategy chatIgnoreStrategy, ExecutorService workerPool) {
    this.chatIgnoreStrategy = chatIgnoreStrategy;
    this.workerPool = workerPool;
    this.chatEndpoint = chatEndpoint;
    this.chatEncoder = chatEncoder;
  }
  
  protected static URL getEndpoint(URI host, JsonObject source, String id, String def) throws MalformedURLException {
    String endpointConfig = getEndpointFromConfig(source, id, def);
    return host.resolve("/" + endpointConfig).toURL();
  }
  
  protected static String getEndpointFromConfig(JsonObject source, String id, String def) {
    return (source != null) ? GsonHelper.getAsString(source, id, def) : def;
  }
  
  public static ServerTextFilter createFromConfig(DedicatedServerProperties config) {
    String textFilteringConfig = config.textFilteringConfig;
    if (StringUtil.isBlank(textFilteringConfig))
      return null; 
    switch (config.textFilteringVersion) {
      case 0:
      
      case 1:
      
      default:
        LOGGER.warn("Could not create text filter - unsupported text filtering version used");
        break;
    } 
    return null;
  }
  
  protected CompletableFuture<FilteredText> requestMessageProcessing(GameProfile sender, String message, IgnoreStrategy ignoreStrategy, Executor executor) {
    if (message.isEmpty())
      return CompletableFuture.completedFuture(FilteredText.EMPTY); 
    return CompletableFuture.supplyAsync(() -> {
          JsonObject object = this.chatEncoder.encode(sender, message);
          try {
            JsonObject result = processRequestResponse(object, this.chatEndpoint);
            return filterText(message, ignoreStrategy, result);
          } catch (Exception e) {
            LOGGER.warn("Failed to validate message '{}'", message, e);
            return FilteredText.fullyFiltered(message);
          } 
        }, executor);
  }
  
  protected FilterMask parseMask(String message, JsonArray removedChars, IgnoreStrategy ignoreStrategy) {
    if (removedChars.isEmpty())
      return FilterMask.PASS_THROUGH; 
    if (ignoreStrategy.shouldIgnore(message, removedChars.size()))
      return FilterMask.FULLY_FILTERED; 
    FilterMask mask = new FilterMask(message.length());
    for (int i = 0; i < removedChars.size(); i++)
      mask.setFiltered(removedChars.get(i).getAsInt()); 
    return mask;
  }
  
  public void close() {
    this.workerPool.shutdownNow();
  }
  
  protected void drainStream(InputStream input) throws IOException {
    byte[] trashcan = new byte[1024];
    while (input.read(trashcan) != -1);
  }
  
  private JsonObject processRequestResponse(JsonObject payload, URL url) throws IOException {
    HttpURLConnection connection = makeRequest(payload, url);
    try (InputStream is = connection.getInputStream()) {
      if (connection.getResponseCode() == 204)
        return new JsonObject(); 
      try {
        return LenientJsonParser.parse(new InputStreamReader(is, StandardCharsets.UTF_8)).getAsJsonObject();
      } finally {
        drainStream(is);
      } 
    } 
  }
  
  protected HttpURLConnection makeRequest(JsonObject payload, URL url) throws IOException {
    HttpURLConnection connection = getURLConnection(url);
    setAuthorizationProperty(connection);
    try(OutputStreamWriter writer = new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8); 
        JsonWriter jsonWriter = new JsonWriter(writer)) {
      Streams.write((JsonElement)payload, jsonWriter);
    } 
    int responseCode = connection.getResponseCode();
    if (responseCode < 200 || responseCode >= 300)
      throw new RequestFailedException("" + responseCode + " " + responseCode); 
    return connection;
  }
  
  protected int connectionReadTimeout() {
    return 2000;
  }
  
  protected HttpURLConnection getURLConnection(URL url) throws IOException {
    HttpURLConnection connection = (HttpURLConnection)url.openConnection();
    connection.setConnectTimeout(15000);
    connection.setReadTimeout(connectionReadTimeout());
    connection.setUseCaches(false);
    connection.setDoOutput(true);
    connection.setDoInput(true);
    connection.setRequestMethod("POST");
    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
    connection.setRequestProperty("Accept", "application/json");
    connection.setRequestProperty("User-Agent", "Minecraft server" + SharedConstants.getCurrentVersion().name());
    return connection;
  }
  
  public TextFilter createContext(GameProfile gameProfile) {
    return new PlayerContext(gameProfile);
  }
  
  protected abstract FilteredText filterText(String paramString, IgnoreStrategy paramIgnoreStrategy, JsonObject paramJsonObject);
  
  protected abstract void setAuthorizationProperty(HttpURLConnection paramHttpURLConnection);
  
  protected static class RequestFailedException extends RuntimeException {
    protected RequestFailedException(String message) {
      super(message);
    }
  }
  
  protected class PlayerContext implements TextFilter {
    protected final GameProfile profile;
    
    protected final Executor streamExecutor;
    
    protected PlayerContext(GameProfile profile) {
      this.profile = profile;
      ConsecutiveExecutor streamProcessor = new ConsecutiveExecutor(ServerTextFilter.this.workerPool, "chat stream for " + profile.name());
      Objects.requireNonNull(streamProcessor);
      this.streamExecutor = streamProcessor::schedule;
    }
    
    public CompletableFuture<List<FilteredText>> processMessageBundle(List<String> messages) {
      List<CompletableFuture<FilteredText>> requests = (List<CompletableFuture<FilteredText>>)messages.stream()
        .map(message -> ServerTextFilter.this.requestMessageProcessing(this.profile, message, ServerTextFilter.this.chatIgnoreStrategy, this.streamExecutor))
        .collect(ImmutableList.toImmutableList());
      return Util.<FilteredText>sequenceFailFast(requests)
        
        .exceptionally(e -> ImmutableList.of());
    }
    
    public CompletableFuture<FilteredText> processStreamMessage(String message) {
      return ServerTextFilter.this.requestMessageProcessing(this.profile, message, ServerTextFilter.this.chatIgnoreStrategy, this.streamExecutor);
    }
  }
  
  @FunctionalInterface
  public static interface IgnoreStrategy {
    public static final IgnoreStrategy NEVER_IGNORE = (message, removedCharCount) -> false;
    
    public static final IgnoreStrategy IGNORE_FULLY_FILTERED = (message, removedCharCount) -> (message.length() == removedCharCount);
    
    static IgnoreStrategy ignoreOverThreshold(int threshold) {
      return (message, removedCharCount) -> (removedCharCount >= threshold);
    }
    
    static IgnoreStrategy select(int hashesToDrop) {
      switch (hashesToDrop) {
        case -1:
        
        case 0:
        
        default:
          break;
      } 
      return 

        
        ignoreOverThreshold(hashesToDrop);
    }
    
    boolean shouldIgnore(String param1String, int param1Int);
  }
  
  @FunctionalInterface
  protected static interface MessageEncoder {
    JsonObject encode(GameProfile param1GameProfile, String param1String);
  }
}
