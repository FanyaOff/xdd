package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.io.File;
import java.util.Objects;
import net.minecraft.server.notifications.NotificationService;

public class ServerOpList extends StoredUserList<NameAndId, ServerOpListEntry> {
  public ServerOpList(File file, NotificationService notificationService) {
    super(file, notificationService);
  }
  
  protected StoredUserEntry<NameAndId> createEntry(JsonObject object) {
    return new ServerOpListEntry(object);
  }
  
  public String[] getUserList() {
    return (String[])getEntries().stream().map(StoredUserEntry::getUser).filter(Objects::nonNull).map(NameAndId::name).toArray(x$0 -> new String[x$0]);
  }
  
  public boolean add(ServerOpListEntry infos) {
    if (super.add(infos)) {
      if (infos.getUser() != null)
        this.notificationService.playerOped(infos); 
      return true;
    } 
    return false;
  }
  
  public boolean remove(NameAndId user) {
    ServerOpListEntry entry = get(user);
    if (super.remove(user)) {
      if (entry != null)
        this.notificationService.playerDeoped(entry); 
      return true;
    } 
    return false;
  }
  
  public void clear() {
    for (ServerOpListEntry user : getEntries()) {
      if (user.getUser() == null)
        continue; 
      this.notificationService.playerDeoped(user);
    } 
    super.clear();
  }
  
  public boolean canBypassPlayerLimit(NameAndId user) {
    ServerOpListEntry entry = get(user);
    if (entry != null)
      return entry.getBypassesPlayerLimit(); 
    return false;
  }
  
  protected String getKeyForUser(NameAndId user) {
    return user.id().toString();
  }
}
