package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.util.Date;
import net.minecraft.network.chat.Component;

public class IpBanListEntry extends BanListEntry<String> {
  public IpBanListEntry(String address) {
    this(address, null, null, null, null);
  }
  
  public IpBanListEntry(String address, Date created, String source, Date expires, String reason) {
    super(address, created, source, expires, reason);
  }
  
  public Component getDisplayName() {
    return Component.literal(String.valueOf(getUser()));
  }
  
  public IpBanListEntry(JsonObject object) {
    super(createIpInfo(object), object);
  }
  
  private static String createIpInfo(JsonObject object) {
    return object.has("ip") ? object.get("ip").getAsString() : null;
  }
  
  protected void serialize(JsonObject object) {
    if (getUser() == null)
      return; 
    object.addProperty("ip", getUser());
    super.serialize(object);
  }
}
