package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public abstract class RenderLayer<S extends EntityRenderState, M extends EntityModel<? super S>> {
  private final RenderLayerParent<S, M> renderer;
  
  public RenderLayer(RenderLayerParent<S, M> renderer) {
    this.renderer = renderer;
  }
  
  protected static <S extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState> void coloredCutoutModelCopyLayerRender(Model<? super S> model, Identifier texture, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state, int color, int order) {
    if (!state.isInvisible)
      renderColoredCutoutModel(model, texture, poseStack, submitNodeCollector, lightCoords, state, color, order); 
  }
  
  protected static <S extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState> void renderColoredCutoutModel(Model<? super S> model, Identifier texture, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state, int color, int order) {
    submitNodeCollector.order(order).submitModel(model, state, poseStack, RenderTypes.entityCutout(texture), lightCoords, LivingEntityRenderer.getOverlayCoords(state, 0.0F), color, null, state.outlineColor, null);
  }
  
  public M getParentModel() {
    return this.renderer.getModel();
  }
  
  public abstract void submit(PoseStack paramPoseStack, SubmitNodeCollector paramSubmitNodeCollector, int paramInt, S paramS, float paramFloat1, float paramFloat2);
}
