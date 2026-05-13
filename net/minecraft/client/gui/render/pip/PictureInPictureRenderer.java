package net.minecraft.client.gui.render.pip;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

public abstract class PictureInPictureRenderer<T extends PictureInPictureRenderState> implements AutoCloseable {
  private GpuTexture texture;
  
  private GpuTextureView textureView;
  
  private GpuTexture depthTexture;
  
  private GpuTextureView depthTextureView;
  
  private final Projection projection = new Projection();
  
  private final ProjectionMatrixBuffer projectionMatrixBuffer = new ProjectionMatrixBuffer("PIP - " + getClass().getSimpleName());
  
  private final SubmitNodeStorage submitNodeStorage = new SubmitNodeStorage();
  
  public void prepare(T renderState, GuiRenderState guiRenderState, FeatureRenderDispatcher featureRenderDispatcher, int guiScale) {
    int width = (renderState.x1() - renderState.x0()) * guiScale;
    int height = (renderState.y1() - renderState.y0()) * guiScale;
    boolean needsAResize = (this.texture == null || this.texture.getWidth(0) != width || this.texture.getHeight(0) != height);
    if (!needsAResize && textureIsReadyToBlit(renderState)) {
      blitTexture(renderState, guiRenderState);
      return;
    } 
    prepareTexturesAndProjection(needsAResize, width, height);
    RenderSystem.outputColorTextureOverride = this.textureView;
    RenderSystem.outputDepthTextureOverride = this.depthTextureView;
    PoseStack poseStack = new PoseStack();
    poseStack.translate((float)width / 2.0F, getTranslateY(height, guiScale), 0.0F);
    float scale = (float)guiScale * renderState.scale();
    poseStack.scale(scale, scale, -scale);
    renderToTexture(renderState, poseStack, this.submitNodeStorage);
    featureRenderDispatcher.renderAllFeatures(this.submitNodeStorage);
    RenderSystem.outputColorTextureOverride = null;
    RenderSystem.outputDepthTextureOverride = null;
    blitTexture(renderState, guiRenderState);
  }
  
  protected void blitTexture(T renderState, GuiRenderState guiRenderState) {
    guiRenderState.addBlitToCurrentLayer(new BlitRenderState(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, 
          
          TextureSetup.singleTexture(this.textureView, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)), 
          renderState.pose(), 
          renderState.x0(), renderState.y0(), renderState.x1(), renderState.y1(), 0.0F, 1.0F, 1.0F, 0.0F, -1, 


          
          renderState.scissorArea(), null));
  }
  
  private void prepareTexturesAndProjection(boolean needsAResize, int width, int height) {
    if (this.texture != null && needsAResize) {
      this.texture.close();
      this.texture = null;
      this.textureView.close();
      this.textureView = null;
      this.depthTexture.close();
      this.depthTexture = null;
      this.depthTextureView.close();
      this.depthTextureView = null;
    } 
    GpuDevice device = RenderSystem.getDevice();
    if (this.texture == null) {
      this.texture = device.createTexture(() -> "UI " + getTextureLabel() + " texture", 13, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
      this.textureView = device.createTextureView(this.texture);
      this.depthTexture = device.createTexture(() -> "UI " + getTextureLabel() + " depth texture", 9, GpuFormat.D32_FLOAT, width, height, 1, 1);
      this.depthTextureView = device.createTextureView(this.depthTexture);
    } 
    device.createCommandEncoder().clearColorAndDepthTextures(this.texture, GuiRenderer.CLEAR_COLOR, this.depthTexture, 0.0D);
    this.projection.setupOrtho(-1000.0F, 1000.0F, (float)width, (float)height, true);
    RenderSystem.setProjectionMatrix(this.projectionMatrixBuffer.getBuffer(this.projection), ProjectionType.ORTHOGRAPHIC);
  }
  
  protected boolean textureIsReadyToBlit(T renderState) {
    return false;
  }
  
  protected float getTranslateY(int height, int guiScale) {
    return (float)height;
  }
  
  public void close() {
    if (this.texture != null)
      this.texture.close(); 
    if (this.textureView != null)
      this.textureView.close(); 
    if (this.depthTexture != null)
      this.depthTexture.close(); 
    if (this.depthTextureView != null)
      this.depthTextureView.close(); 
    this.projectionMatrixBuffer.close();
  }
  
  public abstract Class<T> getRenderStateClass();
  
  protected abstract void renderToTexture(T paramT, PoseStack paramPoseStack, SubmitNodeCollector paramSubmitNodeCollector);
  
  protected abstract String getTextureLabel();
}
