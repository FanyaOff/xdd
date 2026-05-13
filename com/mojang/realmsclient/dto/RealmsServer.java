package com.mojang.realmsclient.dto;

import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import com.mojang.logging.LogUtils;
import com.mojang.util.UUIDTypeAdapter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.slf4j.Logger;

public class RealmsServer extends ValueObject implements ReflectionBasedSerialization {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int NO_VALUE = -1;
  
  public static final Component WORLD_CLOSED_COMPONENT = Component.translatable("mco.play.button.realm.closed");
  
  @SerializedName("id")
  public long id = -1L;
  
  @SerializedName("remoteSubscriptionId")
  public String remoteSubscriptionId;
  
  @SerializedName("name")
  public String name;
  
  @SerializedName("motd")
  public String motd = "";
  
  @SerializedName("state")
  public State state = State.CLOSED;
  
  @SerializedName("owner")
  public String owner;
  
  @SerializedName("ownerUUID")
  @JsonAdapter(UUIDTypeAdapter.class)
  public UUID ownerUUID = Util.NIL_UUID;
  
  @SerializedName("players")
  public List<PlayerInfo> players = Lists.newArrayList();
  
  @SerializedName("slots")
  private List<RealmsSlot> slotList = createEmptySlots();
  
  @Exclude
  public Map<Integer, RealmsSlot> slots = new HashMap<>();
  
  @SerializedName("expired")
  public boolean expired;
  
  @SerializedName("expiredTrial")
  public boolean expiredTrial = false;
  
  @SerializedName("daysLeft")
  public int daysLeft;
  
  @SerializedName("worldType")
  public WorldType worldType = WorldType.NORMAL;
  
  @SerializedName("isHardcore")
  public boolean isHardcore = false;
  
  @SerializedName("gameMode")
  public int gameMode = -1;
  
  @SerializedName("activeSlot")
  public int activeSlot = -1;
  
  @SerializedName("minigameName")
  public String minigameName;
  
  @SerializedName("minigameId")
  public int minigameId = -1;
  
  @SerializedName("minigameImage")
  public String minigameImage;
  
  @SerializedName("parentWorldId")
  public long parentRealmId = -1L;
  
  @SerializedName("parentWorldName")
  public String parentWorldName;
  
  @SerializedName("activeVersion")
  public String activeVersion = "";
  
  @SerializedName("compatibility")
  public Compatibility compatibility = Compatibility.UNVERIFIABLE;
  
  @SerializedName("regionSelectionPreference")
  public RegionSelectionPreferenceDto regionSelectionPreference;
  
  public String getDescription() {
    return this.motd;
  }
  
  public String getName() {
    return this.name;
  }
  
  public String getMinigameName() {
    return this.minigameName;
  }
  
  public void setName(String name) {
    this.name = name;
  }
  
  public void setDescription(String motd) {
    this.motd = motd;
  }
  
  public static RealmsServer parse(GuardedSerializer gson, String json) {
    try {
      RealmsServer server = gson.<RealmsServer>fromJson(json, RealmsServer.class);
      if (server == null) {
        LOGGER.error("Could not parse McoServer: {}", json);
        return new RealmsServer();
      } 
      finalize(server);
      return server;
    } catch (Exception e) {
      LOGGER.error("Could not parse McoServer", (Throwable)e);
      return new RealmsServer();
    } 
  }
  
  public static void finalize(RealmsServer server) {
    if (server.players == null)
      server.players = Lists.newArrayList(); 
    if (server.slotList == null)
      server.slotList = createEmptySlots(); 
    if (server.slots == null)
      server.slots = new HashMap<>(); 
    if (server.worldType == null)
      server.worldType = WorldType.NORMAL; 
    if (server.activeVersion == null)
      server.activeVersion = ""; 
    if (server.compatibility == null)
      server.compatibility = Compatibility.UNVERIFIABLE; 
    if (server.regionSelectionPreference == null)
      server.regionSelectionPreference = RegionSelectionPreferenceDto.DEFAULT; 
    sortInvited(server);
    finalizeSlots(server);
  }
  
  private static void sortInvited(RealmsServer server) {
    server.players.sort((o1, o2) -> ComparisonChain.start().compareFalseFirst(o2.accepted, o1.accepted).compare(o1.name.toLowerCase(Locale.ROOT), o2.name.toLowerCase(Locale.ROOT)).result());
  }
  
  private static void finalizeSlots(RealmsServer server) {
    server.slotList.forEach(s -> server.slots.put(Integer.valueOf(s.slotId), s));
    for (int i = 1; i <= 3; i++) {
      if (!server.slots.containsKey(Integer.valueOf(i)))
        server.slots.put(Integer.valueOf(i), RealmsSlot.defaults(i)); 
    } 
  }
  
  private static List<RealmsSlot> createEmptySlots() {
    List<RealmsSlot> slots = new ArrayList<>();
    slots.add(RealmsSlot.defaults(1));
    slots.add(RealmsSlot.defaults(2));
    slots.add(RealmsSlot.defaults(3));
    return slots;
  }
  
  public boolean isCompatible() {
    return this.compatibility.isCompatible();
  }
  
  public boolean needsUpgrade() {
    return this.compatibility.needsUpgrade();
  }
  
  public boolean needsDowngrade() {
    return this.compatibility.needsDowngrade();
  }
  
  public boolean shouldPlayButtonBeActive() {
    boolean active = (!this.expired && this.state == State.OPEN);
    return (active && (isCompatible() || needsUpgrade() || isSelfOwnedServer()));
  }
  
