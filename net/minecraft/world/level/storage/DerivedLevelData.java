package net.minecraft.world.level.storage;

import net.minecraft.CrashReportCategory;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelHeightAccessor;

public class DerivedLevelData implements ServerLevelData {
  private final WorldData worldData;
  
  private final ServerLevelData wrapped;
  
  public DerivedLevelData(WorldData worldData, ServerLevelData wrapped) {
    this.worldData = worldData;
    this.wrapped = wrapped;
  }
  
  public LevelData.RespawnData getRespawnData() {
    return this.wrapped.getRespawnData();
  }
  
  public long getGameTime() {
    return this.wrapped.getGameTime();
  }
  
  public String getLevelName() {
    return this.worldData.getLevelName();
  }
  
  public GameType getGameType() {
    return this.worldData.getGameType();
  }
  
  public void setGameTime(long time) {}
  
  public void setSpawn(LevelData.RespawnData respawnData) {
    this.wrapped.setSpawn(respawnData);
  }
  
  public void setGameType(GameType gameType) {}
  
  public boolean isHardcore() {
    return this.worldData.isHardcore();
  }
  
  public boolean isAllowCommands() {
    return this.worldData.isAllowCommands();
  }
  
  public boolean isInitialized() {
    return this.wrapped.isInitialized();
  }
  
  public void setInitialized(boolean initialized) {}
  
  public Difficulty getDifficulty() {
    return this.worldData.getDifficulty();
  }
  
  public boolean isDifficultyLocked() {
    return this.worldData.isDifficultyLocked();
  }
  
  public void fillCrashReportCategory(CrashReportCategory category, LevelHeightAccessor levelHeightAccessor) {
    category.setDetail("Derived", Boolean.valueOf(true));
    this.wrapped.fillCrashReportCategory(category, levelHeightAccessor);
  }
}
