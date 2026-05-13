package net.minecraft.world.level.storage;

import java.util.Locale;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelHeightAccessor;

public interface ServerLevelData extends WritableLevelData {
  String getLevelName();
  
  default void fillCrashReportCategory(CrashReportCategory category, LevelHeightAccessor levelHeightAccessor) {
    WritableLevelData.super.fillCrashReportCategory(category, levelHeightAccessor);
    category.setDetail("Level name", this::getLevelName);
    category.setDetail("Level game mode", (CrashReportDetail<String>)(() -> String.format(Locale.ROOT, "Game mode: %s (ID %d). Hardcore: %b. Commands: %b", getGameType().getName(), getGameType().getId(), isHardcore(), isAllowCommands())));
  }
  
  GameType getGameType();
  
  boolean isInitialized();
  
  void setInitialized(boolean paramBoolean);
  
  boolean isAllowCommands();
  
  void setGameType(GameType paramGameType);
  
  void setGameTime(long paramLong);
}
