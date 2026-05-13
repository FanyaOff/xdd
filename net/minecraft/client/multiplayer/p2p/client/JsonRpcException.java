package net.minecraft.client.multiplayer.p2p.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class JsonRpcException extends RuntimeException {
  private final int code;
  
  private final String serverMessage;
  
  private final JsonElement data;
  
  public JsonRpcException(int code, String message, JsonElement data) {
    super("JSON-RPC error " + code + ": " + message);
    this.code = code;
    this.serverMessage = message;
    this.data = data;
  }
  
  public int code() {
    return this.code;
  }
  
  public JsonElement data() {
    return this.data;
  }
  
  public String serverMessage() {
    return this.serverMessage;
  }
  
  public String dataCode() {
    if (this.data == null || !this.data.isJsonObject())
      return null; 
    JsonObject obj = this.data.getAsJsonObject();
    JsonElement c = obj.get("Code");
    return (c != null && c.isJsonPrimitive()) ? c.getAsString() : null;
  }
}
