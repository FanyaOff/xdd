package net.minecraft.client.multiplayer.p2p;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.UUID;
import net.minecraft.client.multiplayer.p2p.client.JsonRpcException;

public final class SignalingErrorMapper {
  private static final String FIELD_CODE = "Code";
  
  private static final String FIELD_MESSAGE = "Message";
  
  private static final String DATA_MISSING_IDENTITY = "MissingOrExpiredIdentity";
  
  private static final String DATA_UNKNOWN_PLAYER = "UnknownPlayer";
  
  private static final int CODE_PLAYER_UNREACHABLE = 1;
  
  private static final int CODE_MESSAGE_DELIVERY_FAILED = 2;
  
  private static final int CODE_TURN_AUTH_FAILED = 3;
  
  public static SignalingException fromJsonRpc(UUID peerPmid, JsonRpcException err) {
    String dataCode = err.dataCode();
    String msg = serviceMessage(err);
    if (dataCode != null) {
      switch (dataCode) {
        case "MissingOrExpiredIdentity":
        
        case "UnknownPlayer":
        
        default:
          break;
      } 
      return 

        
        new SignalingException.SignalingRejectedException(peerPmid, msg);
    } 
    if (msg.contains("not registered"))
      return new SignalingException.UnknownPlayerException(peerPmid, msg); 
    return new SignalingException.SignalingRejectedException(peerPmid, msg);
  }
  
  public static SignalingException fromServiceEnvelope(JsonElement body) {
    if (body == null || !body.isJsonObject())
      return null; 
    JsonObject obj = body.getAsJsonObject();
    if (!obj.has("Code") || !obj.get("Code").isJsonPrimitive())
      return null; 
    int code = obj.get("Code").getAsInt();
    String msg = serviceEnvelopeMessage(obj);
    switch (code) {
      case 1:
      
      case 2:
      
      case 3:
      
      default:
        break;
    } 
    return 


      
      new SignalingException.SignalingRejectedException(null, msg);
  }
  
  private static String serviceMessage(JsonRpcException err) {
    JsonElement data = err.data();
    if (data != null && data.isJsonObject()) {
      String dataMessage = serviceEnvelopeMessage(data.getAsJsonObject());
      if (!dataMessage.isBlank())
        return dataMessage; 
    } 
    return err.serverMessage();
  }
  
  private static String serviceEnvelopeMessage(JsonObject obj) {
    JsonElement message = obj.get("Message");
    return (message != null && message.isJsonPrimitive()) ? message.getAsString() : "";
  }
}
