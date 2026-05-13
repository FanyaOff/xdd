package net.minecraft.client.renderer.entity;

import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.item.Items;

public abstract class AbstractSkeletonRenderer<T extends AbstractSkeleton, S extends SkeletonRenderState> extends HumanoidMobRenderer<T, S, SkeletonModel<S>> {
  public AbstractSkeletonRenderer(EntityRendererProvider.Context context, ModelLayerLocation body, ArmorModelSet<ModelLayerLocation> armorSet) {
    this(context, armorSet, new SkeletonModel<>(context.bakeLayer(body)));
  }
  
  public AbstractSkeletonRenderer(EntityRendererProvider.Context context, ArmorModelSet<ModelLayerLocation> armorSet, SkeletonModel<S> bodyModel) {
    super(context, bodyModel, 0.5F);
    addLayer(new HumanoidArmorLayer((RenderLayerParent)this, 
          ArmorModelSet.bake(armorSet, context.getModelSet(), SkeletonModel::new), 
          context.getEquipmentRenderer()));
  }
  
  public void extractRenderState(T entity, S state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.isAggressive = entity.isAggressive();
    state.isShaking = entity.isShaking();
    state.isHoldingBow = entity.getMainHandItem().is(Items.BOW);
  }
  
  protected boolean isShaking(S state) {
    return state.isShaking;
  }
  
  protected HumanoidModel.ArmPose getArmPose(T mob, HumanoidArm arm) {
    if (mob.getMainArm() == arm && mob.isAggressive() && mob.getMainHandItem().is(Items.BOW))
      return HumanoidModel.ArmPose.BOW_AND_ARROW; 
    return super.getArmPose(mob, arm);
  }
}
