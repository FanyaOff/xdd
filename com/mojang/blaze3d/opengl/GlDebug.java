package com.mojang.blaze3d.opengl;

import com.google.common.collect.EvictingQueue;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import org.lwjgl.opengl.ARBDebugOutput;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.opengl.GLDebugMessageARBCallback;
import org.lwjgl.opengl.GLDebugMessageARBCallbackI;
import org.lwjgl.opengl.GLDebugMessageCallback;
import org.lwjgl.opengl.GLDebugMessageCallbackI;
import org.lwjgl.opengl.KHRDebug;
import org.slf4j.Logger;

public class GlDebug {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int CIRCULAR_LOG_SIZE = 10;
  
  private static String printUnknownToken(int token) {
    return "Unknown (0x" + HexFormat.of().withUpperCase().toHexDigits(token) + ")";
  }
  
  public static String sourceToString(int source) {
    switch (source) {
      case 33350:
      
      case 33351:
      
      case 33352:
      
      case 33353:
      
      case 33354:
      
      case 33355:
      
      default:
        break;
    } 
    return 





      
      printUnknownToken(source);
  }
  
  public static String typeToString(int type) {
    switch (type) {
      case 33356:
      
      case 33357:
      
      case 33358:
      
      case 33359:
      
      case 33360:
      
      case 33361:
      
      case 33384:
      
      default:
        break;
    } 
    return 






      
      printUnknownToken(type);
  }
  
  public static String severityToString(int severity) {
    switch (severity) {
      case 37190:
      
      case 37191:
      
      case 37192:
      
      case 33387:
      
      default:
        break;
    } 
    return 



      
      printUnknownToken(severity);
  }
  
  private final Queue<LogEntry> MESSAGE_BUFFER = (Queue<LogEntry>)EvictingQueue.create(10);
  
  private volatile LogEntry lastEntry;
  
  private void printDebugLog(int source, int type, int id, int severity, int length, long message, long userParam) {
    LogEntry entry;
    String msg = GLDebugMessageCallback.getMessage(length, message);
    synchronized (this.MESSAGE_BUFFER) {
      entry = this.lastEntry;
      if (entry == null || !entry.isSame(source, type, id, severity, msg)) {
        entry = new LogEntry(source, type, id, severity, msg);
        this.MESSAGE_BUFFER.add(entry);
        this.lastEntry = entry;
      } else {
        entry.count++;
      } 
    } 
    LOGGER.info("OpenGL debug message: {}", entry);
  }
  
  public List<String> getLastOpenGlDebugMessages() {
    synchronized (this.MESSAGE_BUFFER) {
      List<String> result = Lists.newArrayListWithCapacity(this.MESSAGE_BUFFER.size());
      for (LogEntry e : this.MESSAGE_BUFFER)
        result.add(String.valueOf(e) + " x " + String.valueOf(e)); 
      return result;
    } 
  }
  
  private static final List<Integer> DEBUG_LEVELS = (List<Integer>)ImmutableList.of(Integer.valueOf(37190), Integer.valueOf(37191), Integer.valueOf(37192), Integer.valueOf(33387));
  
  private static final List<Integer> DEBUG_LEVELS_ARB = (List<Integer>)ImmutableList.of(Integer.valueOf(37190), Integer.valueOf(37191), Integer.valueOf(37192));
  
  public static GlDebug enableDebugCallback(int verbosity, boolean debugSynchronousGlLogs, Set<String> enabledExtensions) {
    if (verbosity <= 0)
      return null; 
    GLCapabilities caps = GL.getCapabilities();
    if (caps.GL_KHR_debug && GlDevice.USE_GL_KHR_debug) {
      GlDebug debug = new GlDebug();
      enabledExtensions.add("GL_KHR_debug");
      GL33C.glEnable(37600);
      if (debugSynchronousGlLogs)
        GL33C.glEnable(33346); 
      for (int i = 0; i < DEBUG_LEVELS.size(); i++) {
        boolean isEnabled = (i < verbosity);
        KHRDebug.glDebugMessageControl(4352, 4352, DEBUG_LEVELS.get(i).intValue(), null, isEnabled);
      } 
      Objects.requireNonNull(debug);
      KHRDebug.glDebugMessageCallback((GLDebugMessageCallbackI)GLDebugMessageCallback.create(debug::printDebugLog), 0L);
      return debug;
    } 
    if (caps.GL_ARB_debug_output && GlDevice.USE_GL_ARB_debug_output) {
      GlDebug debug = new GlDebug();
      enabledExtensions.add("GL_ARB_debug_output");
      if (debugSynchronousGlLogs)
        GL33C.glEnable(33346); 
      for (int i = 0; i < DEBUG_LEVELS_ARB.size(); i++) {
        boolean isEnabled = (i < verbosity);
        ARBDebugOutput.glDebugMessageControlARB(4352, 4352, DEBUG_LEVELS_ARB.get(i).intValue(), null, isEnabled);
      } 
      Objects.requireNonNull(debug);
      ARBDebugOutput.glDebugMessageCallbackARB((GLDebugMessageARBCallbackI)GLDebugMessageARBCallback.create(debug::printDebugLog), 0L);
      return debug;
    } 
    return null;
  }
  
  private static class LogEntry {
    private final int id;
    
    private final int source;
    
    private final int type;
    
    private final int severity;
    
    private final String message;
    
    private int count = 1;
    
    private LogEntry(int source, int type, int id, int severity, String message) {
      this.id = id;
      this.source = source;
      this.type = type;
      this.severity = severity;
      this.message = message;
    }
    
    private boolean isSame(int source, int type, int id, int severity, String message) {
      return (type == this.type && source == this.source && id == this.id && severity == this.severity && 


        
        message.equals(this.message));
    }
    
    public String toString() {
      return "id=" + this.id + ", source=" + 
        GlDebug.sourceToString(this.source) + ", type=" + 
        GlDebug.typeToString(this.type) + ", severity=" + 
        GlDebug.severityToString(this.severity) + ", message='" + this.message + "'";
    }
  }
}
