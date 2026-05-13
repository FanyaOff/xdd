package com.mojang.blaze3d.vulkan;

import com.mojang.blaze3d.systems.BackendCreationException;
import com.mojang.blaze3d.systems.DeviceType;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntMaps;
import it.unimi.dsi.fastutil.ints.IntIntImmutablePair;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import java.nio.IntBuffer;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceDriverProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Properties;
import org.lwjgl.vulkan.VkQueueFamilyProperties;

public class VulkanPhysicalDevice implements AutoCloseable {
  private final VkPhysicalDevice vkPhysicalDevice;
  
  private final VkExtensionProperties.Buffer vkDeviceExtensions;
  
  private final VkPhysicalDeviceFeatures2 vkPhysicalDeviceFeatures;
  
  private final VkPhysicalDeviceProperties2 vkPhysicalDeviceProperties;
  
  private final VkPhysicalDeviceVulkan11Properties vkPhysicalDeviceVulkan11Properties;
  
  private final VkPhysicalDeviceDriverProperties vkPhysicalDeviceDriverProperties;
  
  private final Int2IntMap queueFamilyCreateInfoMap;
  
  private final IntIntPair graphicsQueueFamilyAndIndex;
  
  private final IntIntPair computeQueueFamilyAndIndex;
  
  private final IntIntPair transferQueueFamilyAndIndex;
  
