package net.minecraft.server.players;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.common.io.Files;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfileRepository;
import com.mojang.logging.LogUtils;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.util.StringUtil;
import org.slf4j.Logger;

public class CachedUserNameToIdResolver implements UserNameToIdResolver {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int GAMEPROFILES_MRU_LIMIT = 1000;
  
  private static final int GAMEPROFILES_EXPIRATION_MONTHS = 1;
  
  private boolean resolveOfflineUsers = true;
  
  private final Map<String, GameProfileInfo> profilesByName = new ConcurrentHashMap<>();
  
  private final Map<UUID, GameProfileInfo> profilesByUUID = new ConcurrentHashMap<>();
  
  private final GameProfileRepository profileRepository;
  
  private final Gson gson = new GsonBuilder().create();
  
  private final File file;
  
  private final AtomicLong operationCount = new AtomicLong();
  
  public CachedUserNameToIdResolver(GameProfileRepository profileRepository, File file) {
    this.profileRepository = profileRepository;
    this.file = file;
    Lists.reverse(load()).forEach(this::safeAdd);
  }
  
  private void safeAdd(GameProfileInfo profileInfo) {
    NameAndId nameAndId = profileInfo.nameAndId();
    profileInfo.setLastAccess(getNextOperation());
    this.profilesByName.put(nameAndId.name().toLowerCase(Locale.ROOT), profileInfo);
    this.profilesByUUID.put(nameAndId.id(), profileInfo);
  }
  
  private Optional<NameAndId> lookupGameProfile(GameProfileRepository profileRepository, String name) {
    if (!StringUtil.isValidPlayerName(name))
      return createUnknownProfile(name); 
    Optional<NameAndId> profile = profileRepository.findProfileByName(name).map(NameAndId::new);
    if (profile.isEmpty())
      return createUnknownProfile(name); 
    return profile;
  }
  
  private Optional<NameAndId> createUnknownProfile(String name) {
    if (this.resolveOfflineUsers)
      return Optional.of(NameAndId.createOffline(name)); 
    return Optional.empty();
  }
  
  public void resolveOfflineUsers(boolean value) {
    this.resolveOfflineUsers = value;
  }
  
  public void add(NameAndId nameAndId) {
    addInternal(nameAndId);
  }
  
  private GameProfileInfo addInternal(NameAndId profile) {
    Calendar c = Calendar.getInstance(TimeZone.getDefault(), Locale.ROOT);
    c.setTime(new Date());
    c.add(2, 1);
    Date expirationDate = c.getTime();
    GameProfileInfo profileInfo = new GameProfileInfo(profile, expirationDate);
    safeAdd(profileInfo);
    save();
    return profileInfo;
  }
  
  private long getNextOperation() {
    return this.operationCount.incrementAndGet();
  }
  
  public Optional<NameAndId> get(String name) {
    Optional<NameAndId> result;
    String userName = name.toLowerCase(Locale.ROOT);
    GameProfileInfo profileInfo = this.profilesByName.get(userName);
    boolean needsSave = false;
    if (profileInfo != null && new Date().getTime() >= profileInfo.expirationDate.getTime()) {
      this.profilesByUUID.remove(profileInfo.nameAndId().id());
      this.profilesByName.remove(profileInfo.nameAndId().name().toLowerCase(Locale.ROOT));
      needsSave = true;
      profileInfo = null;
    } 
    if (profileInfo != null) {
      profileInfo.setLastAccess(getNextOperation());
      result = Optional.of(profileInfo.nameAndId());
    } else {
      Optional<NameAndId> profile = lookupGameProfile(this.profileRepository, userName);
      if (profile.isPresent()) {
        result = Optional.of(addInternal(profile.get()).nameAndId());
        needsSave = false;
      } else {
        result = Optional.empty();
      } 
    } 
    if (needsSave)
      save(); 
    return result;
  }
  
  public Optional<NameAndId> get(UUID id) {
    GameProfileInfo profileInfo = this.profilesByUUID.get(id);
    if (profileInfo == null)
      return Optional.empty(); 
    profileInfo.setLastAccess(getNextOperation());
    return Optional.of(profileInfo.nameAndId());
  }
  
  private static DateFormat createDateFormat() {
    return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT);
  }
  
  private List<GameProfileInfo> load() {
    List<GameProfileInfo> result = Lists.newArrayList();
    try (Reader reader = Files.newReader(this.file, StandardCharsets.UTF_8)) {
      JsonArray entryList = (JsonArray)this.gson.fromJson(reader, JsonArray.class);
      if (entryList == null)
        return result; 
      DateFormat dateFormat = createDateFormat();
      entryList.forEach(element -> {
            Objects.requireNonNull(result);
            readGameProfile(element, dateFormat).ifPresent(result::add);
          });
    } catch (FileNotFoundException e) {
    
    } catch (IOException|com.google.gson.JsonParseException e) {
      LOGGER.warn("Failed to load profile cache {}", this.file, e);
    } 
    return result;
  }
  
  public void save() {
    JsonArray entryList = new JsonArray();
    DateFormat dateFormat = createDateFormat();
    getTopMRUProfiles(1000).forEach(entry -> entryList.add(writeGameProfile(entry, dateFormat)));
    String toSave = this.gson.toJson((JsonElement)entryList);
    try (Writer writer = Files.newWriter(this.file, StandardCharsets.UTF_8)) {
      writer.write(toSave);
    } catch (IOException e) {}
  }
  
  private Stream<GameProfileInfo> getTopMRUProfiles(int limit) {
    return ImmutableList.copyOf(this.profilesByUUID.values()).stream().sorted(Comparator.comparing(GameProfileInfo::lastAccess).reversed()).limit((long)limit);
  }
  
  private static JsonElement writeGameProfile(GameProfileInfo src, DateFormat dateFormat) {
    JsonObject object = new JsonObject();
    src.nameAndId().appendTo(object);
    object.addProperty("expiresOn", dateFormat.format(src.expirationDate()));
    return (JsonElement)object;
  }
  
  private static Optional<GameProfileInfo> readGameProfile(JsonElement json, DateFormat dateFormat) {
    if (json.isJsonObject()) {
      JsonObject object = json.getAsJsonObject();
      NameAndId nameAndId = NameAndId.fromJson(object);
      if (nameAndId != null) {
        JsonElement expirationElement = object.get("expiresOn");
        if (expirationElement != null) {
          String dateAsString = expirationElement.getAsString();
          try {
            Date expirationDate = dateFormat.parse(dateAsString);
            return Optional.of(new GameProfileInfo(nameAndId, expirationDate));
          } catch (ParseException e) {
            LOGGER.warn("Failed to parse date {}", dateAsString, e);
          } 
        } 
      } 
    } 
    return Optional.empty();
  }
  
  private static class GameProfileInfo {
    private final NameAndId nameAndId;
    
    private final Date expirationDate;
    
    private volatile long lastAccess;
    
    private GameProfileInfo(NameAndId nameAndId, Date expirationDate) {
      this.nameAndId = nameAndId;
      this.expirationDate = expirationDate;
    }
    
    public NameAndId nameAndId() {
      return this.nameAndId;
    }
    
    public Date expirationDate() {
      return this.expirationDate;
    }
    
    public void setLastAccess(long currentOperation) {
      this.lastAccess = currentOperation;
    }
    
    public long lastAccess() {
      return this.lastAccess;
    }
  }
}
