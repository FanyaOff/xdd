package com.mojang.blaze3d.vulkan.checkpoints;

import com.mojang.blaze3d.vulkan.VulkanDevice;
import com.mojang.blaze3d.vulkan.VulkanQueue;
import java.util.List;
import java.util.function.Supplier;
import org.lwjgl.vulkan.VkCommandBuffer;

public class NoopCheckpointExtension implements CheckpointExtension {
  public static final NoopCheckpointExtension INSTANCE = new NoopCheckpointExtension();
  
  public CheckpointExtension.CheckpointStorage createStorage(VulkanDevice device, VulkanQueue queue, int maxFramesInFlight) {
    return NoopCheckpointStorage.INSTANCE;
  }
  
  public List<CheckpointExtension.QueueCheckpoints> retrieveCheckpoints(boolean isDeviceLost) {
    return List.of();
  }
  
  public void close() {}
  
  private static class NoopCheckpointStorage implements CheckpointExtension.CheckpointStorage {
    private static final NoopCheckpointStorage INSTANCE = new NoopCheckpointStorage();
    
    public void rotate() {}
    
    public void recordCheckpoint(VkCommandBuffer commandBuffer, CheckpointExtension.CheckpointType type, Supplier<String> label) {}
  }
}
