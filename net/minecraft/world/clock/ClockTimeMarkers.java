package net.minecraft.world.clock;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public interface ClockTimeMarkers {
  public static final ResourceKey<? extends Registry<ClockTimeMarker>> ROOT_ID = (ResourceKey)ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("clock_time_marker"));
  
  public static final ResourceKey<ClockTimeMarker> DAY = createKey("day");
  
  public static final ResourceKey<ClockTimeMarker> NOON = createKey("noon");
  
  public static final ResourceKey<ClockTimeMarker> NIGHT = createKey("night");
  
  public static final ResourceKey<ClockTimeMarker> MIDNIGHT = createKey("midnight");
  
  public static final ResourceKey<ClockTimeMarker> WAKE_UP_FROM_SLEEP = createKey("wake_up_from_sleep");
  
  public static final ResourceKey<ClockTimeMarker> ROLL_VILLAGE_SIEGE = createKey("roll_village_siege");
  
  static ResourceKey<ClockTimeMarker> createKey(String name) {
    return ResourceKey.create(ROOT_ID, Identifier.withDefaultNamespace(name));
  }
}
