package com.mojang.blaze3d.opengl;

import com.mojang.blaze3d.systems.GpuQueryPool;
import java.util.OptionalLong;
import org.lwjgl.opengl.GL33C;

public class GlQueryPool implements GpuQueryPool {
  private final int[] handles;
  
  private boolean closed;
  
  public GlQueryPool(int size) {
    this.handles = new int[size];
    GL33C.glGenQueries(this.handles);
  }
  
  public int size() {
    return this.handles.length;
  }
  
  public OptionalLong getValue(int index) {
    int handle = this.handles[index];
    if (GL33C.glGetQueryObjecti(handle, 34919) == 0)
      return OptionalLong.empty(); 
    return OptionalLong.of(GL33C.glGetQueryObjectui64(handle, 34918));
  }
  
  public OptionalLong[] getValues(int index, int count) {
    if (index + count > this.handles.length)
      throw new IndexOutOfBoundsException("getValues would read out-of-bounds for an array of " + count + " starting at " + index + ", when total size is " + this.handles.length); 
    OptionalLong[] result = new OptionalLong[count];
    for (int i = 0; i < count; i++)
      result[i] = getValue(index + i); 
    return result;
  }
  
  protected void writeTimestamp(int index) {
    GL33C.glQueryCounter(this.handles[index], 36392);
  }
  
  public void close() {
    if (!this.closed) {
      this.closed = true;
      GL33C.glDeleteQueries(this.handles);
    } 
  }
}
