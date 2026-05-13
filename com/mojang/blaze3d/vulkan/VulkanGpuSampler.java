package com.mojang.blaze3d.vulkan;

import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import java.nio.LongBuffer;
import java.util.OptionalDouble;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkSamplerCreateInfo;

public class VulkanGpuSampler extends GpuSampler implements Destroyable {
  private final long vkSampler;
  
  private final VulkanDevice device;
  
  private final AddressMode addressModeU;
  
  private final AddressMode addressModeV;
  
  private final FilterMode minFilter;
  
  private final FilterMode magFilter;
  
  private final int maxAnisotropy;
  
  private final OptionalDouble maxLod;
  
  private boolean closed;
  
  public VulkanGpuSampler(VulkanDevice device, AddressMode addressModeU, AddressMode addressModeV, FilterMode minFilter, FilterMode magFilter, int maxAnisotropy, OptionalDouble maxLod) {
    this.device = device;
    this.addressModeU = addressModeU;
    this.addressModeV = addressModeV;
    this.minFilter = minFilter;
    this.magFilter = magFilter;
    this.maxAnisotropy = maxAnisotropy;
    this.maxLod = maxLod;
    try (MemoryStack stack = MemoryStack.stackPush()) {
      VkSamplerCreateInfo createInfo = VkSamplerCreateInfo.calloc(stack).sType$Default();
      createInfo.magFilter(VulkanConst.toVk(magFilter));
      createInfo.minFilter(VulkanConst.toVk(minFilter));
      createInfo.mipmapMode((maxLod.orElse(1000.0D) > 0.25D) ? 1 : 0);
      createInfo.addressModeU(VulkanConst.toVk(addressModeU));
      createInfo.addressModeV(VulkanConst.toVk(addressModeV));
      createInfo.mipLodBias(0.0F);
      createInfo.maxLod(Math.max(0.25F, (float)maxLod.orElse(1000.0D)));
      createInfo.anisotropyEnable((maxAnisotropy > 1));
      createInfo.maxAnisotropy((float)maxAnisotropy);
      LongBuffer pointer = stack.callocLong(1);
      VulkanUtils.crashIfFailure(device, VK12.vkCreateSampler(device.vkDevice(), createInfo, null, pointer), "Can't create sampler");
      this.vkSampler = pointer.get(0);
    } 
  }
  
  public void destroy() {
    VK12.vkDestroySampler(this.device.vkDevice(), this.vkSampler, null);
  }
  
  public void close() {
    if (this.closed)
      return; 
    this.closed = true;
    this.device.createCommandEncoder().queueForDestroy(this);
  }
  
  public AddressMode getAddressModeU() {
    return this.addressModeU;
  }
  
  public AddressMode getAddressModeV() {
    return this.addressModeV;
  }
  
  public FilterMode getMinFilter() {
    return this.minFilter;
  }
  
  public FilterMode getMagFilter() {
    return this.magFilter;
  }
  
  public int getMaxAnisotropy() {
    return this.maxAnisotropy;
  }
  
  public OptionalDouble getMaxLod() {
    return this.maxLod;
  }
  
  public long vkSampler() {
    return this.vkSampler;
  }
}
