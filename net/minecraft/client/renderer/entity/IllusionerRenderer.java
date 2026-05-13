package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.client.renderer.entity.state.IllusionerRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.illager.Illusioner;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class IllusionerRenderer extends IllagerRenderer<Illusioner, IllusionerRenderState> {
  private static final Identifier ILLUSIONER = Identifier.withDefaultNamespace("textures/entity/illager/illusioner.png");
  
  public IllusionerRenderer(EntityRendererProvider.Context context) {
    super(context, new IllagerModel<>(context.bakeLayer(ModelLayers.ILLUSIONER)), 0.5F);
    addLayer(new ItemInHandLayer<>(this, this) {
          public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, IllusionerRenderState state, float yRot, float xRot) {
            if (state.isCastingSpell || state.isAggressive)
              super.submit(poseStack, submitNodeCollector, lightCoords, state, yRot, xRot); 
          }
        });
    (this.model.getHat()).visible = true;
  }
  
  public Identifier getTextureLocation(IllusionerRenderState state) {
    return ILLUSIONER;
  }
  
  public IllusionerRenderState createRenderState() {
    return new IllusionerRenderState();
  }
  
  public void extractRenderState(Illusioner entity, IllusionerRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    Vec3[] illusionOffsets = entity.getIllusionOffsets(partialTicks);
    state.illusionOffsets = Arrays.<Vec3>copyOf(illusionOffsets, illusionOffsets.length);
    state.isCastingSpell = entity.isCastingSpell();
  }
  
  public void submit(IllusionerRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    if (state.isInvisible) {
      Vec3[] offsets = state.illusionOffsets;
      for (int i = 0; i < offsets.length; i++) {
        poseStack.pushPose();
        poseStack.translate((offsets[i]).x + (double)Mth.cos((double)((float)i + state.ageInTicks * 0.5F)) * 0.025D, (offsets[i]).y + (double)Mth.cos((double)((float)i + state.ageInTicks * 0.75F)) * 0.0125D, (offsets[i]).z + (double)Mth.cos((double)((float)i + state.ageInTicks * 0.7F)) * 0.025D);
        super.submit(state, poseStack, submitNodeCollector, camera);
        poseStack.popPose();
      } 
    } else {
      super.submit(state, poseStack, submitNodeCollector, camera);
    } 
  }
  
  protected boolean isBodyVisible(IllusionerRenderState state) {
    return true;
  }
  
  protected AABB getBoundingBoxForCulling(Illusioner entity) {
    return super.getBoundingBoxForCulling(entity).inflate(3.0D, 0.0D, 3.0D);
  }
}