  private boolean isSelfOwnedServer() {
    return Minecraft.getInstance().isLocalPlayer(this.ownerUUID);
  }
  
  public int hashCode() {
    return Objects.hash(this.id, this.name, this.motd, this.state, this.owner, this.expired);
  }
  
  public boolean equals(Object obj) {
    if (obj == null)
      return false; 
    if (obj == this)
      return true; 
    if (obj.getClass() != getClass())
      return false; 
    RealmsServer rhs = (RealmsServer)obj;
    return new EqualsBuilder()
      .append(this.id, rhs.id)
      .append(this.name, rhs.name)
      .append(this.motd, rhs.motd)
      .append(this.state, rhs.state)
      .append(this.owner, rhs.owner)
      .append(this.expired, rhs.expired)
      .append(this.worldType, this.worldType).isEquals();
  }
  
  public RealmsServer copy() {
    RealmsServer server = new RealmsServer();
    server.id = this.id;
    server.remoteSubscriptionId = this.remoteSubscriptionId;
    server.name = this.name;
    server.motd = this.motd;
    server.state = this.state;
    server.owner = this.owner;
    server.players = this.players;
    server.slotList = this.slotList.stream().map(RealmsSlot::copy).toList();
    server.slots = cloneSlots(this.slots);
    server.expired = this.expired;
    server.expiredTrial = this.expiredTrial;
    server.daysLeft = this.daysLeft;
    server.worldType = this.worldType;
    server.isHardcore = this.isHardcore;
    server.gameMode = this.gameMode;
    server.ownerUUID = this.ownerUUID;
    server.minigameName = this.minigameName;
    server.activeSlot = this.activeSlot;
    server.minigameId = this.minigameId;
    server.minigameImage = this.minigameImage;
    server.parentWorldName = this.parentWorldName;
    server.parentRealmId = this.parentRealmId;
    server.activeVersion = this.activeVersion;
    server.compatibility = this.compatibility;
    server.regionSelectionPreference = (this.regionSelectionPreference != null) ? this.regionSelectionPreference.copy() : null;
    return server;
  }
  
  public Map<Integer, RealmsSlot> cloneSlots(Map<Integer, RealmsSlot> slots) {
    Map<Integer, RealmsSlot> newSlots = Maps.newHashMap();
    for (Map.Entry<Integer, RealmsSlot> entry : slots.entrySet())
      newSlots.put(entry.getKey(), new RealmsSlot(entry.getKey(), ((RealmsSlot)entry.getValue()).options.copy(), ((RealmsSlot)entry.getValue()).settings)); 
    return newSlots;
  }
  
  public boolean isSnapshotRealm() {
    return (this.parentRealmId != -1L);
  }
  
  public boolean isMinigameActive() {
    return (this.worldType == WorldType.MINIGAME);
  }
  
  public String getWorldName(int slotId) {
    if (this.name == null)
      return ((RealmsSlot)this.slots.get(Integer.valueOf(slotId))).options.getSlotName(slotId); 
    return this.name + " (" + this.name + ")";
  }
  
  public ServerData toServerData(String ip) {
    return new ServerData(Objects.<String>requireNonNullElse(this.name, "unknown server"), ip, ServerData.Type.REALM);
  }
  
  public static class McoServerComparator implements Comparator<RealmsServer> {
    private final String refOwner;
    
    public McoServerComparator(String owner) {
      this.refOwner = owner;
    }
    
    public int compare(RealmsServer server1, RealmsServer server2) {
      return ComparisonChain.start()
        .compareTrueFirst(server1.isSnapshotRealm(), server2.isSnapshotRealm())
        .compareTrueFirst((server1.state == RealmsServer.State.UNINITIALIZED), (server2.state == RealmsServer.State.UNINITIALIZED))
        .compareTrueFirst(server1.expiredTrial, server2.expiredTrial)
        .compareTrueFirst(Objects.equals(server1.owner, this.refOwner), Objects.equals(server2.owner, this.refOwner))
        .compareFalseFirst(server1.expired, server2.expired)
        .compareTrueFirst((server1.state == RealmsServer.State.OPEN), (server2.state == RealmsServer.State.OPEN))
        .compare(server1.id, server2.id).result();
    }
  }
  
  public enum State {
    CLOSED, OPEN, UNINITIALIZED;
  }
  
  public enum WorldType {
    NORMAL("normal"),
    MINIGAME("minigame"),
    ADVENTUREMAP("adventureMap"),
    EXPERIENCE("experience"),
    INSPIRATION("inspiration"),
    UNKNOWN("unknown");
    
    private static final String TRANSLATION_PREFIX = "mco.backup.entry.worldType.";
    
    private final Component displayName;
    
    WorldType(String translationKey) {
      this.displayName = Component.translatable("mco.backup.entry.worldType." + translationKey);
    }
    
    public Component getDisplayName() {
      return this.displayName;
    }
  }
  
  public enum Compatibility {
    UNVERIFIABLE, INCOMPATIBLE, RELEASE_TYPE_INCOMPATIBLE, NEEDS_DOWNGRADE, NEEDS_UPGRADE, COMPATIBLE;
    
    public boolean isCompatible() {
      return (this == COMPATIBLE);
    }
    
    public boolean needsUpgrade() {
      return (this == NEEDS_UPGRADE);
    }
    
    public boolean needsDowngrade() {
      return (this == NEEDS_DOWNGRADE);
    }
  }
}
