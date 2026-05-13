package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.VillagerLikeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HoldingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionfc;

public class CrossedArmsItemLayer<S extends HoldingEntityRenderState, M extends EntityModel<S> & VillagerLikeModel<S>> extends RenderLayer<S, M> {
  public CrossedArmsItemLayer(RenderLayerParent<S, M> renderer) {
    super(renderer);
  }
  
  public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state, float yRot, float xRot) {
    ItemStackRenderState item = state.heldItem;
    if (item.isEmpty())
      return; 
    poseStack.pushPose();
    applyTranslation(state, poseStack);
    item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    poseStack.popPose();
  }
  
  protected void applyTranslation(S state, PoseStack poseStack) {
    ((VillagerLikeModel<S>)getParentModel()).translateToArms(state, poseStack);
    poseStack.mulPose((Quaternionfc)Axis.XP.rotation(0.75F));
    poseStack.scale(1.07F, 1.07F, 1.07F);
    poseStack.translate(0.0F, 0.13F, -0.34F);
    poseStack.mulPose((Quaternionfc)Axis.XP.rotation(3.1415927F));
  }
}
