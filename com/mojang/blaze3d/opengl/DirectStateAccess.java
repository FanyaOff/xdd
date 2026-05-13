package com.mojang.blaze3d.opengl;

import java.nio.ByteBuffer;
import java.util.Set;
import org.lwjgl.opengl.ARBBufferStorage;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;

public abstract class DirectStateAccess {
  public static DirectStateAccess create(GLCapabilities capabilities, Set<String> enabledExtensions, GlHeuristics heuristics) {
    if (capabilities.GL_ARB_direct_state_access && GlDevice.USE_GL_ARB_direct_state_access && !heuristics.isGlOnDx12()) {
      enabledExtensions.add("GL_ARB_direct_state_access");
      return new Core();
    } 
    return new Emulated();
  }
  
  public abstract int createBuffer();
  
  public abstract void bufferData(int paramInt1, long paramLong, int paramInt2);
  
  public abstract void bufferData(int paramInt1, ByteBuffer paramByteBuffer, int paramInt2);
  
  public abstract void bufferSubData(int paramInt1, long paramLong, ByteBuffer paramByteBuffer, int paramInt2);
  
  public abstract void bufferStorage(int paramInt1, long paramLong, int paramInt2);
  
  public abstract void bufferStorage(int paramInt1, ByteBuffer paramByteBuffer, int paramInt2);
  
  public abstract ByteBuffer mapBufferRange(int paramInt1, long paramLong1, long paramLong2, int paramInt2, int paramInt3);
  
  public abstract void unmapBuffer(int paramInt1, int paramInt2);
  
  public abstract int createFrameBufferObject();
  
  public abstract void bindFrameBufferTextures(int paramInt1, int[] paramArrayOfint1, int[] paramArrayOfint2, int paramInt2, int paramInt3, int paramInt4);
  
  public void bindFrameBufferTextures(int fbo, int color, int depth, int mipLevel, int bindSlot) {
    bindFrameBufferTextures(fbo, new int[] { color }, new int[] { mipLevel }, depth, mipLevel, bindSlot);
  }
  
  public abstract void blitFrameBuffers(int paramInt1, int paramInt2, int paramInt3, int paramInt4, int paramInt5, int paramInt6, int paramInt7, int paramInt8, int paramInt9, int paramInt10, int paramInt11, int paramInt12);
  
  public abstract void flushMappedBufferRange(int paramInt1, long paramLong1, long paramLong2, int paramInt2);
  
  public abstract void copyBufferSubData(int paramInt1, int paramInt2, long paramLong1, long paramLong2, long paramLong3);
  
  private static class Core extends DirectStateAccess {
    public int createBuffer() {
      GlStateManager.incrementTrackedBuffers();
      return ARBDirectStateAccess.glCreateBuffers();
    }
    
    public void bufferData(int buffer, long size, int usage) {
      ARBDirectStateAccess.glNamedBufferData(buffer, size, GlConst.bufferUsageToGlEnum(usage));
    }
    
    public void bufferData(int buffer, ByteBuffer data, int usage) {
      ARBDirectStateAccess.glNamedBufferData(buffer, data, GlConst.bufferUsageToGlEnum(usage));
    }
    
    public void bufferSubData(int buffer, long offset, ByteBuffer data, int usage) {
      ARBDirectStateAccess.glNamedBufferSubData(buffer, offset, data);
    }
    
    public void bufferStorage(int buffer, long size, int usage) {
      ARBDirectStateAccess.glNamedBufferStorage(buffer, size, GlConst.bufferUsageToGlFlag(usage));
    }
    
    public void bufferStorage(int buffer, ByteBuffer data, int usage) {
      ARBDirectStateAccess.glNamedBufferStorage(buffer, data, GlConst.bufferUsageToGlFlag(usage));
    }
    
    public ByteBuffer mapBufferRange(int buffer, long offset, long length, int flags, int usage) {
      return ARBDirectStateAccess.glMapNamedBufferRange(buffer, offset, length, flags);
    }
    
    public void unmapBuffer(int buffer, int usage) {
      ARBDirectStateAccess.glUnmapNamedBuffer(buffer);
    }
    
    public int createFrameBufferObject() {
      return ARBDirectStateAccess.glCreateFramebuffers();
    }
    
    public void bindFrameBufferTextures(int fbo, int[] color, int[] colorMipLevels, int depth, int depthMipLevel, int bindSlot) {
      for (int i = 0; i < color.length; i++)
        ARBDirectStateAccess.glNamedFramebufferTexture(fbo, 36064 + i, color[i], colorMipLevels[i]); 
      ARBDirectStateAccess.glNamedFramebufferTexture(fbo, 36096, depth, depthMipLevel);
      if (bindSlot != 0)
        GlStateManager._glBindFramebuffer(bindSlot, fbo); 
    }
    
