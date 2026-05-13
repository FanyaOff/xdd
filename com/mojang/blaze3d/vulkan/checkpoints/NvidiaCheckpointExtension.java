package com.mojang.blaze3d.vulkan.checkpoints;

import com.mojang.blaze3d.vulkan.VulkanDevice;
import com.mojang.blaze3d.vulkan.VulkanQueue;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.NVDeviceDiagnosticCheckpoints;
import org.lwjgl.vulkan.VkCheckpointData2NV;
import org.lwjgl.vulkan.VkCommandBuffer;

public class NvidiaCheckpointExtension implements CheckpointExtension {
  private final List<NvidiaCheckpointStorage> storages = new ArrayList<>();
  
  public CheckpointExtension.CheckpointStorage createStorage(VulkanDevice device, VulkanQueue queue, int maxFramesInFlight) {
    NvidiaCheckpointStorage storage = new NvidiaCheckpointStorage(queue, maxFramesInFlight);
    this.storages.add(storage);
    return storage;
  }
  
  public List<CheckpointExtension.QueueCheckpoints> retrieveCheckpoints(boolean isDeviceLost) {
    if (!isDeviceLost)
      return List.of(); 
    List<CheckpointExtension.QueueCheckpoints> result = new ArrayList<>(this.storages.size());
    for (NvidiaCheckpointStorage storage : this.storages)
      result.add(storage.retrieveCheckpoints()); 
    return result;
  }
  
  public void close() {}
  
  private static class NvidiaCheckpointStorage extends AbstractCheckpointStorage {
    protected NvidiaCheckpointStorage(VulkanQueue queue, int maxFramesInFlight) {
      super(queue, maxFramesInFlight);
    }
    
    protected void recordCheckpoint(VkCommandBuffer commandBuffer, int id) {
      NVDeviceDiagnosticCheckpoints.vkCmdSetCheckpointNV(commandBuffer, (long)id);
    }
    
    public CheckpointExtension.QueueCheckpoints retrieveCheckpoints() {
      List<CheckpointExtension.StageCheckpoint> stageCheckpoints = new ArrayList<>();
      try (MemoryStack stack = MemoryStack.stackPush()) {
        IntBuffer count = stack.callocInt(1);
        NVDeviceDiagnosticCheckpoints.vkGetQueueCheckpointData2NV(this.queue, count, null);
        VkCheckpointData2NV.Buffer data = VkCheckpointData2NV.calloc(count.get(0), stack);
        for (int i = 0; i < count.get(0); i++)
          ((VkCheckpointData2NV)data.get(i)).sType$Default(); 
        NVDeviceDiagnosticCheckpoints.vkGetQueueCheckpointData2NV(this.queue, count, data);
        while (data.remaining() > 0) {
          VkCheckpointData2NV checkpointData = (VkCheckpointData2NV)data.get();
          AbstractCheckpointStorage.Checkpoint checkpoint = findCheckpoint((int)checkpointData.pCheckpointMarker());
          if (checkpoint != null)
            stageCheckpoints.add(new CheckpointExtension.StageCheckpoint(checkpointData.stage(), checkpoint.type(), checkpoint.label())); 
        } 
      } 
      return new CheckpointExtension.QueueCheckpoints(this.queue.address(), stageCheckpoints);
    }
  }
}
