package net.minecraft.client.renderer.entity;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Team;
import org.joml.Quaternionfc;

public abstract class LivingEntityRenderer<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends EntityRenderer<T, S> implements RenderLayerParent<S, M> {
  private static final float EYE_BED_OFFSET = 0.1F;
  
  protected M model;
  
  protected final ItemModelResolver itemModelResolver;
  
  protected final List<RenderLayer<S, M>> layers = Lists.newArrayList();
  
  public LivingEntityRenderer(EntityRendererProvider.Context context, M model, float shadow) {
    super(context);
    this.itemModelResolver = context.getItemModelResolver();
    this.model = model;
    this.shadowRadius = shadow;
  }
  
  protected final boolean addLayer(RenderLayer<S, M> layer) {
    return this.layers.add(layer);
  }
  
  public M getModel() {
    return this.model;
  }
  
  protected AABB getBoundingBoxForCulling(T entity) {
    AABB aabb = super.getBoundingBoxForCulling(entity);
    if (entity.getItemBySlot(EquipmentSlot.HEAD).is(Items.DRAGON_HEAD)) {
      float extraSize = 0.5F;
      return aabb.inflate(0.5D, 0.5D, 0.5D);
    } 
    return aabb;
  }
  
  public void submit(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    poseStack.pushPose();
    if (state.hasPose(Pose.SLEEPING)) {
      Direction bedOrientation = state.bedOrientation;
      if (bedOrientation != null) {
        float headOffset = state.eyeHeight - 0.1F;
        poseStack.translate((float)-bedOrientation.getStepX() * headOffset, 0.0F, (float)-bedOrientation.getStepZ() * headOffset);
      } 
    } 
    float scale = state.scale;
    poseStack.scale(scale, scale, scale);
    setupRotations(state, poseStack, state.bodyRot, scale);
    poseStack.scale(-1.0F, -1.0F, 1.0F);
    scale(state, poseStack);
    poseStack.translate(0.0F, -1.501F, 0.0F);
    boolean isBodyVisible = isBodyVisible(state);
    boolean forceTransparent = (!isBodyVisible && !state.isInvisibleToPlayer);
    RenderType renderType = getRenderType(state, isBodyVisible, forceTransparent, state.appearsGlowing());
    if (renderType != null) {
      int overlayCoords = getOverlayCoords(state, getWhiteOverlayProgress(state));
      int baseColor = forceTransparent ? 654311423 : -1;
      int tintedColor = ARGB.multiply(baseColor, getModelTint(state));
      submitNodeCollector.submitModel((Model<? super S>)this.model, state, poseStack, renderType, state.lightCoords, overlayCoords, tintedColor, null, state.outlineColor, null);
    } 
    if (shouldRenderLayers(state) && !this.layers.isEmpty()) {
      this.model.setupAnim(state);
      for (RenderLayer<S, M> layer : this.layers)
        layer.submit(poseStack, submitNodeCollector, state.lightCoords, state, state.yRot, state.xRot); 
    } 
    poseStack.popPose();
    super.submit(state, poseStack, submitNodeCollector, camera);
  }
  
  protected boolean shouldRenderLayers(S state) {
    return true;
  }
  
  protected int getModelTint(S state) {
    return -1;
  }
  
  protected RenderType getRenderType(S state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
    Identifier texture = getTextureLocation(state);
    if (forceTransparent)
      return RenderTypes.entityTranslucentCullItemTarget(texture); 
    if (isBodyVisible)
      return this.model.renderType(texture); 
    if (appearGlowing)
      return RenderTypes.outline(texture); 
    return null;
  }
  
  public static int getOverlayCoords(LivingEntityRenderState state, float whiteOverlayProgress) {
    return OverlayTexture.pack(OverlayTexture.u(whiteOverlayProgress), OverlayTexture.v(state.hasRedOverlay));
  }
  
  protected boolean isBodyVisible(S state) {
    return !state.isInvisible;
  }
  
  private static float sleepDirectionToRotation(Direction direction) {
    switch (direction) {
      case SOUTH:
      
      case WEST:
      
      case NORTH:
      
      case EAST:
      
      default:
        break;
    } 
    return 



      
      0.0F;
  }
  
