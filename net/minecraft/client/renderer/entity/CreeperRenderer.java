package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.creeper.CreeperModel;
import net.minecraft.client.renderer.entity.layers.CreeperPowerLayer;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;

public class CreeperRenderer extends MobRenderer<Creeper, CreeperRenderState, CreeperModel> {
  private static final Identifier CREEPER_LOCATION = Identifier.withDefaultNamespace("textures/entity/creeper/creeper.png");
  
  public CreeperRenderer(EntityRendererProvider.Context context) {
    super(context, new CreeperModel(context.bakeLayer(ModelLayers.CREEPER)), 0.5F);
    addLayer(new CreeperPowerLayer(this, context.getModelSet()));
  }
  
  protected void scale(CreeperRenderState state, PoseStack poseStack) {
    float g = state.swelling;
    float wobble = 1.0F + Mth.sin((double)(g * 100.0F)) * g * 0.01F;
    g = Mth.clamp(g, 0.0F, 1.0F);
    g *= g;
    g *= g;
    float s = (1.0F + g * 0.4F) * wobble;
    float hs = (1.0F + g * 0.1F) / wobble;
    poseStack.scale(s, hs, s);
  }
  
  protected float getWhiteOverlayProgress(CreeperRenderState state) {
    float step = state.swelling;
    if ((int)(step * 10.0F) % 2 == 0)
      return 0.0F; 
    return Mth.clamp(step, 0.5F, 1.0F);
  }
  
  public Identifier getTextureLocation(CreeperRenderState state) {
    return CREEPER_LOCATION;
  }
  
  public CreeperRenderState createRenderState() {
    return new CreeperRenderState();
  }
  
  public void extractRenderState(Creeper entity, CreeperRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.swelling = entity.getSwelling(partialTicks);
    state.isPowered = entity.isPowered();
  }
}
