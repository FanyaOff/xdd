package com.mojang.blaze3d.opengl;

import java.nio.ByteBuffer;
import java.util.Set;
import java.util.function.Supplier;
import org.lwjgl.opengl.GLCapabilities;

public abstract class BufferStorage {
  public static BufferStorage create(GLCapabilities capabilities, Set<String> enabledExtensions) {
    if (capabilities.GL_ARB_buffer_storage && GlDevice.USE_GL_ARB_buffer_storage) {
      enabledExtensions.add("GL_ARB_buffer_storage");
      return new Immutable();
    } 
    return new Mutable();
  }
  
  public abstract GlBuffer createBuffer(DirectStateAccess paramDirectStateAccess, Supplier<String> paramSupplier, int paramInt, long paramLong);
  
  public abstract GlBuffer createBuffer(DirectStateAccess paramDirectStateAccess, Supplier<String> paramSupplier, int paramInt, ByteBuffer paramByteBuffer);
  
  private static class Mutable extends BufferStorage {
    public GlBuffer createBuffer(DirectStateAccess dsa, Supplier<String> label, int usage, long size) {
      int buffer = dsa.createBuffer();
      dsa.bufferData(buffer, size, usage);
      return new GlBuffer(label, dsa, usage, size, buffer, false);
    }
    
    public GlBuffer createBuffer(DirectStateAccess dsa, Supplier<String> label, int usage, ByteBuffer data) {
      int buffer = dsa.createBuffer();
      int size = data.remaining();
      dsa.bufferData(buffer, data, usage);
      return new GlBuffer(label, dsa, usage, (long)size, buffer, false);
    }
  }
  
  private static class Immutable extends BufferStorage {
    public GlBuffer createBuffer(DirectStateAccess dsa, Supplier<String> label, int usage, long size) {
      int buffer = dsa.createBuffer();
      dsa.bufferStorage(buffer, size, usage);
      return new GlBuffer(label, dsa, usage, size, buffer, true);
    }
    
    public GlBuffer createBuffer(DirectStateAccess dsa, Supplier<String> label, int usage, ByteBuffer data) {
      int buffer = dsa.createBuffer();
      int size = data.remaining();
      dsa.bufferStorage(buffer, data, usage);
      return new GlBuffer(label, dsa, usage, (long)size, buffer, true);
    }
  }
}
