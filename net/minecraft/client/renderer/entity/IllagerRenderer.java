package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.item.CrossbowItem;

public abstract class IllagerRenderer<T extends AbstractIllager, S extends IllagerRenderState> extends MobRenderer<T, S, IllagerModel<S>> {
  protected IllagerRenderer(EntityRendererProvider.Context context, IllagerModel<S> model, float shadow) {
    super(context, model, shadow);
    addLayer(new CustomHeadLayer<>((RenderLayerParent)this, context.getModelSet(), context.getPlayerSkinRenderCache()));
  }
  
  public void extractRenderState(T entity, S state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    ArmedEntityRenderState.extractArmedEntityRenderState((LivingEntity)entity, (ArmedEntityRenderState)state, this.itemModelResolver, partialTicks);
    state.isRiding = entity.isPassenger();
    state.mainArm = entity.getMainArm();
    state.armPose = entity.getArmPose();
    state.maxCrossbowChargeDuration = (state.armPose == AbstractIllager.IllagerArmPose.CROSSBOW_CHARGE) ? CrossbowItem.getChargeDuration(entity.getUseItem(), (LivingEntity)entity) : 0;
    state.ticksUsingItem = entity.getTicksUsingItem(partialTicks);
    state.attackAnim = entity.getAttackAnim(partialTicks);
    state.isAggressive = entity.isAggressive();
  }
}
