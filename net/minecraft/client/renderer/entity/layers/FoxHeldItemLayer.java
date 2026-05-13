package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.animal.fox.FoxModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.FoxRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionfc;

public class FoxHeldItemLayer extends RenderLayer<FoxRenderState, FoxModel> {
  public FoxHeldItemLayer(RenderLayerParent<FoxRenderState, FoxModel> renderer) {
    super(renderer);
  }
  
  public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, FoxRenderState state, float yRot, float xRot) {
    ItemStackRenderState item = state.heldItem;
    if (item.isEmpty())
      return; 
    boolean sleeping = state.isSleeping;
    boolean isBaby = state.isBaby;
    poseStack.pushPose();
    poseStack.translate((getParentModel()).head.x / 16.0F, (getParentModel()).head.y / 16.0F, (getParentModel()).head.z / 16.0F);
    if (isBaby) {
      float hs = 0.75F;
      poseStack.scale(0.75F, 0.75F, 0.75F);
    } 
    poseStack.mulPose((Quaternionfc)Axis.ZP.rotation(state.headRollAngle));
    poseStack.mulPose((Quaternionfc)Axis.YP.rotationDegrees(yRot));
    poseStack.mulPose((Quaternionfc)Axis.XP.rotationDegrees(xRot));
    if (state.isBaby) {
      if (sleeping) {
        poseStack.translate(0.4F, 0.26F, 0.15F);
      } else {
        poseStack.translate(0.06F, 0.26F, -0.5F);
      } 
    } else if (sleeping) {
      poseStack.translate(0.46F, 0.26F, 0.22F);
    } else {
      poseStack.translate(0.06F, 0.27F, -0.5F);
    } 
    poseStack.mulPose((Quaternionfc)Axis.XP.rotationDegrees(90.0F));
    if (sleeping)
      poseStack.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(90.0F)); 
    item.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    poseStack.popPose();
  }
}
