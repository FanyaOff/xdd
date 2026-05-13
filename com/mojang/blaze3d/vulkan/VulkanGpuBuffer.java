package com.mojang.blaze3d.vulkan;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.function.Supplier;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocationCreateInfo;
import org.lwjgl.vulkan.VkBufferCreateInfo;

public class VulkanGpuBuffer extends GpuBuffer implements Destroyable {
  private final VulkanDevice device;
  
  private boolean closed = false;
  
  private final long vkBuffer;
  
  private final long vmaAllocation;
  
  private int mappingRefCount = 0;
  
  public VulkanGpuBuffer(VulkanDevice device, Supplier<String> label, int usage, long size, boolean forceHostVisibleAllocation) {
    super(usage, size);
    this.device = device;
    try (MemoryStack stack = MemoryStack.stackPush()) {
      VkBufferCreateInfo bufferCreateInfo = VkBufferCreateInfo.calloc(stack).sType$Default();
      bufferCreateInfo.size(size);
      bufferCreateInfo.usage(VulkanConst.bufferUsageToVk(usage));
      bufferCreateInfo.sharingMode(0);
      bufferCreateInfo.pQueueFamilyIndices(null);
      VmaAllocationCreateInfo allocCreateInfo = VmaAllocationCreateInfo.calloc(stack);
      allocCreateInfo.usage(8);
      if (forceHostVisibleAllocation)
        allocCreateInfo.requiredFlags(allocCreateInfo.requiredFlags() | 0x2); 
      if (VulkanUtils.hasAnyBit(usage, 3)) {
        allocCreateInfo.requiredFlags(allocCreateInfo.requiredFlags() | 0x2 | 0x4);
        if (VulkanUtils.hasAnyBit(usage, 1)) {
          allocCreateInfo.preferredFlags(allocCreateInfo.preferredFlags() | 0x8);
          allocCreateInfo.flags(allocCreateInfo.flags() | 0x800);
        } else {
          allocCreateInfo.flags(allocCreateInfo.flags() | 0x400);
        } 
      } 
      if (VulkanUtils.hasAnyBit(usage, 5))
        allocCreateInfo.usage(9); 
      LongBuffer bufferPtr = stack.callocLong(1);
      PointerBuffer allocPtr = stack.callocPointer(1);
      int result = Vma.vmaCreateBuffer(device.vma(), bufferCreateInfo, allocCreateInfo, bufferPtr, allocPtr, null);
      VulkanUtils.crashIfFailure(device, result, "Failed to allocate VkBuffer");
      this.vkBuffer = bufferPtr.get(0);
      this.vmaAllocation = allocPtr.get(0);
      if (label != null)
        device.instance().debug().setObjectName(device.vkDevice(), 9, this.vkBuffer, label); 
    } 
  }
  
  public void destroy() {
    Vma.vmaDestroyBuffer(this.device.vma(), this.vkBuffer, this.vmaAllocation);
  }
  
  public boolean isClosed() {
    return this.closed;
  }
  
  public void close() {
    if (this.closed)
      return; 
    this.closed = true;
    if (this.mappingRefCount != 0)
      throw new IllegalStateException("Attempt to close a mapped buffer"); 
    this.device.createCommandEncoder().queueForDestroy(this);
  }
  
  public long vkBuffer() {
    return this.vkBuffer;
  }
  
  public GpuBufferSlice.MappedView map(long offset, long length, boolean read, boolean write) {
    if (isClosed())
      throw new IllegalStateException("Buffer already closed"); 
    if (!read && !write)
      throw new IllegalArgumentException("At least read or write must be true"); 
    if (read && (usage() & 0x1) == 0)
      throw new IllegalStateException("Buffer is not readable"); 
    if (write && (usage() & 0x2) == 0)
      throw new IllegalStateException("Buffer is not writable"); 
    if (offset + length > size())
      throw new IllegalArgumentException("Cannot map more data than this buffer can hold (attempting to map " + length + " bytes at offset " + offset + " from " + size() + " size buffer)"); 
    if (length > Integer.MAX_VALUE)
      throw new IllegalArgumentException("Mapping buffer slice larger than 2GB is not supported"); 
    if (offset < 0L || length < 0L)
      throw new IllegalArgumentException("Offset or length must be positive integer values"); 
    this.mappingRefCount++;
    try (MemoryStack stack = MemoryStack.stackPush()) {
      PointerBuffer pointer = stack.callocPointer(1);
      VulkanUtils.crashIfFailure(this.device, Vma.vmaMapMemory(this.device.vma(), this.vmaAllocation, pointer), "Failed to map buffer");
      ByteBuffer byteBuffer = MemoryUtil.memByteBuffer(pointer.get(0) + offset, (int)length);
      return new GpuBufferSlice.MappedView(slice(offset, length), byteBuffer, new Runnable() {
            private boolean closed = false;
            
            public void run() {
              if (this.closed)
                return; 
              this.closed = true;
              VulkanGpuBuffer.this.mappingRefCount--;
              Vma.vmaUnmapMemory(VulkanGpuBuffer.this.device.vma(), VulkanGpuBuffer.this.vmaAllocation);
            }
          });
    } 
  }
}
