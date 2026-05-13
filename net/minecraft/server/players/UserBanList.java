package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.io.File;
import java.util.Objects;
import net.minecraft.server.notifications.NotificationService;

public class UserBanList extends StoredUserList<NameAndId, UserBanListEntry> {
  public UserBanList(File file, NotificationService notificationService) {
    super(file, notificationService);
  }
  
  protected StoredUserEntry<NameAndId> createEntry(JsonObject object) {
    return new UserBanListEntry(object);
  }
  
  public boolean isBanned(NameAndId user) {
    return contains(user);
  }
  
  public String[] getUserList() {
    return (String[])getEntries().stream().map(StoredUserEntry::getUser).filter(Objects::nonNull).map(NameAndId::name).toArray(x$0 -> new String[x$0]);
  }
  
  protected String getKeyForUser(NameAndId user) {
    return user.id().toString();
  }
  
  public boolean add(UserBanListEntry infos) {
    if (super.add(infos)) {
      if (infos.getUser() != null)
        this.notificationService.playerBanned(infos); 
      return true;
    } 
    return false;
  }
  
  public boolean remove(NameAndId user) {
    if (super.remove(user)) {
      this.notificationService.playerUnbanned(user);
      return true;
    } 
    return false;
  }
  
  public void clear() {
    for (UserBanListEntry user : getEntries()) {
      if (user.getUser() == null)
        continue; 
      this.notificationService.playerUnbanned(user.getUser());
    } 
    super.clear();
  }
}
