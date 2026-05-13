package net.minecraft.client.multiplayer.p2p.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.net.http.WebSocket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ScheduledExecutorService;
import net.minecraft.server.jsonrpc.JsonRPCErrors;
import net.minecraft.server.jsonrpc.JsonRPCUtils;
import net.minecraft.util.StrictJsonParser;
import org.slf4j.Logger;

public final class JsonRpcClient implements WebSocket.Listener {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int MAX_MESSAGE_BYTES = 65536;
  
  private final ScheduledExecutorService executor;
  
  private final MethodHandler methodHandler;
  
  private final Runnable onDisconnect;
  
  private final Map<Integer, CompletableFuture<JsonElement>> pendingRequests = new HashMap<>();
  
  private final StringBuilder messageBuffer = new StringBuilder();
  
  private CompletableFuture<Void> sendChain = CompletableFuture.completedFuture(null);
  
  private WebSocket webSocket;
  
  private int transactionId;
  
  public JsonRpcClient(ScheduledExecutorService executor, MethodHandler methodHandler, Runnable onDisconnect) {
    this.executor = executor;
    this.methodHandler = methodHandler;
    this.onDisconnect = onDisconnect;
  }
  
  public void onOpen(WebSocket webSocket) {
    LOGGER.debug("WebSocket connection established");
    this.executor.execute(() -> {
          this.webSocket = webSocket;
          webSocket.request(1L);
        });
  }
  
