package net.minecraft.server.players;

import com.google.gson.JsonObject;
import java.io.File;
import java.net.SocketAddress;
import net.minecraft.server.notifications.NotificationService;

public class IpBanList extends StoredUserList<String, IpBanListEntry> {
  public IpBanList(File file, NotificationService notificationService) {
    super(file, notificationService);
  }
  
  protected StoredUserEntry<String> createEntry(JsonObject object) {
    return new IpBanListEntry(object);
  }
  
  public boolean isBanned(SocketAddress address) {
    String ip = getIpFromAddress(address);
    return contains(ip);
  }
  
  public boolean isBanned(String ip) {
    return contains(ip);
  }
  
  public IpBanListEntry get(SocketAddress address) {
    String ip = getIpFromAddress(address);
    return get(ip);
  }
  
  private String getIpFromAddress(SocketAddress address) {
    String ip = address.toString();
    if (ip.contains("/"))
      ip = ip.substring(ip.indexOf('/') + 1); 
    if (ip.contains(":"))
      ip = ip.substring(0, ip.indexOf(':')); 
    return ip;
  }
  
  public boolean add(IpBanListEntry infos) {
    if (super.add(infos)) {
      if (infos.getUser() != null)
        this.notificationService.ipBanned(infos); 
      return true;
    } 
    return false;
  }
  
  public boolean remove(String ip) {
    if (super.remove(ip)) {
      this.notificationService.ipUnbanned(ip);
      return true;
    } 
    return false;
  }
  
  public void clear() {
    for (IpBanListEntry user : getEntries()) {
      if (user.getUser() == null)
        continue; 
      this.notificationService.ipUnbanned(user.getUser());
    } 
    super.clear();
  }
}
