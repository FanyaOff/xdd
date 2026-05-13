package net.minecraft.world.level.redstone;

import net.minecraft.core.Direction;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.Level;

public class ExperimentalRedstoneUtils {
  public static Orientation initialOrientation(Level level, Direction front, Direction up) {
    if (level.enabledFeatures().contains(FeatureFlags.REDSTONE_EXPERIMENTS)) {
      Orientation orientation = Orientation.random(level.getRandom()).withSideBias(Orientation.SideBias.LEFT);
      if (up != null)
        orientation = orientation.withUp(up); 
      if (front != null)
        orientation = orientation.withFront(front); 
      return orientation;
    } 
    return null;
  }
  
  public static Orientation withFront(Orientation orientation, Direction front) {
    return (orientation == null) ? null : orientation.withFront(front);
  }
}
