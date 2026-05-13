package com.mojang.blaze3d.vulkan;

import com.mojang.logging.LogUtils;
import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTDebugUtils;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDebugUtilsLabelEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackDataEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCreateInfoEXT;
import org.lwjgl.vulkan.VkDebugUtilsObjectNameInfoEXT;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.slf4j.Logger;

public interface VulkanDebug {
  static VulkanDebug create(int verbosity, boolean wantsDebugLabels, Set<String> availableExtensions, Set<String> enabledExtensions) {
    if ((verbosity > 0 || wantsDebugLabels) && availableExtensions.contains("VK_EXT_debug_utils")) {
      enabledExtensions.add("VK_EXT_debug_utils");
      return new Enabled(verbosity, wantsDebugLabels);
    } 
    return new Disabled();
  }
  
  void chainCreateInfo(VkInstanceCreateInfo paramVkInstanceCreateInfo, MemoryStack paramMemoryStack);
  
  void setup(VkInstance paramVkInstance);
  
  void setObjectName(VkDevice paramVkDevice, int paramInt, long paramLong, String paramString);
  
  void setObjectName(VkDevice paramVkDevice, int paramInt, long paramLong, Supplier<String> paramSupplier);
  
  void beginDebugGroup(VkCommandBuffer paramVkCommandBuffer, Supplier<String> paramSupplier);
  
  void endDebugGroup(VkCommandBuffer paramVkCommandBuffer);
  
  void destroy(VkInstance paramVkInstance);
  
  boolean enabled();
  
  public static class Enabled implements VulkanDebug {
    private static final StackWalker STACK_WALKER = StackWalker.getInstance(Set.of(StackWalker.Option.RETAIN_CLASS_REFERENCE), 3);
    
    private static final Logger LOGGER = LogUtils.getLogger();
    
    public static final int MESSAGE_TYPE_BITMASK = 7;
    
    private static final int[] DEBUG_LEVELS = new int[] { 4096, 256, 16, 1 };
    
    private final boolean wantsDebugLabels;
    
    private long messenger;
    
    private final int severityBitmask;
    
    public Enabled(int verbosity, boolean wantsDebugLabels) {
      this.wantsDebugLabels = wantsDebugLabels;
      int severityBitmask = 0;
      if (verbosity > 0)
        for (int i = 0; i < Math.min(verbosity, DEBUG_LEVELS.length); i++)
          severityBitmask |= DEBUG_LEVELS[i];  
      this.severityBitmask = severityBitmask;
    }
    
    public void chainCreateInfo(VkInstanceCreateInfo instanceCreateInfo, MemoryStack stack) {
      if (this.severityBitmask > 0)
        instanceCreateInfo.pNext(
            VkDebugUtilsMessengerCreateInfoEXT.calloc(stack)
            .sType$Default()
            .messageSeverity(this.severityBitmask)
            .messageType(7)
            .pfnUserCallback(this::onDebugMessage)); 
    }
    
    public void setup(VkInstance vkInstance) {
      try (MemoryStack stack = MemoryStack.stackPush()) {
        LongBuffer pointer = stack.callocLong(1);
        VkDebugUtilsMessengerCreateInfoEXT createInfo = VkDebugUtilsMessengerCreateInfoEXT.calloc(stack)
          .sType$Default()
          .messageSeverity(this.severityBitmask)
          .messageType(7)
          .pfnUserCallback(this::onDebugMessage);
        int result = EXTDebugUtils.vkCreateDebugUtilsMessengerEXT(vkInstance, createInfo, null, pointer);
        if (result != 0) {
          LOGGER.error("Error creating debug utils messenger: {}", VulkanUtils.resultToString(result));
          return;
        } 
        this.messenger = pointer.get(0);
      } 
    }
    
    public void setObjectName(VkDevice device, int objectType, long objectHandle, String label) {
      if (!this.wantsDebugLabels)
        return; 
      try (MemoryStack stack = MemoryStack.stackPush()) {
        ByteBuffer name = stack.UTF8(label);
        VkDebugUtilsObjectNameInfoEXT nameInfo = VkDebugUtilsObjectNameInfoEXT.calloc(stack)
          .sType$Default()
          .pObjectName(name)
          .objectType(objectType)
          .objectHandle(objectHandle);
        EXTDebugUtils.vkSetDebugUtilsObjectNameEXT(device, nameInfo);
      } 
    }
    
    public void setObjectName(VkDevice device, int objectType, long objectHandle, Supplier<String> label) {
      if (!this.wantsDebugLabels)
        return; 
      setObjectName(device, objectType, objectHandle, label.get());
    }
    
    private int onDebugMessage(int messageSeverity, int messageTypes, long pCallbackData, long pUserData) {
      VkDebugUtilsMessengerCallbackDataEXT callbackData = VkDebugUtilsMessengerCallbackDataEXT.create(pCallbackData);
      String message = callbackData.pMessageString();
      if ((messageSeverity & 0x10) != 0) {
        LOGGER.info("{}", message);
      } else if ((messageSeverity & 0x100) != 0) {
        LOGGER.warn("{}", message);
      } else {
        if ((messageSeverity & 0x1000) != 0) {
          if (message != null && (message.contains("vkDestroyInstance") || message.contains("vkDestroyDevice"))) {
            LOGGER.error("{}", message);
          } else {
            String callStack = STACK_WALKER.walk(s -> 


                
                s.filter(frame -> (frame.getDeclaringClass() != Enabled.class && !frame.getDeclaringClass().getPackageName().startsWith("org.lwjgl"))).limit(5L).map(frame -> "\t" + String.valueOf(frame)).collect(Collectors.joining("\n")));
            LOGGER.error("{}\n{}", message, callStack);
          } 
          return 1;
        } 
        LOGGER.debug("{}", message);
      } 
      return 0;
    }
    
    public void beginDebugGroup(VkCommandBuffer buffer, Supplier<String> label) {
      if (!this.wantsDebugLabels)
        return; 
      try (MemoryStack stack = MemoryStack.stackPush()) {
        ByteBuffer name = stack.UTF8(label.get());
        VkDebugUtilsLabelEXT nameInfo = VkDebugUtilsLabelEXT.calloc(stack)
          .sType$Default()
          .pLabelName(name);
        EXTDebugUtils.vkCmdBeginDebugUtilsLabelEXT(buffer, nameInfo);
      } 
    }
    
    public void endDebugGroup(VkCommandBuffer buffer) {
      if (!this.wantsDebugLabels)
        return; 
      EXTDebugUtils.vkCmdEndDebugUtilsLabelEXT(buffer);
    }
    
    public void destroy(VkInstance instance) {
      if (this.messenger != 0L)
        EXTDebugUtils.vkDestroyDebugUtilsMessengerEXT(instance, this.messenger, null); 
    }
    
    public boolean enabled() {
      return true;
    }
  }
  
  public static class Disabled implements VulkanDebug {
    public void chainCreateInfo(VkInstanceCreateInfo instanceCreateInfo, MemoryStack stack) {}
    
    public void setup(VkInstance vkInstance) {}
    
    public void setObjectName(VkDevice device, int objectType, long objectHandle, String label) {}
    
    public void setObjectName(VkDevice device, int objectType, long objectHandle, Supplier<String> label) {}
    
    public void beginDebugGroup(VkCommandBuffer buffer, Supplier<String> label) {}
    
    public void endDebugGroup(VkCommandBuffer buffer) {}
    
    public void destroy(VkInstance instance) {}
    
    public boolean enabled() {
      return false;
    }
  }
}