  public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
    this.executor.execute(() -> teardown(new IOException("Signaling WebSocket closed (code=" + statusCode + ", reason=" + reason + ")"), true));
    return CompletableFuture.completedFuture(null);
  }
  
  public CompletionStage<?> onText(WebSocket webSocket, CharSequence chars, boolean last) {
    String slice = chars.toString();
    this.executor.execute(() -> {
          appendAndDispatch(slice, last);
          webSocket.request(1L);
        });
    return CompletableFuture.completedFuture(null);
  }
  
  public void onError(WebSocket webSocket, Throwable error) {
    this.executor.execute(() -> teardown(new IOException("Signaling WebSocket errored", error), true));
  }
  
  private static boolean isValidResponseId(JsonElement id) {
    if (id instanceof JsonPrimitive) {
      JsonPrimitive p = (JsonPrimitive)id;
      if (p.isNumber())
        return true; 
    } 
    return false;
  }
  
  public void sendNotification(String method) {
    this.executor.execute(() -> send(JsonRPCUtils.createRequest(null, method, List.of()).toString()));
  }
  
  public void sendResponse(JsonElement id, JsonElement result) {
    this.executor.execute(() -> send(JsonRPCUtils.createSuccessResult(id, result).toString()));
  }
  
  public void sendError(JsonElement id, JsonRPCErrors error) {
    this.executor.execute(() -> send(error.createWithoutData(id).toString()));
  }
  
  public void sendError(JsonElement id, JsonRPCErrors error, String data) {
    this.executor.execute(() -> send(error.create(id, data).toString()));
  }
  
  private void send(String payload) {
    WebSocket ws = this.webSocket;
    if (ws == null)
      return; 
    this
      
      .sendChain = this.sendChain.thenCompose(paramVoid -> ws.sendText(payload, true).thenApply(paramWebSocket -> null)).exceptionally(err -> {
          LOGGER.warn("WebSocket send failed", err);
          return null;
        });
  }
  
  public CompletableFuture<?> close() {
    CompletableFuture<?> done = new CompletableFuture();
    this.executor.execute(() -> {
          WebSocket ws = this.webSocket;
          teardown(new IOException("JSON-RPC client closed"), false);
          if (ws == null || ws.isOutputClosed()) {
            done.complete(null);
          } else {
            ws.sendClose(1000, "shutdown")
              .whenComplete((paramWebSocket, paramThrowable) -> done.complete(null));
          } 
        });
    return done;
  }
  
  public CompletableFuture<JsonElement> sendRequest(String method, List<JsonElement> params) {
    CompletableFuture<JsonElement> future = new CompletableFuture<>();
    this.executor.execute(() -> {
          WebSocket ws = this.webSocket;
          if (ws == null) {
            future.completeExceptionally(new IOException("WebSocket is not connected"));
            return;
          } 
          int id = ++this.transactionId;
          String payload = JsonRPCUtils.createRequest(Integer.valueOf(id), method, params).toString();
          this.pendingRequests.put(Integer.valueOf(id), future);
          this
            
            .sendChain = this.sendChain.thenCompose(paramVoid -> ws.sendText(payload, true).thenApply(paramWebSocket -> null)).exceptionally(err -> {
                LOGGER.warn("WebSocket send failed", err);
                this.executor.execute(() -> {
                      CompletableFuture<JsonElement> pending = this.pendingRequests.remove(Integer.valueOf(id));
                      if (pending != null)
                        pending.completeExceptionally(new IOException("WebSocket send failed", err)); 
                    });
                return null;
              });
        });
    return future;
  }
  
  private void appendAndDispatch(String slice, boolean last) {
    if (this.messageBuffer.length() + slice.length() > 65536) {
      LOGGER.warn("JSON-RPC message exceeded {} bytes, dropping", Integer.valueOf(65536));
      this.messageBuffer.setLength(0);
      return;
    } 
    this.messageBuffer.append(slice);
    if (!last)
      return; 
    String full = this.messageBuffer.toString();
    this.messageBuffer.setLength(0);
    try {
      dispatch(full);
    } catch (RuntimeException e) {
      LOGGER.error("Failed to handle JSON-RPC message: {}", full, e);
    } 
  }
  
  private void dispatch(String text) {
    JsonObject obj;
    try {
      JsonElement root = StrictJsonParser.parse(text);
      if (!root.isJsonObject()) {
        LOGGER.warn("Dropping non-object JSON-RPC message");
        return;
      } 
      obj = root.getAsJsonObject();
    } catch (JsonSyntaxException e) {
      LOGGER.warn("Dropping unparseable JSON-RPC message: {}", e.getMessage());
      return;
    } 
    JsonElement id = JsonRPCUtils.getRequestId(obj);
    boolean hasId = (id != null && !id.isJsonNull());
    String method = JsonRPCUtils.getMethodName(obj);
    JsonElement result = JsonRPCUtils.getResult(obj);
    JsonObject error = JsonRPCUtils.getError(obj);
    if (method != null && result == null && error == null) {
      invokeHandler(hasId ? id : null, method, JsonRPCUtils.getParams(obj));
      return;
    } 
    if (method == null && error == null && result != null && hasId) {
      if (isValidResponseId(id)) {
        completePending(id.getAsInt(), result);
      } else {
        LOGGER.warn("Ignoring JSON-RPC response with non-numeric id: {}", id);
      } 
      return;
    } 
    if (method == null && result == null && error != null) {
      handleErrorResponse(hasId ? id : null, error);
      return;
    } 
    LOGGER.warn("Dropping invalid JSON-RPC envelope");
  }
  
  private void completePending(int id, JsonElement result) {
    CompletableFuture<JsonElement> pending = this.pendingRequests.remove(Integer.valueOf(id));
    if (pending != null) {
      pending.complete(result);
    } else {
      LOGGER.warn("Received result for unknown request id={}", Integer.valueOf(id));
    } 
  }
  
  private void handleErrorResponse(JsonElement id, JsonObject error) {
    int code = error.has("code") ? error.get("code").getAsInt() : 0;
    String message = error.has("message") ? error.get("message").getAsString() : "";
    JsonElement data = error.get("data");
    if (id == null) {
      LOGGER.error("JSON-RPC error (no id): code={} message={}", Integer.valueOf(code), message);
      return;
    } 
    if (!isValidResponseId(id)) {
      LOGGER.warn("Ignoring JSON-RPC error with non-numeric id: {}", id);
      return;
    } 
    CompletableFuture<JsonElement> pending = this.pendingRequests.remove(Integer.valueOf(id.getAsInt()));
    if (pending != null) {
      pending.completeExceptionally(new JsonRpcException(code, message, data));
    } else {
      LOGGER.warn("Received error for unknown request id={}: code={} message={}", id, code, message);
    } 
  }
  
  private void invokeHandler(JsonElement id, String method, JsonElement params) {
    try {
      this.methodHandler.onMethod(this, id, method, params);
    } catch (RuntimeException e) {
      LOGGER.error("Handler threw for method {}", method, e);
      if (id != null)
        sendError(id, JsonRPCErrors.INTERNAL_ERROR); 
    } 
  }
  
  private void teardown(Throwable cause, boolean fireDisconnect) {
    this.webSocket = null;
    this.pendingRequests.values().forEach(p -> p.completeExceptionally(cause));
    this.pendingRequests.clear();
    if (fireDisconnect)
      try {
        this.onDisconnect.run();
      } catch (RuntimeException e) {
        LOGGER.error("onDisconnect callback threw", (Throwable)e);
      }  
  }
  
  @FunctionalInterface
  public static interface MethodHandler {
    void onMethod(JsonRpcClient param1JsonRpcClient, JsonElement param1JsonElement1, String param1String, JsonElement param1JsonElement2);
  }
}
