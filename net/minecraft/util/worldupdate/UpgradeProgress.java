package net.minecraft.util.worldupdate;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Reference2FloatMap;
import it.unimi.dsi.fastutil.objects.Reference2FloatMaps;
import it.unimi.dsi.fastutil.objects.Reference2FloatOpenHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

public class UpgradeProgress {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private volatile boolean finished;
  
  private final FileFixStats totalFileFixStats = new FileFixStats();
  
  private final FileFixStats typeFileFixStats = new FileFixStats();
  
  private final FileFixStats runningFileFixerStats = new FileFixStats();
  
  private volatile float totalProgress;
  
  private final AtomicInteger totalChunks = new AtomicInteger();
  
  private final AtomicInteger converted = new AtomicInteger();
  
  private final AtomicInteger skipped = new AtomicInteger();
  
  private final Reference2FloatMap<ResourceKey<Level>> progressMap = Reference2FloatMaps.synchronize(new Reference2FloatOpenHashMap());
  
  private volatile boolean canceled = false;
  
  private volatile DataFixTypes dataFixType;
  
  private volatile Status status = Status.COUNTING;
  
  private volatile Type type;
  
  private final AtomicLong lastLoggedProgressTime = new AtomicLong();
  
  public enum Status {
    COUNTING, FAILED, FINISHED, UPGRADING;
  }
  
  public enum Type implements StringRepresentable {
    FILES("files"),
    LEGACY_STRUCTURES("legacy_structures"),
    REGIONS("regions");
    
    private final String id;
    
    private final Component label;
    
    Type(String id) {
      this.id = id;
      this.label = Component.translatable("upgradeWorld.progress.type." + getSerializedName());
    }
    
    public String getSerializedName() {
      return this.id;
    }
    
    public Component label() {
      return this.label;
    }
  }
  
  public static class FileFixStats {
    private final AtomicInteger finishedOperations = new AtomicInteger();
    
    private final AtomicInteger totalOperations = new AtomicInteger();
    
    public int finishedOperations() {
      return this.finishedOperations.get();
    }
    
    public int totalOperations() {
      return this.totalOperations.get();
    }
    
    public void reset() {
      this.finishedOperations.set(0);
      this.totalOperations.set(0);
    }
    
    public float getProgress() {
      if (totalOperations() == 0)
        return 0.0F; 
      return Mth.clamp((float)finishedOperations() / (float)totalOperations(), 0.0F, 1.0F);
    }
  }
  
  public boolean isFinished() {
    return this.finished;
  }
  
  public void setFinished(boolean finished) {
    this.finished = finished;
  }
  
  public FileFixStats getTotalFileFixStats() {
    return this.totalFileFixStats;
  }
  
  public FileFixStats getTypeFileFixStats() {
    return this.typeFileFixStats;
  }
  
  public FileFixStats getRunningFileFixerStats() {
    return this.runningFileFixerStats;
  }
  
  public void addTotalFileFixOperations(int additionalFileFixOperations) {
    this.totalFileFixStats.totalOperations.addAndGet(additionalFileFixOperations);
    this.typeFileFixStats.totalOperations.addAndGet(additionalFileFixOperations);
  }
  
  public float getTotalProgress() {
    return this.totalProgress;
  }
  
  public void setTotalProgress(float totalProgress) {
    this.totalProgress = totalProgress;
  }
  
  public int getTotalChunks() {
    return this.totalChunks.get();
  }
  
  public void addTotalChunks(int additionalTotalChunks) {
    this.totalChunks.addAndGet(additionalTotalChunks);
  }
  
  public int getConverted() {
    return this.converted.get();
  }
  
  public void setDimensionProgress(ResourceKey<Level> dimensionKey, float currentProgress) {
    this.progressMap.put(dimensionKey, currentProgress);
  }
  
  public float getDimensionProgress(ResourceKey<Level> dimensionKey) {
    return this.progressMap.getFloat(dimensionKey);
  }
  
  public void incrementConverted() {
    this.converted.incrementAndGet();
  }
  
  public int getSkipped() {
    return this.skipped.get();
  }
  
  public void incrementSkipped() {
    this.skipped.incrementAndGet();
  }
  
  public void incrementFinishedOperations() {
    incrementFinishedOperationsBy(1);
  }
  
  public void incrementFinishedOperationsBy(int count) {
    this.totalFileFixStats.finishedOperations.addAndGet(count);
    this.typeFileFixStats.finishedOperations.addAndGet(count);
    logProgress();
  }
  
  public void setCanceled() {
    this.canceled = true;
  }
  
  public boolean isCanceled() {
    return this.canceled;
  }
  
  public Status getStatus() {
    return this.status;
  }
  
  public void setStatus(Status status) {
    this.status = status;
  }
  
  public DataFixTypes getDataFixType() {
    return this.dataFixType;
  }
  
  public void setType(Type type) {
    this.type = type;
    this.typeFileFixStats.reset();
  }
  
  public Type getType() {
    return this.type;
  }
  
  public void setApplicableFixerAmount(int amount) {
    this.runningFileFixerStats.totalOperations.set(amount);
  }
  
  public void incrementRunningFileFixer() {
    this.runningFileFixerStats.finishedOperations.incrementAndGet();
  }
  
  public void reset(DataFixTypes dataFixType) {
    this.totalFileFixStats.reset();
    this.typeFileFixStats.reset();
    this.totalChunks.set(0);
    this.converted.set(0);
    this.skipped.set(0);
    this.dataFixType = dataFixType;
  }
  
  public void logProgress() {
    long now = Util.getMillis();
    if (now >= this.lastLoggedProgressTime.get() + 1000L) {
      float progress = (float)this.totalFileFixStats.finishedOperations() / (float)this.totalFileFixStats.totalOperations();
      this.lastLoggedProgressTime.set(now);
      LOGGER.info("Upgrading progress: {}%", Integer.valueOf((int)(progress * 100.0F)));
    } 
  }
  
  public static class Noop extends UpgradeProgress {
    public void setFinished(boolean finished) {}
    
    public void addTotalFileFixOperations(int additionalFileFixOperations) {}
    
    public void setTotalProgress(float totalProgress) {}
    
    public void addTotalChunks(int additionalTotalChunks) {}
    
    public void setDimensionProgress(ResourceKey<Level> dimensionKey, float currentProgress) {}
    
    public void incrementConverted() {}
    
    public void incrementSkipped() {}
    
    public void incrementFinishedOperations() {}
    
    public void incrementFinishedOperationsBy(int count) {}
    
    public void setCanceled() {}
    
    public void setStatus(UpgradeProgress.Status status) {}
    
    public void setApplicableFixerAmount(int amount) {}
    
    public void incrementRunningFileFixer() {}
    
    public void reset(DataFixTypes dataFixType) {}
  }
}
