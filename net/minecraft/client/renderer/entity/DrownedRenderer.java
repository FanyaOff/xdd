package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.BabyDrownedModel;
import net.minecraft.client.model.monster.zombie.DrownedModel;
import net.minecraft.client.renderer.entity.layers.DrownedOuterLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionfc;

public class DrownedRenderer extends AbstractZombieRenderer<Drowned, ZombieRenderState, DrownedModel> {
  private static final Identifier DROWNED_LOCATION = Identifier.withDefaultNamespace("textures/entity/zombie/drowned.png");
  
  private static final Identifier BABY_DROWNED_LOCATION = Identifier.withDefaultNamespace("textures/entity/zombie/drowned_baby.png");
  
  public DrownedRenderer(EntityRendererProvider.Context context) {
    super(context, new DrownedModel(
          context.bakeLayer(ModelLayers.DROWNED)), new BabyDrownedModel(
          context.bakeLayer(ModelLayers.DROWNED_BABY)), 
        ArmorModelSet.bake(ModelLayers.DROWNED_ARMOR, context.getModelSet(), DrownedModel::new), 
        ArmorModelSet.bake(ModelLayers.DROWNED_BABY_ARMOR, context.getModelSet(), BabyDrownedModel::new));
    addLayer(new DrownedOuterLayer(this, context.getModelSet()));
  }
  
  public ZombieRenderState createRenderState() {
    return new ZombieRenderState();
  }
  
  public Identifier getTextureLocation(ZombieRenderState state) {
    return state.isBaby ? BABY_DROWNED_LOCATION : DROWNED_LOCATION;
  }
  
  protected void setupRotations(ZombieRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
    super.setupRotations(state, poseStack, bodyRot, entityScale);
    float swimAmount = state.swimAmount;
    if (swimAmount > 0.0F) {
      float targetRotationX = -10.0F - state.xRot;
      float rotationX = Mth.lerp(swimAmount, 0.0F, targetRotationX);
      poseStack.rotateAround((Quaternionfc)Axis.XP.rotationDegrees(rotationX), 0.0F, state.boundingBoxHeight / 2.0F / entityScale, 0.0F);
    } 
  }
  
  protected HumanoidModel.ArmPose getArmPose(Drowned mob, HumanoidArm arm) {
    ItemStack item = mob.getItemHeldByArm(arm);
    if (mob.getMainArm() == arm && mob.isAggressive() && item.is(Items.TRIDENT))
      return HumanoidModel.ArmPose.THROW_TRIDENT; 
    return super.getArmPose(mob, arm);
  }
}
