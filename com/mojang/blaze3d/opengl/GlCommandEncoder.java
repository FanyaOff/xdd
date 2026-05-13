package com.mojang.blaze3d.opengl;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.GpuFence;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoderBackend;
import com.mojang.blaze3d.systems.GpuQueryPool;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderPassBackend;
import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.logging.LogUtils;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.BiConsumer;
import org.joml.Vector4fc;
import org.lwjgl.opengl.ARBBaseInstance;
import org.lwjgl.opengl.ARBDrawIndirect;
import org.lwjgl.opengl.ARBMultiDrawIndirect;
import org.lwjgl.opengl.GL33C;
import org.slf4j.Logger;

class GlCommandEncoder implements CommandEncoderBackend {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final GlDevice device;
  
  private final int readFbo;
  
  private final int drawFbo;
  
  private RenderPipeline lastPipeline;
  
  private GlProgram lastProgram;
  
  private VertexArrayCache.VertexArray lastVertexArray;
  
  private final List<FrameBufferAttachment> renderPassColorTextures = new ArrayList<>();
  
  protected GlCommandEncoder(GlDevice device) {
    this.device = device;
    this.readFbo = device.directStateAccess().createFrameBufferObject();
    this.drawFbo = device.directStateAccess().createFrameBufferObject();
  }
  
  public void submit() {}
  
  public RenderPassBackend createRenderPass(RenderPassDescriptor descriptor) {
    this.device.debugLabels().pushDebugGroup(descriptor.label());
    List<RenderPassDescriptor.Attachment<Optional<Vector4fc>>> colorAttachments = descriptor.colorAttachments();
    this.renderPassColorTextures.clear();
    for (RenderPassDescriptor.Attachment<Optional<Vector4fc>> colorAttachment : colorAttachments)
      this.renderPassColorTextures.add((colorAttachment != null) ? (GlTextureView)colorAttachment.textureView() : null); 
    RenderPassDescriptor.Attachment<OptionalDouble> depthAttachment = descriptor.depthAttachment();
    int fbo = this.device.frameBufferCache().getFbo(this.device.directStateAccess(), this.renderPassColorTextures, (depthAttachment == null) ? null : (GlTextureView)depthAttachment.textureView());
    GlStateManager._glBindFramebuffer(36160, fbo);
    int clearMask = 0;
    boolean needsScissor = false;
    for (int i = 0; i < colorAttachments.size(); i++) {
      RenderPassDescriptor.Attachment<Optional<Vector4fc>> attachment = colorAttachments.get(i);
      if (attachment != null) {
        Optional<Vector4fc> clearValue = attachment.clearValue();
        if (clearValue.isPresent()) {
          GlStateManager._colorMask(i, 15);
          GlStateManager._clearBuffer(i, clearValue.get());
        } 
        clearMask |= 0x4000;
        needsScissor |= (descriptor.renderArea != null && !descriptor.renderArea.fillsTexture(attachment.textureView())) ? true : false;
      } 
    } 
    if (depthAttachment != null) {
      OptionalDouble clearValue = depthAttachment.clearValue();
      if (clearValue.isPresent())
        GlStateManager._depthMask(true); 
      clearMask |= 0x100;
    } 
    if (clearMask != 0)
      if (needsScissor) {
        GlStateManager._enableScissorTest();
        GlStateManager._scissorBox(descriptor.renderArea.x(), descriptor.renderArea.y(), descriptor.renderArea.width(), descriptor.renderArea.height());
      } else {
        GlStateManager._disableScissorTest();
      }  
    int width = 0;
    int height = 0;
    if (!colorAttachments.isEmpty()) {
      for (RenderPassDescriptor.Attachment<Optional<Vector4fc>> colorAttachment : colorAttachments) {
        if (colorAttachment == null)
          continue; 
        GpuTextureView colorTexture = colorAttachment.textureView();
        width = colorTexture.getWidth(0);
        height = colorTexture.getHeight(0);
      } 
    } else if (depthAttachment != null) {
      width = depthAttachment.textureView().getWidth(0);
      height = depthAttachment.textureView().getHeight(0);
    } 
    GlStateManager._viewport(0, 0, width, height);
    this.lastPipeline = null;
    ScissorState scissorState = new ScissorState();
    if (needsScissor)
      scissorState.enable(descriptor.renderArea.x(), descriptor.renderArea.y(), descriptor.renderArea.width(), descriptor.renderArea.height()); 
    return new GlRenderPass(this, this.device, (depthAttachment != null), this.renderPassColorTextures.size(), scissorState);
  }
  
