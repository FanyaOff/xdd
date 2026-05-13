package net.minecraft.network.syncher;

import java.util.List;

public interface SyncedDataHolder {
  void onSyncedDataUpdated(EntityDataAccessor<?> paramEntityDataAccessor);
  
  void onSyncedDataUpdated(List<SynchedEntityData.DataValue<?>> paramList);
}
