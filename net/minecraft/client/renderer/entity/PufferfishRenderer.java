package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.fish.PufferfishBigModel;
import net.minecraft.client.model.animal.fish.PufferfishMidModel;
import net.minecraft.client.model.animal.fish.PufferfishSmallModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PufferfishRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fish.Pufferfish;

public class PufferfishRenderer extends MobRenderer<Pufferfish, PufferfishRenderState, EntityModel<EntityRenderState>> {
  private static final Identifier PUFFER_LOCATION = Identifier.withDefaultNamespace("textures/entity/fish/pufferfish.png");
  
  private final EntityModel<EntityRenderState> small;
  
  private final EntityModel<EntityRenderState> mid;
  
  private final EntityModel<EntityRenderState> big;
  
  public PufferfishRenderer(EntityRendererProvider.Context context) {
    super(context, new PufferfishBigModel(context.bakeLayer(ModelLayers.PUFFERFISH_BIG)), 0.2F);
    this.big = getModel();
    this.mid = new PufferfishMidModel(context.bakeLayer(ModelLayers.PUFFERFISH_MEDIUM));
    this.small = new PufferfishSmallModel(context.bakeLayer(ModelLayers.PUFFERFISH_SMALL));
  }
  
  public Identifier getTextureLocation(PufferfishRenderState state) {
    return PUFFER_LOCATION;
  }
  
  public PufferfishRenderState createRenderState() {
    return new PufferfishRenderState();
  }
  
  protected float getShadowRadius(PufferfishRenderState state) {
    return 0.1F + 0.1F * (float)state.puffState;
  }
  
  public void submit(PufferfishRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    switch (state.puffState) {
      case 0:
      
      case 1:
      
      default:
        break;
    } 
    this


      
      .model = this.big;
    super.submit(state, poseStack, submitNodeCollector, camera);
  }
  
  public void extractRenderState(Pufferfish entity, PufferfishRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.puffState = entity.getPuffState();
  }
  
  protected void setupRotations(PufferfishRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
    poseStack.translate(0.0F, Mth.cos((double)(state.ageInTicks * 0.05F)) * 0.08F, 0.0F);
    super.setupRotations(state, poseStack, bodyRot, entityScale);
  }
}