  public void clearColorTexture(GpuTexture colorTexture, Vector4fc clearColor) {
    this.device.directStateAccess().bindFrameBufferTextures(this.drawFbo, ((GlTexture)colorTexture).id, 0, 0, 36160);
    GL33C.glClearColor(clearColor.x(), clearColor.y(), clearColor.z(), clearColor.w());
    GlStateManager._disableScissorTest();
    GlStateManager._colorMask(15);
    GlStateManager._clear(16384);
    GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, 0, 0);
    GlStateManager._glBindFramebuffer(36160, 0);
  }
  
  public void clearColorAndDepthTextures(GpuTexture colorTexture, Vector4fc clearColor, GpuTexture depthTexture, double clearDepth) {
    int fbo = this.device.frameBufferCache().getFbo(this.device.directStateAccess(), Collections.singletonList((GlTexture)colorTexture), (GlTexture)depthTexture);
    GlStateManager._glBindFramebuffer(36160, fbo);
    GlStateManager._disableScissorTest();
    GL33C.glClearDepth(clearDepth);
    GL33C.glClearColor(clearColor.x(), clearColor.y(), clearColor.z(), clearColor.w());
    GlStateManager._depthMask(true);
    GlStateManager._colorMask(15);
    GlStateManager._clear(16640);
    GlStateManager._glBindFramebuffer(36160, 0);
  }
  
  public void clearColorAndDepthTextures(GpuTexture colorTexture, Vector4fc clearColor, GpuTexture depthTexture, double clearDepth, int regionX, int regionY, int regionWidth, int regionHeight) {
    int fbo = this.device.frameBufferCache().getFbo(this.device.directStateAccess(), Collections.singletonList((GlTexture)colorTexture), (GlTexture)depthTexture);
    GlStateManager._glBindFramebuffer(36160, fbo);
    GlStateManager._scissorBox(regionX, regionY, regionWidth, regionHeight);
    GlStateManager._enableScissorTest();
    GL33C.glClearDepth(clearDepth);
    GL33C.glClearColor(clearColor.x(), clearColor.y(), clearColor.z(), clearColor.w());
    GlStateManager._depthMask(true);
    GlStateManager._colorMask(15);
    GlStateManager._clear(16640);
    GlStateManager._glBindFramebuffer(36160, 0);
  }
  
  public void clearDepthTexture(GpuTexture depthTexture, double clearDepth) {
    this.device.directStateAccess().bindFrameBufferTextures(this.drawFbo, 0, ((GlTexture)depthTexture).id, 0, 36160);
    GL33C.glDrawBuffer(0);
    GL33C.glClearDepth(clearDepth);
    GlStateManager._depthMask(true);
    GlStateManager._disableScissorTest();
    GlStateManager._clear(256);
    GL33C.glDrawBuffer(36064);
    GlStateManager._glFramebufferTexture2D(36160, 36096, 3553, 0, 0);
    GlStateManager._glBindFramebuffer(36160, 0);
  }
  
  public void writeToBuffer(GpuBufferSlice slice, ByteBuffer data) {
    GlBuffer buffer = (GlBuffer)slice.buffer();
    buffer.checkCanBeUsed();
    this.device.directStateAccess().bufferSubData(buffer.handle, slice.offset(), data, buffer.usage());
  }
  
  public void copyToBuffer(GpuBufferSlice source, GpuBufferSlice target) {
    GlBuffer sourceBuffer = (GlBuffer)source.buffer();
    GlBuffer targetBuffer = (GlBuffer)target.buffer();
    sourceBuffer.checkCanBeUsed();
    targetBuffer.checkCanBeUsed();
    this.device.directStateAccess().copyBufferSubData(sourceBuffer.handle, targetBuffer.handle, source.offset(), target.offset(), source.length());
  }
  
  public void writeToTexture(GpuTexture destination, NativeImage source, int mipLevel, int depthOrLayer, int destX, int destY, int width, int height, int sourceX, int sourceY) {
    int target;
    if ((destination.usage() & 0x10) != 0) {
      target = GlConst.CUBEMAP_TARGETS[depthOrLayer % 6];
      GL33C.glBindTexture(34067, ((GlTexture)destination).id);
    } else {
      target = 3553;
      GlStateManager._bindTexture(((GlTexture)destination).id);
    } 
    GlStateManager._pixelStore(3314, source.getWidth());
    GlStateManager._pixelStore(3316, sourceX);
    GlStateManager._pixelStore(3315, sourceY);
    GlStateManager._pixelStore(3317, source.format().components());
    GlStateManager._texSubImage2D(target, mipLevel, destX, destY, width, height, GlConst.toGl(source.format()), 5121, source.getPointer());
  }
  
  public void writeToTexture(GpuTexture destination, ByteBuffer source, NativeImage.Format format, int mipLevel, int depthOrLayer, int destX, int destY, int width, int height) {
    int target;
    if ((destination.usage() & 0x10) != 0) {
      target = GlConst.CUBEMAP_TARGETS[depthOrLayer % 6];
      GL33C.glBindTexture(34067, ((GlTexture)destination).id);
    } else {
      target = 3553;
      GlStateManager._bindTexture(((GlTexture)destination).id);
    } 
    GlStateManager._pixelStore(3314, width);
    GlStateManager._pixelStore(3316, 0);
    GlStateManager._pixelStore(3315, 0);
    GlStateManager._pixelStore(3317, format.components());
    GlStateManager._texSubImage2D(target, mipLevel, destX, destY, width, height, GlConst.toGl(format), 5121, source);
  }
  
  public void copyTextureToBuffer(GpuTexture source, GpuBuffer destination, long offset, Runnable callback, int mipLevel) {
    copyTextureToBuffer(source, destination, offset, callback, mipLevel, 0, 0, source.getWidth(mipLevel), source.getHeight(mipLevel));
  }
  
  public void copyTextureToBuffer(GpuTexture source, GpuBuffer destination, long offset, Runnable callback, int mipLevel, int x, int y, int width, int height) {
    ((GlBuffer)destination).checkCanBeUsed();
    GlStateManager.clearGlErrors();
    this.device.directStateAccess().bindFrameBufferTextures(this.readFbo, ((GlTexture)source).glId(), 0, mipLevel, 36008);
    GlStateManager._glBindBuffer(35051, ((GlBuffer)destination).handle);
    GlStateManager._pixelStore(3330, width);
    GlStateManager._readPixels(x, y, width, height, GlConst.toGlExternalId(source.getFormat()), GlConst.toGlType(source.getFormat()), offset);
    RenderSystem.queueFencedTask(callback);
    GlStateManager._glFramebufferTexture2D(36008, 36064, 3553, 0, mipLevel);
    GlStateManager._glBindFramebuffer(36008, 0);
    GlStateManager._glBindBuffer(35051, 0);
    int error = GlStateManager._getError();
    if (error != 0)
      throw new IllegalStateException("Couldn't perform copyTobuffer for texture " + source.getLabel() + ": GL error " + error); 
  }
  
  public void copyTextureToTexture(GpuTexture source, GpuTexture destination, int mipLevel, int destX, int destY, int sourceX, int sourceY, int width, int height) {
    GlStateManager.clearGlErrors();
    GlStateManager._disableScissorTest();
    boolean isDepth = source.getFormat().hasDepthAspect();
    int sourceId = ((GlTexture)source).glId();
    int destId = ((GlTexture)destination).glId();
    this.device.directStateAccess().bindFrameBufferTextures(this.readFbo, isDepth ? 0 : sourceId, isDepth ? sourceId : 0, 0, 0);
    this.device.directStateAccess().bindFrameBufferTextures(this.drawFbo, isDepth ? 0 : destId, isDepth ? destId : 0, 0, 0);
    this.device.directStateAccess().blitFrameBuffers(this.readFbo, this.drawFbo, sourceX, sourceY, width, height, destX, destY, width, height, isDepth ? 256 : 16384, 9728);
    int error = GlStateManager._getError();
    if (error != 0)
      throw new IllegalStateException("Couldn't perform copyToTexture for texture " + source.getLabel() + " to " + destination.getLabel() + ": GL error " + error); 
  }
  
  public void presentTexture(GpuTextureView textureView) {
    GlStateManager._disableScissorTest();
    GlStateManager._viewport(0, 0, textureView.getWidth(0), textureView.getHeight(0));
    GlStateManager._depthMask(true);
    GlStateManager._colorMask(15);
    this.device.directStateAccess().bindFrameBufferTextures(this.drawFbo, ((GlTexture)textureView.texture()).glId(), 0, 0, 0);
    this.device.directStateAccess().blitFrameBuffers(this.drawFbo, 0, 0, 0, textureView.getWidth(0), textureView.getHeight(0), 0, 0, textureView.getWidth(0), textureView.getHeight(0), 16384, 9728);
  }
  
  public GpuFence createFence() {
    return new GlFence();
  }
  
  protected <T> void executeDrawMultiple(GlRenderPass renderPass, Collection<RenderPass.Draw<T>> draws, GpuBuffer defaultIndexBuffer, IndexType defaultIndexType, Collection<String> dynamicUniforms, T uniformArgument) {
    if (!trySetup(renderPass, dynamicUniforms))
      return; 
    if (defaultIndexType == null)
      defaultIndexType = IndexType.SHORT; 
    for (RenderPass.Draw<T> draw : draws) {
      IndexType indexType = (draw.indexType() == null) ? defaultIndexType : draw.indexType();
      renderPass.setIndexBuffer((draw.indexBuffer() == null) ? defaultIndexBuffer : draw.indexBuffer(), indexType);
      renderPass.setVertexBuffer(draw.slot(), draw.vertexBuffer().slice());
      if (GlRenderPass.VALIDATION) {
        if (renderPass.indexBuffer == null)
          throw new IllegalStateException("Missing index buffer"); 
        ((GlBuffer)renderPass.indexBuffer).checkCanBeUsed();
        if (renderPass.indexBuffer.isClosed())
          throw new IllegalStateException("Index buffer has been closed!"); 
        if (draw.slot() < 0 || draw.slot() > 16)
          throw new IllegalStateException("Vertex buffer slot must be between 0 and 16"); 
        if (renderPass.vertexBuffers[draw.slot()] != null)
          ((GlBuffer)renderPass.vertexBuffers[draw.slot()].buffer()).checkCanBeUsed(); 
        if (renderPass.vertexBuffers[draw.slot()] == null)
          throw new IllegalStateException("Missing vertex buffer at slot " + draw.slot()); 
        if (renderPass.vertexBuffers[draw.slot()].buffer().isClosed())
          throw new IllegalStateException("Vertex buffer at slot " + draw.slot() + " has been closed!"); 
      } 
      BiConsumer<T, RenderPass.UniformUploader> uniformUploaderConsumer = draw.uniformUploaderConsumer();
      if (uniformUploaderConsumer != null)
        uniformUploaderConsumer.accept(uniformArgument, (name, buffer) -> {
              ((GlBuffer)buffer.buffer()).checkCanBeUsed();
              Uniform patt1$temp = renderPass.pipeline.program().getUniform(name);
              if (patt1$temp instanceof Uniform.Ubo) {
                Uniform.Ubo $b$0 = (Uniform.Ubo)patt1$temp;
                try {
                  int patt2$temp = $b$0.blockBinding(), tmp0$ = patt2$temp;
                  if (true) {
                    int blockBinding = patt2$temp;
                    GL33C.glBindBufferRange(35345, blockBinding, ((GlBuffer)buffer.buffer()).handle, buffer.offset(), buffer.length());
                  } 
                } catch (Throwable e) {
                  throw new MatchException(e.toString(), e);
                } 
              } 
            }); 
      if (renderPass.vertexBufferDirty) {
        this.lastVertexArray = this.device.vertexArrayCache().bindVertexArray(renderPass.pipeline.info().getVertexFormatBindings(), renderPass.vertexBuffers, null);
        renderPass.vertexBufferDirty = false;
      } 
      drawFromBuffers(renderPass, draw.baseVertex(), draw.firstIndex(), draw.indexCount(), indexType, renderPass.pipeline, 1, 0);
    } 
  }
  
  private void validateDraw(GlRenderPass renderPass, IndexType indexType) {
    if (GlRenderPass.VALIDATION) {
      if (indexType != null) {
        if (renderPass.indexBuffer == null)
          throw new IllegalStateException("Missing index buffer"); 
        ((GlBuffer)renderPass.indexBuffer).checkCanBeUsed();
        if (renderPass.indexBuffer.isClosed())
          throw new IllegalStateException("Index buffer has been closed!"); 
        if ((renderPass.indexBuffer.usage() & 0x40) == 0)
          throw new IllegalStateException("Index buffer must have GpuBuffer.USAGE_INDEX!"); 
      } 
      GlRenderPipeline pipeline = renderPass.pipeline;
      for (int i = 0; i < 16; i++) {
        if (renderPass.vertexBuffers[i] == null && pipeline != null && pipeline.info().getVertexFormatBindings()[i] != null)
          throw new IllegalStateException("Vertex format contains elements but vertex buffer at slot " + i + " is null"); 
        if (renderPass.vertexBuffers[i] != null)
          ((GlBuffer)renderPass.vertexBuffers[i].buffer()).checkCanBeUsed(); 
      } 
    } 
  }
  
  protected void executeDraw(GlRenderPass renderPass, int baseVertex, int firstIndex, int drawCount, IndexType indexType, int instanceCount, int firstInstance) {
    if (!trySetup(renderPass, Collections.emptyList()))
      return; 
    validateDraw(renderPass, indexType);
    this.lastVertexArray = this.device.vertexArrayCache().bindVertexArray(renderPass.pipeline.info().getVertexFormatBindings(), renderPass.vertexBuffers, renderPass.vertexBufferDirty ? null : this.lastVertexArray);
    renderPass.vertexBufferDirty = false;
    drawFromBuffers(renderPass, baseVertex, firstIndex, drawCount, indexType, renderPass.pipeline, instanceCount, firstInstance);
  }
  
  protected void executeDrawIndirect(GlRenderPass renderPass, IndexType indexType, GlBuffer commands, long offset, int drawCount) {
    if (!trySetup(renderPass, Collections.emptyList()))
      return; 
    validateDraw(renderPass, indexType);
    this.lastVertexArray = this.device.vertexArrayCache().bindVertexArray(renderPass.pipeline.info().getVertexFormatBindings(), renderPass.vertexBuffers, renderPass.vertexBufferDirty ? null : this.lastVertexArray);
    renderPass.vertexBufferDirty = false;
    GlStateManager._glBindBuffer(36671, commands.handle);
    if (indexType == null) {
      if (drawCount > 1) {
        ARBMultiDrawIndirect.glMultiDrawArraysIndirect(GlConst.toGl(renderPass.pipeline.info().getPrimitiveTopology()), offset, drawCount, 0);
      } else {
        ARBDrawIndirect.glDrawArraysIndirect(GlConst.toGl(renderPass.pipeline.info().getPrimitiveTopology()), offset);
      } 
    } else {
      GlStateManager._glBindBuffer(34963, ((GlBuffer)renderPass.indexBuffer).handle);
      if (drawCount > 1) {
        ARBMultiDrawIndirect.glMultiDrawElementsIndirect(GlConst.toGl(renderPass.pipeline.info().getPrimitiveTopology()), GlConst.toGl(indexType), offset, drawCount, 0);
      } else {
        ARBDrawIndirect.glDrawElementsIndirect(GlConst.toGl(renderPass.pipeline.info().getPrimitiveTopology()), GlConst.toGl(indexType), offset);
      } 
    } 
  }
  
  private void drawFromBuffers(GlRenderPass renderPass, int baseVertex, int firstIndex, int drawCount, IndexType indexType, GlRenderPipeline pipeline, int instanceCount, int firstInstance) {
    if (indexType != null) {
      GlStateManager._glBindBuffer(34963, ((GlBuffer)renderPass.indexBuffer).handle);
      if (firstInstance > 0) {
        ARBBaseInstance.glDrawElementsInstancedBaseVertexBaseInstance(GlConst.toGl(pipeline.info().getPrimitiveTopology()), drawCount, GlConst.toGl(indexType), (long)firstIndex * (long)indexType.bytes, instanceCount, baseVertex, firstInstance);
      } else {
        GL33C.glDrawElementsInstancedBaseVertex(GlConst.toGl(pipeline.info().getPrimitiveTopology()), drawCount, GlConst.toGl(indexType), (long)firstIndex * (long)indexType.bytes, instanceCount, baseVertex);
      } 
    } else if (firstInstance > 0) {
      ARBBaseInstance.glDrawArraysInstancedBaseInstance(GlConst.toGl(pipeline.info().getPrimitiveTopology()), baseVertex, drawCount, instanceCount, firstInstance);
    } else {
      GL33C.glDrawArraysInstanced(GlConst.toGl(pipeline.info().getPrimitiveTopology()), baseVertex, drawCount, instanceCount);
    } 
  }
  
  private boolean trySetup(GlRenderPass renderPass, Collection<String> dynamicUniforms) {
    assert false : "Decompilation failed at line #429 -> offsets [0]";
    assert false : "Decompilation failed at line #431 -> offsets [6]";
    assert false : "Decompilation failed at line #432 -> offsets [13]";
    assert false : "Decompilation failed at line #435 -> offsets [24]";
    assert false : "Decompilation failed at line #436 -> offsets [37]";
    assert false : "Decompilation failed at line #439 -> offsets [48]";
    assert false : "Decompilation failed at line #440 -> offsets [87]";
    assert false : "Decompilation failed at line #441 -> offsets [104]";
    assert false : "Decompilation failed at line #443 -> offsets [118]";
    assert false : "Decompilation failed at line #445 -> offsets [121]";
    assert false : "Decompilation failed at line #446 -> offsets [126]";
    assert false : "Decompilation failed at line #448 -> offsets [152]";
    assert false : "Decompilation failed at line #450 -> offsets [163]";
    assert false : "Decompilation failed at line #451 -> offsets [174]";
    assert false : "Decompilation failed at line #452 -> offsets [185]";
    assert false : "Decompilation failed at line #454 -> offsets [203]";
    assert false : "Decompilation failed at line #455 -> offsets [218]";
    assert false : "Decompilation failed at line #458 -> offsets [236]";
    assert false : "Decompilation failed at line #459 -> offsets [247]";
    assert false : "Decompilation failed at line #460 -> offsets [274]";
    assert false : "Decompilation failed at line #462 -> offsets [285]";
    assert false : "Decompilation failed at line #463 -> offsets [300]";
    assert false : "Decompilation failed at line #465 -> offsets [318]";
    assert false : "Decompilation failed at line #466 -> offsets [326]";
    assert false : "Decompilation failed at line #469 -> offsets [344]";
    assert false : "Decompilation failed at line #471 -> offsets [347]";
    assert false : "Decompilation failed at line #472 -> offsets [388]";
    assert false : "Decompilation failed at line #473 -> offsets [401]";
    assert false : "Decompilation failed at line #474 -> offsets [413]";
    assert false : "Decompilation failed at line #475 -> offsets [427]";
    assert false : "Decompilation failed at line #476 -> offsets [432]";
    assert false : "Decompilation failed at line #478 -> offsets [447]";
    assert false : "Decompilation failed at line #479 -> offsets [454]";
    assert false : "Decompilation failed at line #480 -> offsets [462]";
    assert false : "Decompilation failed at line #481 -> offsets [485]";
    assert false : "Decompilation failed at line #482 -> offsets [498]";
    assert false : "Decompilation failed at line #484 -> offsets [521]";
    assert false : "Decompilation failed at line #485 -> offsets [532]";
    assert false : "Decompilation failed at line #489 -> offsets [555]";
    assert false : "Decompilation failed at line #491 -> offsets [558]";
    assert false : "Decompilation failed at line #492 -> offsets [578]";
    assert false : "Decompilation failed at line #494 -> offsets [602]";
    assert false : "Decompilation failed at line #495 -> offsets [622]";
    assert false : "Decompilation failed at line #501 -> offsets [624]";
    assert false : "Decompilation failed at line #502 -> offsets [632]";
    assert false : "Decompilation failed at line #504 -> offsets [641]";
    assert false : "Decompilation failed at line #506 -> offsets [646]";
    assert false : "Decompilation failed at line #507 -> offsets [662]";
    assert false : "Decompilation failed at line #508 -> offsets [667]";
    assert false : "Decompilation failed at line #509 -> offsets [675]";
    assert false : "Decompilation failed at line #512 -> offsets [681]";
    assert false : "Decompilation failed at line #513 -> offsets [720]";
    assert false : "Decompilation failed at line #514 -> offsets [732]";
    assert false : "Decompilation failed at line #516 -> offsets [745]";
    assert false : "Decompilation failed at line #517 -> offsets [810]";
    assert false : "Decompilation failed at line #518 -> offsets [845]";
    assert false : "Decompilation failed at line #519 -> offsets [850]";
    assert false : "Decompilation failed at line #521 -> offsets [853]";
    assert false : "Decompilation failed at line #522 -> offsets [867]";
    assert false : "Decompilation failed at line #523 -> offsets [896]";
    assert false : "Decompilation failed at line #524 -> offsets [899, 925, 944, 955, 977]";
    assert false : "Decompilation failed at line #525 -> offsets [913, 932, 951, 962]";
    assert false : "Decompilation failed at line #527 -> offsets [983]";
    assert false : "Decompilation failed at line #528 -> offsets [993]";
    assert false : "Decompilation failed at line #530 -> offsets [1000]";
    assert false : "Decompilation failed at line #531 -> offsets [1009]";
    assert false : "Decompilation failed at line #532 -> offsets [1017]";
    assert false : "Decompilation failed at line #533 -> offsets [1022]";
    assert false : "Decompilation failed at line #534 -> offsets [1036]";
    assert false : "Decompilation failed at line #535 -> offsets [1058]";
    assert false : "Decompilation failed at line #537 -> offsets [1061, 1360]";
    assert false : "Decompilation failed at line #538 -> offsets [1115]";
    assert false : "Decompilation failed at line #539 -> offsets [1129]";
    assert false : "Decompilation failed at line #540 -> offsets [1134]";
    assert false : "Decompilation failed at line #543 -> offsets [1137]";
    assert false : "Decompilation failed at line #544 -> offsets [1144]";
    assert false : "Decompilation failed at line #545 -> offsets [1154]";
    assert false : "Decompilation failed at line #547 -> offsets [1161]";
    assert false : "Decompilation failed at line #548 -> offsets [1170]";
    assert false : "Decompilation failed at line #550 -> offsets [1177]";
    assert false : "Decompilation failed at line #551 -> offsets [1188]";
    assert false : "Decompilation failed at line #552 -> offsets [1193]";
    assert false : "Decompilation failed at line #554 -> offsets [1207]";
    assert false : "Decompilation failed at line #555 -> offsets [1212]";
    assert false : "Decompilation failed at line #557 -> offsets [1220]";
    assert false : "Decompilation failed at line #558 -> offsets [1233]";
    assert false : "Decompilation failed at line #559 -> offsets [1246]";
    assert false : "Decompilation failed at line #560 -> offsets [1267]";
    assert false : "Decompilation failed at line #562 -> offsets [1270]";
    assert false : "Decompilation failed at line #563 -> offsets [1273]";
    assert false : "Decompilation failed at line #565 -> offsets [1282]";
    assert false : "Decompilation failed at line #566 -> offsets [1290, 1312]";
    assert false : "Decompilation failed at line #567 -> offsets [1302]";
    assert false : "Decompilation failed at line #569 -> offsets [1318]";
    assert false : "Decompilation failed at line #571 -> offsets [1323]";
    assert false : "Decompilation failed at line #572 -> offsets [1330]";
    assert false : "Decompilation failed at line #573 -> offsets [1333]";
    assert false : "Decompilation failed at line #575 -> offsets [1355]";
    assert false : "Decompilation failed at line #577 -> offsets [1358]";
  }
  
  private void applyPipelineState(RenderPipeline pipeline) {
    if (this.lastPipeline == pipeline)
      return; 
    this.lastPipeline = pipeline;
    DepthStencilState depthStencilState = pipeline.getDepthStencilState();
    if (depthStencilState != null) {
      GlStateManager._enableDepthTest();
      GlStateManager._depthFunc(GlConst.toGl(depthStencilState.depthTest()));
      GlStateManager._depthMask(depthStencilState.writeDepth());
      if (depthStencilState.depthBiasConstant() != 0.0F || depthStencilState.depthBiasScaleFactor() != 0.0F) {
        GlStateManager._polygonOffset(depthStencilState.depthBiasScaleFactor(), depthStencilState.depthBiasConstant());
        GlStateManager._enablePolygonOffset();
      } else {
        GlStateManager._disablePolygonOffset();
      } 
    } else {
      GlStateManager._disableDepthTest();
      GlStateManager._depthMask(false);
      GlStateManager._disablePolygonOffset();
    } 
    if (pipeline.isCull()) {
      GlStateManager._enableCull();
    } else {
      GlStateManager._disableCull();
    } 
    ColorTargetState[] colorTargetStates = pipeline.getColorTargetStates();
    for (int j = 0; j < colorTargetStates.length; j++) {
      ColorTargetState state = colorTargetStates[j];
      if (state != null)
        if (state.blendFunction().isPresent()) {
          GlStateManager._enableBlend(j);
          BlendFunction blendFunction = state.blendFunction().get();
          GlStateManager._blendFuncSeparate(GlConst.toGl(blendFunction.color().sourceFactor()), GlConst.toGl(blendFunction.color().destFactor()), GlConst.toGl(blendFunction.alpha().sourceFactor()), GlConst.toGl(blendFunction.alpha().destFactor()));
          GlStateManager._blendEquationSeparate(GlConst.toGl(blendFunction.color().op()), GlConst.toGl(blendFunction.alpha().op()));
        } else {
          GlStateManager._disableBlend(j);
        }  
    } 
    GlStateManager._polygonMode(1032, GlConst.toGl(pipeline.getPolygonMode()));
    for (int i = 0; i < colorTargetStates.length; i++) {
      ColorTargetState state = colorTargetStates[i];
      if (state != null)
        GlStateManager._colorMask(i, state.writeMask()); 
    } 
  }
  
  public void submitRenderPass() {
    GlStateManager._glBindFramebuffer(36160, 0);
    this.device.debugLabels().popDebugGroup();
  }
  
  public void writeTimestamp(GpuQueryPool pool, int index) {
    ((GlQueryPool)pool).writeTimestamp(index);
  }
}
