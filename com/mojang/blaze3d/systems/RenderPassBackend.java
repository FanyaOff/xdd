package com.mojang.blaze3d.systems;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Collection;
import java.util.function.Supplier;

public interface RenderPassBackend {
  void pushDebugGroup(Supplier<String> paramSupplier);
  
  void popDebugGroup();
  
  void setPipeline(RenderPipeline paramRenderPipeline);
  
  void bindTexture(String paramString, GpuTextureView paramGpuTextureView, GpuSampler paramGpuSampler);
  
  void setUniform(String paramString, GpuBuffer paramGpuBuffer);
  
  void setUniform(String paramString, GpuBufferSlice paramGpuBufferSlice);
  
  void enableScissor(int paramInt1, int paramInt2, int paramInt3, int paramInt4);
  
  void disableScissor();
  
  void setVertexBuffer(int paramInt, GpuBufferSlice paramGpuBufferSlice);
  
  void setIndexBuffer(GpuBuffer paramGpuBuffer, IndexType paramIndexType);
  
  void drawIndexed(int paramInt1, int paramInt2, int paramInt3, int paramInt4, int paramInt5);
  
  void drawIndexedIndirect(GpuBufferSlice paramGpuBufferSlice, int paramInt);
  
  <T> void drawMultipleIndexed(Collection<RenderPass.Draw<T>> paramCollection, GpuBuffer paramGpuBuffer, IndexType paramIndexType, Collection<String> paramCollection1, T paramT);
  
  void draw(int paramInt1, int paramInt2, int paramInt3, int paramInt4);
  
  void drawIndirect(GpuBufferSlice paramGpuBufferSlice, int paramInt);
  
  void writeTimestamp(GpuQueryPool paramGpuQueryPool, int paramInt);
}
