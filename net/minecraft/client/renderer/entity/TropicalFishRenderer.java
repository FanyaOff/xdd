package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.fish.TropicalFishLargeModel;
import net.minecraft.client.model.animal.fish.TropicalFishSmallModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.TropicalFishPatternLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.TropicalFishRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import org.joml.Quaternionfc;

public class TropicalFishRenderer extends MobRenderer<TropicalFish, TropicalFishRenderState, EntityModel<TropicalFishRenderState>> {
  private final EntityModel<TropicalFishRenderState> smallModel;
  
  private final EntityModel<TropicalFishRenderState> largeModel;
  
  private static final Identifier SMALL_TEXTURE = Identifier.withDefaultNamespace("textures/entity/fish/tropical_a.png");
  
  private static final Identifier LARGE_TEXTURE = Identifier.withDefaultNamespace("textures/entity/fish/tropical_b.png");
  
  public TropicalFishRenderer(EntityRendererProvider.Context context) {
    super(context, new TropicalFishSmallModel(context.bakeLayer(ModelLayers.TROPICAL_FISH_SMALL)), 0.15F);
    this.smallModel = getModel();
    this.largeModel = new TropicalFishLargeModel(context.bakeLayer(ModelLayers.TROPICAL_FISH_LARGE));
    addLayer(new TropicalFishPatternLayer(this, context.getModelSet()));
  }
  
  public Identifier getTextureLocation(TropicalFishRenderState state) {
    switch (state.pattern.base()) {
      default:
        throw new MatchException(null, null);
      case SMALL:
      
      case LARGE:
        break;
    } 
    return 
      
      LARGE_TEXTURE;
  }
  
  public TropicalFishRenderState createRenderState() {
    return new TropicalFishRenderState();
  }
  
  public void extractRenderState(TropicalFish entity, TropicalFishRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.pattern = entity.getPattern();
    state.baseColor = entity.getBaseColor().getTextureDiffuseColor();
    state.patternColor = entity.getPatternColor().getTextureDiffuseColor();
  }
  
  public void submit(TropicalFishRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    switch (state.pattern.base()) {
      default:
        throw new MatchException(null, null);
      case SMALL:
      
      case LARGE:
        break;
    } 
    this.model = 
      
      this.largeModel;
    super.submit(state, poseStack, submitNodeCollector, camera);
  }
  
  protected int getModelTint(TropicalFishRenderState state) {
    return state.baseColor;
  }
  
  protected void setupRotations(TropicalFishRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
    super.setupRotations(state, poseStack, bodyRot, entityScale);
    float bodyZRot = 4.3F * Mth.sin((double)(0.6F * state.ageInTicks));
    poseStack.mulPose((Quaternionfc)Axis.YP.rotationDegrees(bodyZRot));
    if (!state.isInWater) {
      poseStack.translate(0.2F, 0.1F, 0.0F);
      poseStack.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(90.0F));
    } 
  }
}
