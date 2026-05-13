package net.minecraft.world.level.storage;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.CrashReportCategory;
import net.minecraft.SharedConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import org.slf4j.Logger;

public class PrimaryLevelData implements ServerLevelData, WorldData {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final String LEVEL_NAME = "LevelName";
  
  protected static final String OLD_PLAYER = "Player";
  
  protected static final String SINGLEPLAYER_UUID = "singleplayer_uuid";
  
  protected static final String OLD_WORLD_GEN_SETTINGS = "WorldGenSettings";
  
  private LevelSettings settings;
  
  private final SpecialWorldProperty specialWorldProperty;
  
  private final Lifecycle worldGenSettingsLifecycle;
  
  private LevelData.RespawnData respawnData;
  
  private long gameTime;
  
  private final UUID singlePlayerUUID;
  
  private final int version;
  
  private boolean initialized;
  
  private final Set<String> knownServerBrands;
  
  private boolean wasModded;
  
  private final Set<String> removedFeatureFlags;
  
  @Deprecated
  public enum SpecialWorldProperty {
    NONE, FLAT, DEBUG;
  }
  
  private PrimaryLevelData(UUID singlePlayerUUID, boolean wasModded, LevelData.RespawnData respawnData, long gameTime, int version, boolean initialized, Set<String> knownServerBrands, Set<String> removedFeatureFlags, LevelSettings settings, SpecialWorldProperty specialWorldProperty, Lifecycle worldGenSettingsLifecycle) {
    this.wasModded = wasModded;
    this.respawnData = respawnData;
    this.gameTime = gameTime;
    this.version = version;
    this.initialized = initialized;
    this.knownServerBrands = knownServerBrands;
    this.removedFeatureFlags = removedFeatureFlags;
    this.singlePlayerUUID = singlePlayerUUID;
    this.settings = settings;
    this.specialWorldProperty = specialWorldProperty;
    this.worldGenSettingsLifecycle = worldGenSettingsLifecycle;
  }
  
  public PrimaryLevelData(LevelSettings levelSettings, SpecialWorldProperty specialWorldProperty, Lifecycle lifecycle) {
    this(null, false, LevelData.RespawnData.DEFAULT, 0L, 19133, false, 





        
        Sets.newLinkedHashSet(), new HashSet<>(), 
        
        levelSettings.copy(), specialWorldProperty, lifecycle);
  }
  
  public static <T> PrimaryLevelData parse(Dynamic<T> input, LevelSettings settings, SpecialWorldProperty specialWorldProperty, Lifecycle worldGenSettingsLifecycle) {
    long gameTime = input.get("Time").asLong(0L);
    LevelVersion levelVersion = LevelVersion.parse(input);
    Objects.requireNonNull(UUIDUtil.CODEC);
    return new PrimaryLevelData(input.get("singleplayer_uuid").flatMap(UUIDUtil.CODEC::parse).result().orElse(null), 
        input.get("WasModded").asBoolean(false), 
        input.get("spawn").read((Decoder)LevelData.RespawnData.CODEC).result().orElse(LevelData.RespawnData.DEFAULT), gameTime, 
        
        levelVersion.levelDataVersion(), 
        input.get("initialized").asBoolean(true), (Set<String>)
        input.get("ServerBrands").asStream().flatMap(b -> b.asString().result().stream()).collect(Collectors.toCollection(Sets::newLinkedHashSet)), (Set<String>)
        input.get("removed_features").asStream().flatMap(b -> b.asString().result().stream()).collect(Collectors.toSet()), settings, specialWorldProperty, worldGenSettingsLifecycle);
  }
  
  public CompoundTag createTag(UUID singlePlayerUUID) {
    if (singlePlayerUUID == null)
      singlePlayerUUID = this.singlePlayerUUID; 
    CompoundTag tag = new CompoundTag();
    setTagData(tag, singlePlayerUUID);
    return tag;
  }
  
  private void setTagData(CompoundTag tag, UUID singlePlayerUUID) {
    tag.put("ServerBrands", stringCollectionToTag(this.knownServerBrands));
    tag.putBoolean("WasModded", this.wasModded);
    if (!this.removedFeatureFlags.isEmpty())
      tag.put("removed_features", stringCollectionToTag(this.removedFeatureFlags)); 
    writeVersionTag(tag);
    NbtUtils.addCurrentDataVersion(tag);
    tag.putInt("GameType", this.settings.gameType().getId());
    tag.store("spawn", LevelData.RespawnData.CODEC, this.respawnData);
    tag.putLong("Time", this.gameTime);
    writeLastPlayed(tag);
    tag.putString("LevelName", this.settings.levelName());
    tag.putInt("version", 19133);
    tag.putBoolean("allowCommands", this.settings.allowCommands());
    tag.putBoolean("initialized", this.initialized);
    tag.store("difficulty_settings", LevelSettings.DifficultySettings.CODEC, this.settings.difficultySettings());
    if (singlePlayerUUID != null)
      tag.storeNullable("singleplayer_uuid", UUIDUtil.CODEC, singlePlayerUUID); 
    tag.store(WorldDataConfiguration.MAP_CODEC, this.settings.dataConfiguration());
  }
  