    public void blitFrameBuffers(int source, int dest, int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
      ARBDirectStateAccess.glBlitNamedFramebuffer(source, dest, srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }
    
    public void flushMappedBufferRange(int handle, long offset, long length, int usage) {
      ARBDirectStateAccess.glFlushMappedNamedBufferRange(handle, offset, length);
    }
    
    public void copyBufferSubData(int source, int target, long sourceOffset, long targetOffset, long length) {
      ARBDirectStateAccess.glCopyNamedBufferSubData(source, target, sourceOffset, targetOffset, length);
    }
  }
  
  private static class Emulated extends DirectStateAccess {
    private static int selectBufferBindTarget(int usage) {
      if ((usage & 0x20) != 0)
        return 34962; 
      if ((usage & 0x40) != 0)
        return 34963; 
      if ((usage & 0x80) != 0)
        return 35345; 
      return 36663;
    }
    
    public int createBuffer() {
      return GlStateManager._glGenBuffers();
    }
    
    public void bufferData(int buffer, long size, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      GlStateManager._glBufferData(target, size, GlConst.bufferUsageToGlEnum(usage));
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public void bufferData(int buffer, ByteBuffer data, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      GlStateManager._glBufferData(target, data, GlConst.bufferUsageToGlEnum(usage));
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public void bufferSubData(int buffer, long offset, ByteBuffer data, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      GlStateManager._glBufferSubData(target, offset, data);
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public void bufferStorage(int buffer, long size, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      ARBBufferStorage.glBufferStorage(target, size, GlConst.bufferUsageToGlFlag(usage));
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public void bufferStorage(int buffer, ByteBuffer data, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      ARBBufferStorage.glBufferStorage(target, data, GlConst.bufferUsageToGlFlag(usage));
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public ByteBuffer mapBufferRange(int buffer, long offset, long length, int access, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      ByteBuffer byteBuffer = GlStateManager._glMapBufferRange(target, offset, length, access);
      GlStateManager._glBindBuffer(target, 0);
      return byteBuffer;
    }
    
    public void unmapBuffer(int buffer, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      GlStateManager._glUnmapBuffer(target);
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public void flushMappedBufferRange(int buffer, long offset, long length, int usage) {
      int target = selectBufferBindTarget(usage);
      GlStateManager._glBindBuffer(target, buffer);
      GL33C.glFlushMappedBufferRange(target, offset, length);
      GlStateManager._glBindBuffer(target, 0);
    }
    
    public void copyBufferSubData(int source, int target, long sourceOffset, long targetOffset, long length) {
      GlStateManager._glBindBuffer(36662, source);
      GlStateManager._glBindBuffer(36663, target);
      GL33C.glCopyBufferSubData(36662, 36663, sourceOffset, targetOffset, length);
      GlStateManager._glBindBuffer(36662, 0);
      GlStateManager._glBindBuffer(36663, 0);
    }
    
    public int createFrameBufferObject() {
      return GlStateManager.glGenFramebuffers();
    }
    
    public void bindFrameBufferTextures(int fbo, int[] color, int[] colorMipLevels, int depth, int depthMipLevel, int bindSlot) {
      int tempBindSlot = (bindSlot == 0) ? 36009 : bindSlot;
      int oldFbo = GlStateManager.getFrameBuffer(tempBindSlot);
      GlStateManager._glBindFramebuffer(tempBindSlot, fbo);
      for (int i = 0; i < color.length; i++)
        GlStateManager._glFramebufferTexture2D(tempBindSlot, 36064 + i, 3553, color[i], colorMipLevels[i]); 
      GlStateManager._glFramebufferTexture2D(tempBindSlot, 36096, 3553, depth, depthMipLevel);
      if (bindSlot == 0)
        GlStateManager._glBindFramebuffer(tempBindSlot, oldFbo); 
    }
    
    public void blitFrameBuffers(int source, int dest, int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
      int oldRead = GlStateManager.getFrameBuffer(36008);
      int oldDraw = GlStateManager.getFrameBuffer(36009);
      GlStateManager._glBindFramebuffer(36008, source);
      GlStateManager._glBindFramebuffer(36009, dest);
      GlStateManager._glBlitFrameBuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
      GlStateManager._glBindFramebuffer(36008, oldRead);
      GlStateManager._glBindFramebuffer(36009, oldDraw);
    }
  }
}
