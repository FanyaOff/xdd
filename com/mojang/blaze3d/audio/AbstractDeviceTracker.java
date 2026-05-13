package com.mojang.blaze3d.audio;

import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.util.Util;

public abstract class AbstractDeviceTracker implements DeviceTracker {
  private volatile DeviceList deviceList;
  
  private final AtomicBoolean updatePending = new AtomicBoolean();
  
  public AbstractDeviceTracker(DeviceList deviceList) {
    this.deviceList = deviceList;
  }
  
  protected abstract boolean isUpdateRequested();
  
  protected abstract void discardUpdateRequest();
  
  public DeviceList currentDevices() {
    return this.deviceList;
  }
  
  public void forceRefresh() {
    discardUpdateRequest();
    this.deviceList = DeviceList.query();
  }
  
  public void tick() {
    if (isUpdateRequested()) {
      discardUpdateRequest();
      if (this.updatePending.compareAndSet(false, true))
        Util.ioPool().execute(() -> {
              this.deviceList = DeviceList.query();
              this.updatePending.set(false);
            }); 
    } 
  }
}
