package com.mojang.blaze3d.opengl;

public interface FrameBufferAttachment {
  int glId();
  
  int fboMipLevel();
  
  void addAssociatedFbo(FrameBufferCache.CacheKey paramCacheKey);
  
  void removeAssociatedFbo(FrameBufferCache.CacheKey paramCacheKey);
}
