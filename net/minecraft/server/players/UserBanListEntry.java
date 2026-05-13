package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.util.Date;
import net.minecraft.network.chat.Component;

public class UserBanListEntry extends BanListEntry<NameAndId> {
  private static final Component MESSAGE_UNKNOWN_USER = Component.translatable("commands.banlist.entry.unknown");
  
  public UserBanListEntry(NameAndId user) {
    this(user, null, null, null, null);
  }
  
  public UserBanListEntry(NameAndId user, Date created, String source, Date expires, String reason) {
    super(user, created, source, expires, reason);
  }
  
  public UserBanListEntry(JsonObject object) {
    super(NameAndId.fromJson(object), object);
  }
  
  protected void serialize(JsonObject object) {
    if (getUser() == null)
      return; 
    getUser().appendTo(object);
    super.serialize(object);
  }
  
  public Component getDisplayName() {
    NameAndId user = getUser();
    return (user != null) ? Component.literal(user.name()) : MESSAGE_UNKNOWN_USER;
  }
}
