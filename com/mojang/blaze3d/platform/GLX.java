package com.mojang.blaze3d.platform;

import com.google.common.base.Joiner;
import com.mojang.blaze3d.GLFWErrorCapture;
import com.mojang.blaze3d.GLFWErrorScope;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import org.lwjgl.Version;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWErrorCallbackI;
import org.lwjgl.glfw.GLFWVidMode;
import org.slf4j.Logger;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;

public class GLX {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static int _getRefreshRate(Window window) {
    RenderSystem.assertOnRenderThread();
    long monitor = GLFW.glfwGetWindowMonitor(window.handle());
    if (monitor == 0L)
      monitor = GLFW.glfwGetPrimaryMonitor(); 
    GLFWVidMode videoMode = (monitor == 0L) ? null : GLFW.glfwGetVideoMode(monitor);
    return (videoMode == null) ? 0 : videoMode.refreshRate();
  }
  
  public static String _getLWJGLVersion() {
    return Version.getVersion();
  }
  
  private static int glfwPlatformType = 393221;
  
  private static String cpuInfo;
  
  public static LongSupplier _initGlfw() {
    LongSupplier timeSource;
    Window.checkGlfwError((error, description) -> {
          throw new IllegalStateException(String.format(Locale.ROOT, "GLFW error before init: [0x%X]%s", error, description));
        });
    GLFWErrorCapture collectedErrors = new GLFWErrorCapture();
    try (GLFWErrorScope null = new GLFWErrorScope(collectedErrors)) {
      if (GLFW.glfwPlatformSupported(393219) && GLFW.glfwPlatformSupported(393220))
        if (!SharedConstants.DEBUG_PREFER_WAYLAND)
          GLFW.glfwInitHint(327683, 393220);  
      if (GLFW.glfwInit()) {
        timeSource = (() -> (long)(GLFW.glfwGetTime() * 1.0E9D));
      } else {
        throw new IllegalStateException("Failed to initialize GLFW, errors: " + Joiner.on(",").join(collectedErrors));
      } 
      glfwPlatformType = GLFW.glfwGetPlatform();
    } 
    for (GLFWErrorCapture.Error error : (Iterable<GLFWErrorCapture.Error>)collectedErrors)
      LOGGER.error("GLFW error collected during initialization: {}", error); 
    return timeSource;
  }
  
  public static int getGlfwPlatform() {
    return glfwPlatformType;
  }
  
  public static void _setGlfwErrorCallback(GLFWErrorCallbackI onFullscreenError) {
    GLFWErrorCallback previousCallback = GLFW.glfwSetErrorCallback(onFullscreenError);
    if (previousCallback != null)
      previousCallback.free(); 
  }
  
  public static boolean _shouldClose(Window window) {
    return GLFW.glfwWindowShouldClose(window.handle());
  }
  
  public static String _getCpuInfo() {
    if (cpuInfo == null) {
      cpuInfo = "<unknown>";
      try {
        CentralProcessor processor = new SystemInfo().getHardware().getProcessor();
        cpuInfo = String.format(Locale.ROOT, "%dx %s", processor.getLogicalProcessorCount(), processor.getProcessorIdentifier().getName()).replaceAll("\\s+", " ");
      } catch (Throwable e) {}
    } 
    return cpuInfo;
  }
  
  public static <T> T make(Supplier<T> factory) {
    return factory.get();
  }
  
  public static int glfwBool(boolean value) {
    return value ? 1 : 0;
  }
}
