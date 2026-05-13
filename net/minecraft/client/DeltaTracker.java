package net.minecraft.client;

import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;

public interface DeltaTracker {
  public static final DeltaTracker ZERO = new DefaultValue(0.0F);
  
  public static final DeltaTracker ONE = new DefaultValue(1.0F);
  
  float getGameTimeDeltaTicks();
  
  float getGameTimeDeltaPartialTick(boolean paramBoolean);
  
  float getRealtimeDeltaTicks();
  
  public static class Timer implements DeltaTracker {
    private float deltaTicks;
    
    private float deltaTickResidual;
    
    private float realtimeDeltaTicks;
    
    private float pausedDeltaTickResidual;
    
    private long lastMs;
    
    private long lastUiMs;
    
    private final float msPerTick;
    
    private final FloatUnaryOperator targetMsptProvider;
    
    private boolean paused;
    
    private boolean frozen;
    
    public Timer(float ticksPerSecond, long currentMs, FloatUnaryOperator targetMsptProvider) {
      this.msPerTick = 1000.0F / ticksPerSecond;
      this.lastUiMs = this.lastMs = currentMs;
      this.targetMsptProvider = targetMsptProvider;
    }
    
    public int advanceGameTime(long currentMs) {
      this.deltaTicks = (float)(currentMs - this.lastMs) / this.targetMsptProvider.apply(this.msPerTick);
      this.lastMs = currentMs;
      this.deltaTickResidual += this.deltaTicks;
      int ticks = (int)this.deltaTickResidual;
      this.deltaTickResidual -= (float)ticks;
      return ticks;
    }
    
    public void advanceRealTime(long currentMs) {
      this.realtimeDeltaTicks = (float)(currentMs - this.lastUiMs) / this.msPerTick;
      this.lastUiMs = currentMs;
    }
    
    public void updatePauseState(boolean pauseState) {
      if (pauseState) {
        pause();
      } else {
        unPause();
      } 
    }
    
    private void pause() {
      if (!this.paused)
        this.pausedDeltaTickResidual = this.deltaTickResidual; 
      this.paused = true;
    }
    
    private void unPause() {
      if (this.paused)
        this.deltaTickResidual = this.pausedDeltaTickResidual; 
      this.paused = false;
    }
    
    public void updateFrozenState(boolean frozen) {
      this.frozen = frozen;
    }
    
    public float getGameTimeDeltaTicks() {
      return this.deltaTicks;
    }
    
    public float getGameTimeDeltaPartialTick(boolean ignoreFrozenGame) {
      if (!ignoreFrozenGame && this.frozen)
        return 1.0F; 
      return this.paused ? this.pausedDeltaTickResidual : this.deltaTickResidual;
    }
    
    public float getRealtimeDeltaTicks() {
      if (this.realtimeDeltaTicks > 7.0F)
        return 0.5F; 
      return this.realtimeDeltaTicks;
    }
  }
  
  public static class DefaultValue implements DeltaTracker {
    private final float value;
    
    private DefaultValue(float value) {
      this.value = value;
    }
    
    public float getGameTimeDeltaTicks() {
      return this.value;
    }
    
    public float getGameTimeDeltaPartialTick(boolean ignored) {
      return this.value;
    }
    
    public float getRealtimeDeltaTicks() {
      return this.value;
    }
  }
}
