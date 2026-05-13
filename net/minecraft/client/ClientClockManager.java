package net.minecraft.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.WorldClock;

public class ClientClockManager implements ClockManager {
  private final Map<Holder<WorldClock>, ClockInstance> clocks = new HashMap<>();
  
  private long lastTickGameTime;
  
  private ClockInstance getInstance(Holder<WorldClock> definition) {
    return this.clocks.computeIfAbsent(definition, paramHolder -> new ClockInstance());
  }
  
  public void tick(long gameTime) {
    long gameTimeDelta = gameTime - this.lastTickGameTime;
    this.lastTickGameTime = gameTime;
    for (ClockInstance instance : this.clocks.values()) {
      double newPartialTicks = (double)instance.partialTick + (double)gameTimeDelta * (double)instance.rate;
      long fullTicks = (long)Mth.floor(newPartialTicks);
      instance.partialTick = (float)(newPartialTicks - (double)fullTicks);
      instance.totalTicks += fullTicks;
    } 
  }
  
  public void handleUpdates(long gameTime, Map<Holder<WorldClock>, ClockNetworkState> updates) {
    tick(gameTime);
    updates.forEach((definition, state) -> {
          ClockInstance clock = getInstance(definition);
          clock.totalTicks = state.totalTicks();
          clock.partialTick = state.partialTick();
          clock.rate = state.rate();
        });
  }
  
  public long getTotalTicks(Holder<WorldClock> definition) {
    return (getInstance(definition)).totalTicks;
  }
  
  private static class ClockInstance {
    private long totalTicks;
    
    private float partialTick;
    
    private float rate = 1.0F;
  }
}
