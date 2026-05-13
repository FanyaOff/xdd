package net.minecraft.world.level.storage;

import com.mojang.serialization.Lifecycle;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;

public interface WorldData {
  public static final int ANVIL_VERSION_ID = 19133;
  
  public static final int MCREGION_VERSION_ID = 19132;
  
  default void fillCrashReportCategory(CrashReportCategory category) {
    category.setDetail("Known server brands", (CrashReportDetail<String>)(() -> String.join(", ", getKnownServerBrands())));
    category.setDetail("Removed feature flags", (CrashReportDetail<String>)(() -> String.join(", ", getRemovedFeatureFlags())));
    category.setDetail("Level was modded", (CrashReportDetail<String>)(() -> Boolean.toString(wasModded())));
    category.setDetail("Level storage version", (CrashReportDetail<String>)(() -> {
          int version = getVersion();
          return String.format(Locale.ROOT, "0x%05X - %s", version, getStorageVersionName(version));
        }));
  }
  
  default String getStorageVersionName(int version) {
    switch (version) {
      case 19133:
      
      case 19132:
      
      default:
        break;
    } 
    return 

      
      "Unknown?";
  }
  
  default FeatureFlagSet enabledFeatures() {
    return getDataConfiguration().enabledFeatures();
  }
  
  WorldDataConfiguration getDataConfiguration();
  
  void setDataConfiguration(WorldDataConfiguration paramWorldDataConfiguration);
  
  boolean wasModded();
  
  Set<String> getKnownServerBrands();
  
  Set<String> getRemovedFeatureFlags();
  
  void setModdedInfo(String paramString, boolean paramBoolean);
  
  ServerLevelData overworldData();
  
  LevelSettings getLevelSettings();
  
  CompoundTag createTag(UUID paramUUID);
  
  boolean isHardcore();
  
  int getVersion();
  
  String getLevelName();
  
  GameType getGameType();
  
  void setGameType(GameType paramGameType);
  
  boolean isAllowCommands();
  
  Difficulty getDifficulty();
  
  void setDifficulty(Difficulty paramDifficulty);
  
  boolean isDifficultyLocked();
  
  void setDifficultyLocked(boolean paramBoolean);
  
  UUID getSinglePlayerUUID();
  
  boolean isFlatWorld();
  
  boolean isDebugWorld();
  
  Lifecycle worldGenSettingsLifecycle();
}