  public VulkanPhysicalDevice(VkPhysicalDevice vkPhysicalDevice) throws BackendCreationException {
    try (MemoryStack stack = MemoryStack.stackPush()) {
      this.vkPhysicalDevice = vkPhysicalDevice;
      IntBuffer intBuffer = stack.callocInt(1);
      this.vkPhysicalDeviceProperties = VkPhysicalDeviceProperties2.calloc().sType$Default();
      this.vkPhysicalDeviceVulkan11Properties = VkPhysicalDeviceVulkan11Properties.calloc().sType$Default();
      this.vkPhysicalDeviceDriverProperties = VkPhysicalDeviceDriverProperties.calloc().sType$Default();
      this.vkPhysicalDeviceProperties.pNext(this.vkPhysicalDeviceDriverProperties);
      this.vkPhysicalDeviceProperties.pNext(this.vkPhysicalDeviceVulkan11Properties);
      VK12.vkGetPhysicalDeviceProperties2(vkPhysicalDevice, this.vkPhysicalDeviceProperties);
      VulkanUtils.throwIfFailure(VK12.vkEnumerateDeviceExtensionProperties(vkPhysicalDevice, null, intBuffer, null), "Failed to get number of device extension properties", BackendCreationException.Reason.VULKAN_NO_DEVICE);
      this.vkDeviceExtensions = VkExtensionProperties.calloc(intBuffer.get(0));
      VulkanUtils.throwIfFailure(VK12.vkEnumerateDeviceExtensionProperties(vkPhysicalDevice, null, intBuffer, this.vkDeviceExtensions), "Failed to get extension properties", BackendCreationException.Reason.VULKAN_NO_DEVICE);
      VK12.vkGetPhysicalDeviceQueueFamilyProperties(vkPhysicalDevice, intBuffer, null);
      VkQueueFamilyProperties.Buffer vkQueueFamilyProps = VkQueueFamilyProperties.calloc(intBuffer.get(0), stack);
      VK12.vkGetPhysicalDeviceQueueFamilyProperties(vkPhysicalDevice, intBuffer, vkQueueFamilyProps);
      this.vkPhysicalDeviceFeatures = VkPhysicalDeviceFeatures2.calloc().sType$Default();
      VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, this.vkPhysicalDeviceFeatures);
      int graphicsQueueFamily = -1;
      int computeQueueFamily = -1;
      int transferQueueFamily = -1;
      int computeQueueFamilyBits = -1;
      int transferQueueFamilyBits = -1;
      int numQueueFamilies = vkQueueFamilyProps.capacity();
      for (int i = 0; i < numQueueFamilies; i++) {
        int familyUsedQueues = 0;
        VkQueueFamilyProperties queueFamilyProperties = (VkQueueFamilyProperties)vkQueueFamilyProps.get(i);
        if (graphicsQueueFamily == -1 && VulkanUtils.hasAllBits(queueFamilyProperties.queueFlags(), 3) && GLFWVulkan.glfwGetPhysicalDevicePresentationSupport(vkPhysicalDevice.getInstance(), vkPhysicalDevice, i)) {
          graphicsQueueFamily = i;
          familyUsedQueues++;
        } 
        if (queueFamilyProperties.queueCount() > familyUsedQueues) {
          if (VulkanUtils.hasAllBits(queueFamilyProperties.queueFlags(), 2))
            if (computeQueueFamily == -1 || Integer.bitCount(queueFamilyProperties.queueFlags()) <= Integer.bitCount(computeQueueFamilyBits)) {
              computeQueueFamily = i;
              computeQueueFamilyBits = queueFamilyProperties.queueFlags();
              familyUsedQueues++;
            }  
          if (queueFamilyProperties.queueCount() > familyUsedQueues)
            if (VulkanUtils.hasAnyBit(queueFamilyProperties.queueFlags(), 7))
              if (transferQueueFamily == -1 || Integer.bitCount(queueFamilyProperties.queueFlags()) <= Integer.bitCount(transferQueueFamilyBits)) {
                transferQueueFamily = i;
                transferQueueFamilyBits = queueFamilyProperties.queueFlags();
                familyUsedQueues++;
              }   
        } 
      } 
      Int2IntArrayMap int2IntArrayMap = new Int2IntArrayMap();
      int graphicsQueueIndex = int2IntArrayMap.put(graphicsQueueFamily, int2IntArrayMap.get(graphicsQueueFamily) + 1);
      int computeQueueIndex = int2IntArrayMap.put(computeQueueFamily, int2IntArrayMap.get(computeQueueFamily) + 1);
      int transferQueueIndex = int2IntArrayMap.put(transferQueueFamily, int2IntArrayMap.get(transferQueueFamily) + 1);
      int2IntArrayMap.remove(-1);
      this.queueFamilyCreateInfoMap = Int2IntMaps.unmodifiable((Int2IntMap)int2IntArrayMap);
      this.graphicsQueueFamilyAndIndex = (graphicsQueueFamily == -1) ? null : new IntIntImmutablePair(graphicsQueueFamily, graphicsQueueIndex);
      this.computeQueueFamilyAndIndex = (computeQueueFamily == -1) ? null : new IntIntImmutablePair(computeQueueFamily, computeQueueIndex);
      this.transferQueueFamilyAndIndex = (transferQueueFamily == -1) ? null : new IntIntImmutablePair(transferQueueFamily, transferQueueIndex);
    } 
  }
  
  public void close() {
    this.vkPhysicalDeviceFeatures.free();
    this.vkDeviceExtensions.free();
    this.vkPhysicalDeviceVulkan11Properties.free();
    this.vkPhysicalDeviceDriverProperties.free();
    this.vkPhysicalDeviceProperties.free();
  }
  
  public String deviceName() {
    return this.vkPhysicalDeviceProperties.properties().deviceNameString();
  }
  
  public String vendorName() {
    int vendorId = this.vkPhysicalDeviceProperties.properties().vendorID();
    switch (vendorId) {
      case 4098:
      case 4130:
      
      case 4318:
      case 4818:
      
      case 32902:
      
      case 5772:
      case 6091:
      case 6505:
      case 20803:
      
      case 4112:
      
      case 5348:
      
      case 5045:
      
      case 5140:
      
      case 4203:
      
      default:
        break;
    } 
    return 








      
      String.format(Locale.ROOT, "0x%x", vendorId);
  }
  
  public VkPhysicalDevice vkPhysicalDevice() {
    return this.vkPhysicalDevice;
  }
  
  public VkPhysicalDeviceProperties vkPhysicalDeviceProperties() {
    return this.vkPhysicalDeviceProperties.properties();
  }
  
  public VkPhysicalDeviceVulkan11Properties vkPhysicalDeviceVulkan11Properties() {
    return this.vkPhysicalDeviceVulkan11Properties;
  }
  
  public VkPhysicalDeviceDriverProperties vkPhysicalDeviceDriverProperties() {
    return this.vkPhysicalDeviceDriverProperties;
  }
  
  public boolean hasDeviceExtension(String name) {
    return this.vkDeviceExtensions.stream().anyMatch(e -> e.extensionNameString().equals(name));
  }
  
  public Set<String> getMissingExtensions(Collection<String> required) {
    Set<String> remaining = new HashSet<>(required);
    for (VkExtensionProperties extension : (Iterable<VkExtensionProperties>)this.vkDeviceExtensions)
      remaining.remove(extension.extensionNameString()); 
    return remaining;
  }
  
  public Int2IntMap queueFamilyCreateInfoMap() {
    return this.queueFamilyCreateInfoMap;
  }
  
  public IntIntPair graphicsQueueFamilyAndIndex() {
    return this.graphicsQueueFamilyAndIndex;
  }
  
  public IntIntPair computeQueueFamilyAndIndex() {
    return this.computeQueueFamilyAndIndex;
  }
  
  public IntIntPair transferQueueFamilyAndIndex() {
    return this.transferQueueFamilyAndIndex;
  }
  
  private static String getStandardEncodingVersion(int version) {
    int major = version >>> 22 & 0x7F;
    int minor = version >>> 12 & 0x3FF;
    int patch = version & 0xFFF;
    return String.format(Locale.ROOT, "%d.%d.%d", major, minor, patch);
  }
  
  public String driverInfo() {
    int apiVersion = this.vkPhysicalDeviceProperties.properties().apiVersion();
    String versionString = getStandardEncodingVersion(apiVersion);
    return String.format(Locale.ROOT, "%s %s %s", versionString, this.vkPhysicalDeviceDriverProperties.driverNameString(), this.vkPhysicalDeviceDriverProperties.driverInfoString());
  }
  
  public DeviceType deviceType() {
    switch (this.vkPhysicalDeviceProperties.properties().deviceType()) {
      case 1:
      
      case 2:
      
      case 3:
      
      case 4:
      
      default:
        break;
    } 
    return 



      
      DeviceType.OTHER;
  }
}