  protected boolean isShaking(S state) {
    return state.isFullyFrozen;
  }
  
  protected void setupRotations(S state, PoseStack poseStack, float bodyRot, float entityScale) {
    if (isShaking(state))
      bodyRot += (float)(Math.cos((double)((float)Mth.floor(state.ageInTicks) * 3.25F)) * Math.PI * 0.4000000059604645D); 
    if (!state.hasPose(Pose.SLEEPING))
      poseStack.mulPose((Quaternionfc)Axis.YP.rotationDegrees(180.0F - bodyRot)); 
    if (state.deathTime > 0.0F) {
      float fall = (state.deathTime - 1.0F) / 20.0F * 1.6F;
      fall = Mth.sqrt(fall);
      if (fall > 1.0F)
        fall = 1.0F; 
      poseStack.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(fall * getFlipDegrees()));
    } else if (state.isAutoSpinAttack) {
      poseStack.mulPose((Quaternionfc)Axis.XP.rotationDegrees(-90.0F - state.xRot));
      poseStack.mulPose((Quaternionfc)Axis.YP.rotationDegrees(state.ageInTicks * -75.0F));
    } else if (state.hasPose(Pose.SLEEPING)) {
      Direction bedOrientation = state.bedOrientation;
      float angle = (bedOrientation != null) ? sleepDirectionToRotation(bedOrientation) : bodyRot;
      poseStack.mulPose((Quaternionfc)Axis.YP.rotationDegrees(angle));
      poseStack.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(getFlipDegrees()));
      poseStack.mulPose((Quaternionfc)Axis.YP.rotationDegrees(270.0F));
    } else if (state.isUpsideDown) {
      poseStack.translate(0.0F, (state.boundingBoxHeight + 0.1F) / entityScale, 0.0F);
      poseStack.mulPose((Quaternionfc)Axis.ZP.rotationDegrees(180.0F));
    } 
  }
  
  protected float getFlipDegrees() {
    return 90.0F;
  }
  
  protected float getWhiteOverlayProgress(S state) {
    return 0.0F;
  }
  
  protected void scale(S state, PoseStack poseStack) {}
  
  protected boolean shouldShowName(T entity, double distanceToCameraSq) {
    if (entity.isDiscrete()) {
      float maxDist = 32.0F;
      if (distanceToCameraSq >= 1024.0D)
        return false; 
    } 
    Minecraft minecraft = Minecraft.getInstance();
    LocalPlayer player = minecraft.player;
    boolean isVisibleToPlayer = !entity.isInvisibleTo(player);
    if (entity != player) {
      Team team = entity.getTeam();
      Team myTeam = player.getTeam();
      if (team != null) {
        Team.Visibility visibility = team.getNameTagVisibility();
        switch (visibility) {
          default:
            throw new MatchException(null, null);
          case ALWAYS:
          
          case NEVER:
          
          case HIDE_FOR_OTHER_TEAMS:
            return (myTeam == null) ? isVisibleToPlayer : ((team.isAlliedTo(myTeam) && (team.canSeeFriendlyInvisibles() || isVisibleToPlayer)));
          case HIDE_FOR_OWN_TEAM:
            if (myTeam == null)
              return isVisibleToPlayer; 
            if (!team.isAlliedTo(myTeam) && isVisibleToPlayer)
              return true; 
            break;
        } 
        return false;
      } 
    } 
    return (!(Minecraft.getInstance()).gui.hud.isHidden() && entity != minecraft.getCameraEntity() && isVisibleToPlayer && !entity.isVehicle());
  }
  
  public boolean isEntityUpsideDown(T mob) {
    Component customName = mob.getCustomName();
    return (customName != null && isUpsideDownName(customName.getString()));
  }
  
  protected static boolean isUpsideDownName(String name) {
    return ("Dinnerbone".equals(name) || "Grumm".equals(name));
  }
  
  protected float getShadowRadius(S state) {
    return super.getShadowRadius(state) * state.scale;
  }
  
  public void extractRenderState(T entity, S state, float partialTicks) {
    assert false : "Decompilation failed at line #255 -> offsets [0]";
    assert false : "Decompilation failed at line #257 -> offsets [7]";
    assert false : "Decompilation failed at line #258 -> offsets [21]";
    assert false : "Decompilation failed at line #260 -> offsets [32]";
    assert false : "Decompilation failed at line #261 -> offsets [46]";
    assert false : "Decompilation failed at line #263 -> offsets [55]";
    assert false : "Decompilation failed at line #264 -> offsets [64]";
    assert false : "Decompilation failed at line #265 -> offsets [71]";
    assert false : "Decompilation failed at line #266 -> offsets [82]";
    assert false : "Decompilation failed at line #269 -> offsets [93]";
    assert false : "Decompilation failed at line #270 -> offsets [107]";
    assert false : "Decompilation failed at line #271 -> offsets [119]";
    assert false : "Decompilation failed at line #273 -> offsets [134]";
    assert false : "Decompilation failed at line #274 -> offsets [139]";
    assert false : "Decompilation failed at line #276 -> offsets [144]";
    assert false : "Decompilation failed at line #277 -> offsets [165]";
    assert false : "Decompilation failed at line #279 -> offsets [181]";
    assert false : "Decompilation failed at line #282 -> offsets [189]";
    assert false : "Decompilation failed at line #283 -> offsets [197]";
    assert false : "Decompilation failed at line #284 -> offsets [205]";
    assert false : "Decompilation failed at line #285 -> offsets [213]";
    assert false : "Decompilation failed at line #286 -> offsets [221]";
    assert false : "Decompilation failed at line #287 -> offsets [228]";
    assert false : "Decompilation failed at line #290 -> offsets [239]";
    assert false : "Decompilation failed at line #291 -> offsets [247]";
    assert false : "Decompilation failed at line #292 -> offsets [255]";
    assert false : "Decompilation failed at line #293 -> offsets [263]";
    assert false : "Decompilation failed at line #294 -> offsets [271]";
    assert false : "Decompilation failed at line #295 -> offsets [280]";
    assert false : "Decompilation failed at line #297 -> offsets [303]";
    assert false : "Decompilation failed at line #300 -> offsets [312]";
    assert false : "Decompilation failed at line #301 -> offsets [356]";
    assert false : "Decompilation failed at line #302 -> offsets [365]";
    assert false : "Decompilation failed at line #303 -> offsets [380]";
    assert false : "Decompilation failed at line #305 -> offsets [390]";
    assert false : "Decompilation failed at line #306 -> offsets [395]";
    assert false : "Decompilation failed at line #308 -> offsets [400]";
    assert false : "Decompilation failed at line #309 -> offsets [411]";
    assert false : "Decompilation failed at line #312 -> offsets [431]";
    assert false : "Decompilation failed at line #316 -> offsets [438]";
    assert false : "Decompilation failed at line #318 -> offsets [460]";
    assert false : "Decompilation failed at line #319 -> offsets [465]";
    assert false : "Decompilation failed at line #320 -> offsets [493]";
  }
  
  protected void extractNameTags(T entity, S state, float partialTicks) {
    double nameTagDistance = entity.getAttribute(Attributes.NAME_TAG_DISTANCE).getValue();
    double belowNameDistance = entity.getAttribute(Attributes.BELOW_NAME_DISTANCE).getValue();
    extractNameTags(entity, state, partialTicks, nameTagDistance, belowNameDistance);
  }
  
  private static float solveBodyRot(LivingEntity entity, float headRot, float partialTicks) {
    Entity entity1 = entity.getVehicle();
    if (entity1 instanceof LivingEntity) {
      LivingEntity riding = (LivingEntity)entity1;
      float bodyRot = Mth.rotLerp(partialTicks, riding.yBodyRotO, riding.yBodyRot);
      float maxHeadDiff = 85.0F;
      float headDiff = Mth.clamp(Mth.wrapDegrees(headRot - bodyRot), -85.0F, 85.0F);
      bodyRot = headRot - headDiff;
      if (Math.abs(headDiff) > 50.0F)
        bodyRot += headDiff * 0.2F; 
      return bodyRot;
    } 
    return Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
  }
  
  public abstract Identifier getTextureLocation(S paramS);
}