  public static void writeLastPlayed(CompoundTag tag) {
    tag.putLong("LastPlayed", Util.getEpochMillis());
  }
  
  public static Dynamic<?> writeLastPlayed(Dynamic<?> tag) {
    return tag.set("LastPlayed", tag.createLong(Util.getEpochMillis()));
  }
  
  public static void writeVersionTag(CompoundTag tag) {
    CompoundTag worldVersion = new CompoundTag();
    worldVersion.putString("Name", SharedConstants.getCurrentVersion().name());
    worldVersion.putInt("Id", SharedConstants.getCurrentVersion().dataVersion().version());
    worldVersion.putBoolean("Snapshot", !SharedConstants.getCurrentVersion().stable());
    worldVersion.putString("Series", SharedConstants.getCurrentVersion().dataVersion().series());
    tag.put("Version", worldVersion);
  }
  
  public static Dynamic<?> writeVersionTag(Dynamic<?> tag) {
    Dynamic<?> worldVersion = tag.emptyMap()
      .set("Name", tag.createString(SharedConstants.getCurrentVersion().name()))
      .set("Id", tag.createInt(SharedConstants.getCurrentVersion().dataVersion().version()))
      .set("Snapshot", tag.createBoolean(!SharedConstants.getCurrentVersion().stable()))
      .set("Series", tag.createString(SharedConstants.getCurrentVersion().dataVersion().series()));
    return tag.set("Version", worldVersion);
  }
  
  private static ListTag stringCollectionToTag(Set<String> values) {
    ListTag result = new ListTag();
    Objects.requireNonNull(result);
    values.stream().map(StringTag::valueOf).forEach(result::add);
    return result;
  }
  
  public LevelData.RespawnData getRespawnData() {
    return this.respawnData;
  }
  
  public long getGameTime() {
    return this.gameTime;
  }
  
  public UUID getSinglePlayerUUID() {
    return this.singlePlayerUUID;
  }
  
  public void setGameTime(long time) {
    this.gameTime = time;
  }
  
  public void setSpawn(LevelData.RespawnData respawnData) {
    this.respawnData = respawnData;
  }
  
  public String getLevelName() {
    return this.settings.levelName();
  }
  
  public int getVersion() {
    return this.version;
  }
  
  public GameType getGameType() {
    return this.settings.gameType();
  }
  
  public void setGameType(GameType gameType) {
    this.settings = this.settings.withGameType(gameType);
  }
  
  public boolean isHardcore() {
    return this.settings.difficultySettings().hardcore();
  }
  
  public boolean isAllowCommands() {
    return this.settings.allowCommands();
  }
  
  public boolean isInitialized() {
    return this.initialized;
  }
  
  public void setInitialized(boolean initialized) {
    this.initialized = initialized;
  }
  
  public Difficulty getDifficulty() {
    return this.settings.difficultySettings().difficulty();
  }
  
  public void setDifficulty(Difficulty difficulty) {
    this.settings = this.settings.withDifficulty(difficulty);
  }
  
  public boolean isDifficultyLocked() {
    return this.settings.difficultySettings().locked();
  }
  
  public void setDifficultyLocked(boolean difficultyLocked) {
    this.settings = this.settings.withDifficultyLock(difficultyLocked);
  }
  
  public void fillCrashReportCategory(CrashReportCategory category, LevelHeightAccessor levelHeightAccessor) {
    ServerLevelData.super.fillCrashReportCategory(category, levelHeightAccessor);
    fillCrashReportCategory(category);
  }
  
  public boolean isFlatWorld() {
    return (this.specialWorldProperty == SpecialWorldProperty.FLAT);
  }
  
  public boolean isDebugWorld() {
    return (this.specialWorldProperty == SpecialWorldProperty.DEBUG);
  }
  
  public Lifecycle worldGenSettingsLifecycle() {
    return this.worldGenSettingsLifecycle;
  }
  
  public WorldDataConfiguration getDataConfiguration() {
    return this.settings.dataConfiguration();
  }
  
  public void setDataConfiguration(WorldDataConfiguration dataConfiguration) {
    this.settings = this.settings.withDataConfiguration(dataConfiguration);
  }
  
  public void setModdedInfo(String serverBrand, boolean isModded) {
    this.knownServerBrands.add(serverBrand);
    this.wasModded |= isModded;
  }
  
  public boolean wasModded() {
    return this.wasModded;
  }
  
  public Set<String> getKnownServerBrands() {
    return (Set<String>)ImmutableSet.copyOf(this.knownServerBrands);
  }
  
  public Set<String> getRemovedFeatureFlags() {
    return Set.copyOf(this.removedFeatureFlags);
  }
  
  public ServerLevelData overworldData() {
    return this;
  }
  
  public LevelSettings getLevelSettings() {
    return this.settings.copy();
  }
}
