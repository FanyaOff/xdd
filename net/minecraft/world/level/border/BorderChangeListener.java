package net.minecraft.world.level.border;

public interface BorderChangeListener {
  void onSetSize(WorldBorder paramWorldBorder, double paramDouble);
  
  void onLerpSize(WorldBorder paramWorldBorder, double paramDouble1, double paramDouble2, long paramLong1, long paramLong2);
  
  void onSetCenter(WorldBorder paramWorldBorder, double paramDouble1, double paramDouble2);
  
  void onSetWarningTime(WorldBorder paramWorldBorder, int paramInt);
  
  void onSetWarningBlocks(WorldBorder paramWorldBorder, int paramInt);
  
  void onSetDamagePerBlock(WorldBorder paramWorldBorder, double paramDouble);
  
  void onSetSafeZone(WorldBorder paramWorldBorder, double paramDouble);
}
