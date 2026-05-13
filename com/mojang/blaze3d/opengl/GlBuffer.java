package com.mojang.blaze3d.opengl;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.jtracy.MemoryPool;
import com.mojang.jtracy.TracyClient;
import java.nio.ByteBuffer;
import java.util.function.Supplier;
import org.lwjgl.system.MemoryUtil;

public class GlBuffer extends GpuBuffer {
  protected static final MemoryPool MEMORY_POOl = TracyClient.createMemoryPool("GPU Buffers");
  
  protected boolean closed;
  
  protected final Supplier<String> label;
  
  private final DirectStateAccess dsa;
  
  protected final int handle;
  
  protected final boolean canPersistentMap;
  
  protected final int mappingFlags;
  
  protected int mappingRefCount = 0;
  
  protected ByteBuffer mappedBuffer;
  
  protected GlBuffer(Supplier<String> label, DirectStateAccess dsa, int usage, long size, int handle, boolean canPersistentMap) {
    super(usage, size);
    this.label = label;
    this.dsa = dsa;
    this.handle = handle;
    int clampedSize = (int)Math.min(size, Integer.MAX_VALUE);
    MEMORY_POOl.malloc((long)handle, clampedSize);
    int mappingFlags = 0;
    if ((usage & 0x1) != 0)
      mappingFlags |= 0x1; 
    if ((usage & 0x2) != 0)
      mappingFlags |= 0x32; 
    if (canPersistentMap)
      mappingFlags |= 0x40; 
    this.mappingFlags = mappingFlags;
    this.canPersistentMap = canPersistentMap;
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
    GlStateManager._glDeleteBuffers(this.handle);
    MEMORY_POOl.free((long)this.handle);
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
    if (offset > Integer.MAX_VALUE || length > Integer.MAX_VALUE)
      throw new IllegalArgumentException("Mapping buffers larger than 2GB is not supported"); 
    if (offset < 0L || length < 0L)
      throw new IllegalArgumentException("Offset or length must be positive integer values"); 
    this.mappingRefCount++;
    if (this.mappedBuffer == null) {
      GlStateManager.clearGlErrors();
      this.mappedBuffer = this.dsa.mapBufferRange(this.handle, 0L, size(), this.mappingFlags, usage());
      if (this.mappedBuffer == null)
        throw new IllegalStateException("Failed to map buffer"); 
    } 
    return new GpuBufferSlice.MappedView(slice(offset, length), MemoryUtil.memSlice(this.mappedBuffer, (int)offset, (int)length), new Runnable() {
          private boolean closed = false;
          
          public void run() {
            if (this.closed)
              return; 
            this.closed = true;
            if ((GlBuffer.this.mappingFlags & 0x10) != 0)
              GlBuffer.this.dsa.flushMappedBufferRange(GlBuffer.this.handle, GlBuffer.this.slice().offset(), GlBuffer.this.slice().length(), GlBuffer.this.usage()); 
            GlBuffer.this.unmap();
          }
        });
  }
  
  private void unmap() {
    this.mappingRefCount--;
    if (this.mappingRefCount == 0) {
      this.dsa.unmapBuffer(this.handle, usage());
      this.mappedBuffer = null;
    } 
  }
  
  protected void checkCanBeUsed() {
    if (this.canPersistentMap)
      return; 
    if (this.mappingRefCount != 0)
      throw new IllegalStateException("Attempt to use buffer while mapped without persistent mapping capability"); 
  }
}
