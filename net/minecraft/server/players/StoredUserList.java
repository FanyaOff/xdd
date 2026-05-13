package net.minecraft.server.players;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.io.Files;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.server.notifications.NotificationService;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Util;
import org.slf4j.Logger;

public abstract class StoredUserList<K, V extends StoredUserEntry<K>> {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
  
  private final File file;
  
  private final Map<String, V> map = Maps.newHashMap();
  
  protected final NotificationService notificationService;
  
  public StoredUserList(File file, NotificationService notificationService) {
    this.file = file;
    this.notificationService = notificationService;
  }
  
  public File getFile() {
    return this.file;
  }
  
  public boolean add(V infos) {
    String keyForUser = getKeyForUser(infos.getUser());
    V previous = this.map.get(keyForUser);
    if (infos.equals(previous))
      return false; 
    this.map.put(keyForUser, infos);
    try {
      save();
    } catch (IOException e) {
      LOGGER.warn("Could not save the list after adding a user.", (Throwable)e);
    } 
    return true;
  }
  
  public V get(K user) {
    removeExpired();
    return this.map.get(getKeyForUser(user));
  }
  
  public boolean remove(K user) {
    V removed = this.map.remove(getKeyForUser(user));
    if (removed == null)
      return false; 
    try {
      save();
    } catch (IOException e) {
      LOGGER.warn("Could not save the list after removing a user.", (Throwable)e);
    } 
    return true;
  }
  
  public boolean remove(StoredUserEntry<K> infos) {
    return remove(Objects.requireNonNull(infos.getUser()));
  }
  
  public void clear() {
    this.map.clear();
    try {
      save();
    } catch (IOException e) {
      LOGGER.warn("Could not save the list after removing a user.", (Throwable)e);
    } 
  }
  
  public String[] getUserList() {
    return (String[])this.map.keySet().toArray(new String[0]);
  }
  
  public boolean isEmpty() {
    return this.map.isEmpty();
  }
  
  protected String getKeyForUser(K user) {
    return user.toString();
  }
  
  protected boolean contains(K user) {
    return this.map.containsKey(getKeyForUser(user));
  }
  
  private void removeExpired() {
    List<K> toRemove = Lists.newArrayList();
    for (V entry : (Iterable<V>)this.map.values()) {
      if (entry.hasExpired())
        toRemove.add(entry.getUser()); 
    } 
    for (K user : (Iterable<K>)toRemove)
      this.map.remove(getKeyForUser(user)); 
  }
  
  public Collection<V> getEntries() {
    return this.map.values();
  }
  
  public void save() throws IOException {
    JsonArray result = new JsonArray();
    Objects.requireNonNull(result);
    this.map.values().stream().map(entry -> {
          Objects.requireNonNull(entry);
          return Util.<JsonObject>make(new JsonObject(), entry::serialize);
        }).forEach(result::add);
    try (BufferedWriter writer = Files.newWriter(this.file, StandardCharsets.UTF_8)) {
      GSON.toJson((JsonElement)result, GSON.newJsonWriter(writer));
    } 
  }
  
  public void load() throws IOException {
    if (!this.file.exists())
      return; 
    try (BufferedReader reader = Files.newReader(this.file, StandardCharsets.UTF_8)) {
      this.map.clear();
      JsonArray contents = (JsonArray)GSON.fromJson(reader, JsonArray.class);
      if (contents == null)
        return; 
      for (JsonElement element : (Iterable<JsonElement>)contents) {
        JsonObject object = GsonHelper.convertToJsonObject(element, "entry");
        StoredUserEntry<K> entry = createEntry(object);
        if (entry.getUser() != null)
          this.map.put(getKeyForUser(entry.getUser()), (V)entry); 
      } 
    } 
  }
  
  protected abstract StoredUserEntry<K> createEntry(JsonObject paramJsonObject);
}
