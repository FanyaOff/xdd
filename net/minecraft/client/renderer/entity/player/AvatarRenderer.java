package net.minecraft.client.renderer.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientAvatarState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.client.renderer.entity.layers.BeeStingerLayer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.Deadmau5EarsLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.SpinAttackEffectLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionfc;

public class AvatarRenderer<AvatarlikeEntity extends Avatar & ClientAvatarEntity> extends LivingEntityRenderer<AvatarlikeEntity, AvatarRenderState, PlayerModel> {
  public AvatarRenderer(EntityRendererProvider.Context context, boolean slimSteve) {
    super(context, new PlayerModel(context.bakeLayer(slimSteve ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slimSteve), 0.5F);
    addLayer(new HumanoidArmorLayer(this, 
          ArmorModelSet.bake(slimSteve ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new PlayerModel(part, slimSteve)), 
          context.getEquipmentRenderer()));
    addLayer(new PlayerItemInHandLayer<>(this));
    addLayer(new ArrowLayer<>(this, context));
    addLayer(new Deadmau5EarsLayer(this, context.getModelSet()));
    addLayer(new CapeLayer(this, context.getModelSet(), context.getEquipmentAssets()));
    addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache()));
    addLayer(new WingsLayer<>(this, context.getModelSet(), context.getEquipmentRenderer()));
    addLayer(new ParrotOnShoulderLayer(this, context.getModelSet()));
    addLayer(new SpinAttackEffectLayer(this, context.getModelSet()));
    addLayer(new BeeStingerLayer<>(this, context));
  }
  
  protected boolean shouldRenderLayers(AvatarRenderState state) {
    return !state.isSpectator;
  }
  
  public Vec3 getRenderOffset(AvatarRenderState state) {
    Vec3 offset = super.getRenderOffset(state);
    if (state.isCrouching)
      return offset.add(0.0D, (double)(state.scale * -2.0F) / 16.0D, 0.0D); 
    return offset;
  }
  
  private static HumanoidModel.ArmPose getArmPose(Avatar avatar, HumanoidArm arm) {
    ItemStack mainHandItem = avatar.getItemInHand(InteractionHand.MAIN_HAND);
    ItemStack offHandItem = avatar.getItemInHand(InteractionHand.OFF_HAND);
    HumanoidModel.ArmPose mainHandPose = getArmPose(avatar, mainHandItem, InteractionHand.MAIN_HAND);
    HumanoidModel.ArmPose offHandPose = getArmPose(avatar, offHandItem, InteractionHand.OFF_HAND);
    if (mainHandPose.isTwoHanded())
      offHandPose = offHandItem.isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM; 
    if (avatar.getMainArm() == arm)
      return mainHandPose; 
    return offHandPose;
  }
  
  private static HumanoidModel.ArmPose getArmPose(Avatar avatar, ItemStack itemInHand, InteractionHand hand) {
    if (itemInHand.isEmpty())
      return HumanoidModel.ArmPose.EMPTY; 
    if (!avatar.swinging && itemInHand.is(Items.CROSSBOW) && CrossbowItem.isCharged(itemInHand))
      return HumanoidModel.ArmPose.CROSSBOW_HOLD; 
    if (avatar.getUsedItemHand() == hand && avatar.getUseItemRemainingTicks() > 0) {
      ItemUseAnimation anim = itemInHand.getUseAnimation();
      if (anim == ItemUseAnimation.BLOCK)
        return HumanoidModel.ArmPose.BLOCK; 
      if (anim == ItemUseAnimation.BOW)
        return HumanoidModel.ArmPose.BOW_AND_ARROW; 
      if (anim == ItemUseAnimation.TRIDENT)
        return HumanoidModel.ArmPose.THROW_TRIDENT; 
      if (anim == ItemUseAnimation.CROSSBOW)
        return HumanoidModel.ArmPose.CROSSBOW_CHARGE; 
      if (anim == ItemUseAnimation.SPYGLASS)
        return HumanoidModel.ArmPose.SPYGLASS; 
      if (anim == ItemUseAnimation.TOOT_HORN)
        return HumanoidModel.ArmPose.TOOT_HORN; 
      if (anim == ItemUseAnimation.BRUSH)
        return HumanoidModel.ArmPose.BRUSH; 
      if (anim == ItemUseAnimation.SPEAR)
        return HumanoidModel.ArmPose.SPEAR; 
    } 
    SwingAnimation attack = itemInHand.<SwingAnimation>get(DataComponents.SWING_ANIMATION);
    if (attack != null && attack.type() == SwingAnimationType.STAB && avatar.swinging)
      return HumanoidModel.ArmPose.SPEAR; 
    if (itemInHand.is(ItemTags.SPEARS))
      return HumanoidModel.ArmPose.SPEAR; 
    return HumanoidModel.ArmPose.ITEM;
  }
  
  public Identifier getTextureLocation(AvatarRenderState state) {
    return state.skin.body().texturePath();
  }
  
  protected void scale(AvatarRenderState state, PoseStack poseStack) {
    float s = 0.9375F;
    poseStack.scale(0.9375F, 0.9375F, 0.9375F);
  }
  
  protected void submitNameDisplay(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    poseStack.pushPose();
    int offset = state.showExtraEars ? -10 : 0;
    submitNameDisplay(state, poseStack, submitNodeCollector, camera, offset);
    poseStack.popPose();
  }
  
  public AvatarRenderState createRenderState() {
    return new AvatarRenderState();
  }
  
  public void extractRenderState(AvatarlikeEntity entity, AvatarRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    HumanoidMobRenderer.extractHumanoidRenderState((LivingEntity)entity, state, partialTicks, this.itemModelResolver);
    state.leftArmPose = getArmPose((Avatar)entity, HumanoidArm.LEFT);
    state.rightArmPose = getArmPose((Avatar)entity, HumanoidArm.RIGHT);
    state.skin = ((ClientAvatarEntity)entity).getSkin();
    state.arrowCount = entity.getArrowCount();
    state.stingerCount = entity.getStingerCount();
    state.isSpectator = entity.isSpectator();
    state.showHat = entity.isModelPartShown(PlayerModelPart.HAT);
    state.showJacket = entity.isModelPartShown(PlayerModelPart.JACKET);
    state.showLeftPants = entity.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
    state.showRightPants = entity.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
    state.showLeftSleeve = entity.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
    state.showRightSleeve = entity.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
    state.showCape = entity.isModelPartShown(PlayerModelPart.CAPE);
    extractFlightData(entity, state, partialTicks);
    extractCapeState(entity, state, partialTicks);
    state.parrotOnLeftShoulder = ((ClientAvatarEntity)entity).getParrotVariantOnShoulder(true);
    state.parrotOnRightShoulder = ((ClientAvatarEntity)entity).getParrotVariantOnShoulder(false);
    state.id = entity.getId();
    state.showExtraEars = ((ClientAvatarEntity)entity).showExtraEars();
    state.heldOnHead.clear();
    if (state.isUsingItem) {
      ItemStack useItem = entity.getItemInHand(state.useItemHand);
      if (useItem.is(Items.SPYGLASS))
        this.itemModelResolver.updateForLiving(state.heldOnHead, useItem, ItemDisplayContext.HEAD, (LivingEntity)entity); 
    } 
  }
  
  protected boolean shouldShowName(AvatarlikeEntity entity, double distanceToCameraSq) {
    return (super.shouldShowName(entity, distanceToCameraSq) && (entity.shouldShowName() || (entity.hasCustomName() && entity == this.entityRenderDispatcher.crosshairPickEntity)));
  }
  
  private void extractFlightData(AvatarlikeEntity entity, AvatarRenderState state, float partialTicks) {
    state.fallFlyingTimeInTicks = (float)entity.getFallFlyingTicks() + partialTicks;
    Vec3 lookAngle = entity.getViewVector(partialTicks);
    Vec3 movement = ((ClientAvatarEntity)entity).avatarState().deltaMovementOnPreviousTick().lerp(entity.getDeltaMovement(), (double)partialTicks);
    if (movement.horizontalDistanceSqr() > 9.999999747378752E-6D && lookAngle.horizontalDistanceSqr() > 9.999999747378752E-6D) {
      state.shouldApplyFlyingYRot = true;
      double dot = movement.horizontal().normalize().dot(lookAngle.horizontal().normalize());
      double sign = movement.x * lookAngle.z - movement.z * lookAngle.x;
      state.flyingYRot = (float)(Math.signum(sign) * Math.acos(Math.min(1.0D, Math.abs(dot))));
    } else {
      state.shouldApplyFlyingYRot = false;
      state.flyingYRot = 0.0F;
    } 
  }
  
  private void extractCapeState(AvatarlikeEntity entity, AvatarRenderState state, float partialTicks) {
    ClientAvatarState clientState = ((ClientAvatarEntity)entity).avatarState();
    double deltaX = clientState.getInterpolatedCloakX(partialTicks) - Mth.lerp((double)partialTicks, ((Avatar)entity).xo, entity.getX());
    double deltaY = clientState.getInterpolatedCloakY(partialTicks) - Mth.lerp((double)partialTicks, ((Avatar)entity).yo, entity.getY());
    double deltaZ = clientState.getInterpolatedCloakZ(partialTicks) - Mth.lerp((double)partialTicks, ((Avatar)entity).zo, entity.getZ());
    float yBodyRot = Mth.rotLerp(partialTicks, ((Avatar)entity).yBodyRotO, ((Avatar)entity).yBodyRot);
    double forwardX = (double)Mth.sin((double)(yBodyRot * 0.017453292F));
    double forwardZ = (double)-Mth.cos((double)(yBodyRot * 0.017453292F));
    state.capeFlap = (float)deltaY * 10.0F;
    state.capeFlap = Mth.clamp(state.capeFlap, -6.0F, 32.0F);
    state.capeLean = (float)(deltaX * forwardX + deltaZ * forwardZ) * 100.0F;
    state.capeLean *= 1.0F - state.fallFlyingScale();
    state.capeLean = Mth.clamp(state.capeLean, 0.0F, 150.0F);
    state.capeLean2 = (float)(deltaX * forwardZ - deltaZ * forwardX) * 100.0F;
    state.capeLean2 = Mth.clamp(state.capeLean2, -20.0F, 20.0F);
    float pow = clientState.getInterpolatedBob(partialTicks);
    float walkDistance = clientState.getInterpolatedWalkDistance(partialTicks);
    state.capeFlap += Mth.sin((double)(walkDistance * 6.0F)) * 32.0F * pow;
  }
  
  public void renderRightHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, Identifier skinTexture, boolean hasSleeve) {
    renderHand(poseStack, submitNodeCollector, lightCoords, skinTexture, this.model.rightArm, hasSleeve);
  }
  
  public void renderLeftHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, Identifier skinTexture, boolean hasSleeve) {
    renderHand(poseStack, submitNodeCollector, lightCoords, skinTexture, this.model.leftArm, hasSleeve);
  }
  
  private void renderHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, Identifier skinTexture, ModelPart arm, boolean hasSleeve) {
    PlayerModel model = getModel();
    arm.resetPose();
    arm.visible = true;
    model.leftSleeve.visible = hasSleeve;
    model.rightSleeve.visible = hasSleeve;
    model.leftArm.zRot = -0.1F;
    model.rightArm.zRot = 0.1F;
    submitNodeCollector.submitModelPart(arm, poseStack, RenderTypes.entityTranslucent(skinTexture), lightCoords, OverlayTexture.NO_OVERLAY, null);
  }
  
  protected void setupRotations(AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
    float swimAmount = state.swimAmount;
    float xRot = state.xRot;
    if (state.isFallFlying) {
      super.setupRotations(state, poseStack, bodyRot, entityScale);
      float scale = state.fallFlyingScale();
      if (!state.isAutoSpinAttack)
        poseStack.mulPose((Quaternionfc)Axis.XP.rotationDegrees(scale * (-90.0F - xRot))); 
      if (state.shouldApplyFlyingYRot)
        poseStack.mulPose((Quaternionfc)Axis.YP.rotation(state.flyingYRot)); 
    } else if (swimAmount > 0.0F) {
      super.setupRotations(state, poseStack, bodyRot, entityScale);
      float targetXRot = state.isInWater ? (-90.0F - xRot) : -90.0F;
      float xAngle = Mth.lerp(swimAmount, 0.0F, targetXRot);
      poseStack.mulPose((Quaternionfc)Axis.XP.rotationDegrees(xAngle));
      if (state.isVisuallySwimming)
        poseStack.translate(0.0F, -1.0F, 0.3F); 
    } else {
      super.setupRotations(state, poseStack, bodyRot, entityScale);
    } 
  }
  
  public boolean isEntityUpsideDown(AvatarlikeEntity mob) {
    if (mob.isModelPartShown(PlayerModelPart.CAPE)) {
      if (mob instanceof Player) {
        Player player = (Player)mob;
        return isPlayerUpsideDown(player);
      } 
      return super.isEntityUpsideDown(mob);
    } 
    return false;
  }
  
  public static boolean isPlayerUpsideDown(Player player) {
    return isUpsideDownName(player.getGameProfile().name());
  }
}
