package net.minecraft.client.renderer.entity.layers;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public abstract class EnergySwirlLayer<S extends EntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
  public EnergySwirlLayer(RenderLayerParent<S, M> renderer) {
    super(renderer);
  }
  
  public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, S state, float yRot, float xRot) {
    if (!isPowered(state))
      return; 
    float t = state.ageInTicks;
    M model = model();
    submitNodeCollector.order(1).submitModel((Model<? super S>)model, state, poseStack, RenderTypes.energySwirl(getTextureLocation(), xOffset(t) % 1.0F, t * 0.01F % 1.0F), lightCoords, OverlayTexture.NO_OVERLAY, -8355712, null, state.outlineColor, null);
  }
  
  protected abstract boolean isPowered(S paramS);
  
  protected abstract float xOffset(float paramFloat);
  
  protected abstract Identifier getTextureLocation();
  
  protected abstract M model();
}
