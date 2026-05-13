package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class EntityRenderer<T extends Entity, S extends EntityRenderState> {
  private static final float SHADOW_POWER_FALLOFF_Y = 0.5F;
  
  private static final float MAX_SHADOW_RADIUS = 32.0F;
  
  public static final float NAMETAG_SCALE = 0.025F;
  
  protected final EntityRenderDispatcher entityRenderDispatcher;
  
  private final Font font;
  
  protected float shadowRadius;
  
  protected float shadowStrength = 1.0F;
  
  protected EntityRenderer(EntityRendererProvider.Context context) {
    this.entityRenderDispatcher = context.getEntityRenderDispatcher();
    this.font = context.getFont();
  }
  
  public final int getPackedLightCoords(T entity, float partialTickTime) {
    BlockPos blockPos = BlockPos.containing(entity.getLightProbePosition(partialTickTime));
    return LightCoordsUtil.pack(getBlockLightLevel(entity, blockPos), getSkyLightLevel(entity, blockPos));
  }
  
  protected int getSkyLightLevel(T entity, BlockPos blockPos) {
    return entity.level().getBrightness(LightLayer.SKY, blockPos);
  }
  
  protected int getBlockLightLevel(T entity, BlockPos blockPos) {
    if (entity.isOnFire())
      return 15; 
    return entity.level().getBrightness(LightLayer.BLOCK, blockPos);
  }
  
  public boolean shouldRender(T entity, Frustum culler, double camX, double camY, double camZ) {
    if (!entity.shouldRender(camX, camY, camZ))
      return false; 
    if (!affectedByCulling(entity))
      return true; 
    AABB boundingBox = getBoundingBoxForCulling(entity).inflate(0.5D);
    if (boundingBox.hasNaN() || boundingBox.getSize() == 0.0D)
      boundingBox = new AABB(entity.getX() - 2.0D, entity.getY() - 2.0D, entity.getZ() - 2.0D, entity.getX() + 2.0D, entity.getY() + 2.0D, entity.getZ() + 2.0D); 
    if (culler.isVisible(boundingBox))
      return true; 
    if (entity instanceof Leashable) {
      Leashable leashable = (Leashable)entity;
      Entity leashHolder = leashable.getLeashHolder();
      if (leashHolder != null) {
        AABB leasherBox = this.entityRenderDispatcher.<T>getRenderer((T)leashHolder).getBoundingBoxForCulling((T)leashHolder);
        return (culler.isVisible(leasherBox) || culler.isVisible(boundingBox.minmax(leasherBox)));
      } 
    } 
    return false;
  }
  
  protected AABB getBoundingBoxForCulling(T entity) {
    return entity.getBoundingBox();
  }
  
  protected boolean affectedByCulling(T entity) {
    return true;
  }
  
  public Vec3 getRenderOffset(S state) {
    if (state.passengerOffset != null)
      return state.passengerOffset; 
    return Vec3.ZERO;
  }
  
  public void submit(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    if (state.leashStates != null)
      for (EntityRenderState.LeashState leashState : state.leashStates)
        submitNodeCollector.submitLeash(poseStack, leashState);  
    submitNameDisplay(state, poseStack, submitNodeCollector, camera);
  }
  
  protected boolean shouldShowName(T entity, double distanceToCameraSq) {
    return (entity.shouldShowName() || (entity.hasCustomName() && entity == this.entityRenderDispatcher.crosshairPickEntity));
  }
  
  public Font getFont() {
    return this.font;
  }
  
  protected void submitNameDisplay(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    submitNameDisplay(state, poseStack, submitNodeCollector, camera, 0);
  }
  
  protected final <S extends EntityRenderState> void submitNameDisplay(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, int offset) {
    poseStack.pushPose();
    if (state.scoreText != null) {
      submitNodeCollector.submitNameTag(poseStack, state.nameTagAttachment, offset, state.scoreText, !state.isDiscrete, state.lightCoords, camera);
      Objects.requireNonNull(getFont());
      poseStack.translate(0.0F, 9.0F * 1.15F * 0.025F, 0.0F);
    } 
    if (state.nameTag != null)
      submitNodeCollector.submitNameTag(poseStack, state.nameTagAttachment, offset, state.nameTag, !state.isDiscrete, state.lightCoords, camera); 
    poseStack.popPose();
  }
  
  protected Component getNameTag(T entity) {
    return entity.getDisplayName();
  }
  
  protected float getShadowRadius(S state) {
    return this.shadowRadius;
  }
  
  protected float getShadowStrength(S state) {
    return this.shadowStrength;
  }
  
  public abstract S createRenderState();
  
  public final S createRenderState(T entity, float partialTicks) {
    S state = createRenderState();
    extractRenderState(entity, state, partialTicks);
    finalizeRenderState(entity, state);
    return state;
  }
  
  public void extractRenderState(T entity, S state, float partialTicks) {
    assert false : "Decompilation failed at line #164 -> offsets [0]";
    assert false : "Decompilation failed at line #165 -> offsets [8]";
    assert false : "Decompilation failed at line #166 -> offsets [25]";
    assert false : "Decompilation failed at line #167 -> offsets [42]";
    assert false : "Decompilation failed at line #169 -> offsets [59]";
    assert false : "Decompilation failed at line #170 -> offsets [67]";
    assert false : "Decompilation failed at line #171 -> offsets [78]";
    assert false : "Decompilation failed at line #172 -> offsets [86]";
    assert false : "Decompilation failed at line #173 -> offsets [94]";
    assert false : "Decompilation failed at line #175 -> offsets [102]";
    assert false : "Decompilation failed at line #176 -> offsets [109]";
    assert false : "Decompilation failed at line #177 -> offsets [130]";
    assert false : "Decompilation failed at line #178 -> offsets [154]";
    assert false : "Decompilation failed at line #179 -> offsets [160]";
    assert false : "Decompilation failed at line #180 -> offsets [177]";
    assert false : "Decompilation failed at line #181 -> offsets [194]";
    assert false : "Decompilation failed at line #182 -> offsets [211]";
    assert false : "Decompilation failed at line #183 -> offsets [237]";
    assert false : "Decompilation failed at line #184 -> offsets [240]";
    assert false : "Decompilation failed at line #187 -> offsets [245]";
    assert false : "Decompilation failed at line #189 -> offsets [252]";
    assert false : "Decompilation failed at line #191 -> offsets [260]";
    assert false : "Decompilation failed at line #192 -> offsets [266]";
    assert false : "Decompilation failed at line #193 -> offsets [289]";
    assert false : "Decompilation failed at line #194 -> offsets [298]";
    assert false : "Decompilation failed at line #195 -> offsets [309]";
    assert false : "Decompilation failed at line #197 -> offsets [319]";
    assert false : "Decompilation failed at line #198 -> offsets [329]";
    assert false : "Decompilation failed at line #200 -> offsets [340]";
    assert false : "Decompilation failed at line #201 -> offsets [349]";
    assert false : "Decompilation failed at line #202 -> offsets [367]";
    assert false : "Decompilation failed at line #203 -> offsets [379]";
    assert false : "Decompilation failed at line #205 -> offsets [391]";
    assert false : "Decompilation failed at line #206 -> offsets [416]";
    assert false : "Decompilation failed at line #207 -> offsets [428]";
    assert false : "Decompilation failed at line #208 -> offsets [449]";
    assert false : "Decompilation failed at line #209 -> offsets [462, 489]";
    assert false : "Decompilation failed at line #210 -> offsets [472]";
    assert false : "Decompilation failed at line #214 -> offsets [495]";
    assert false : "Decompilation failed at line #216 -> offsets [500]";
    assert false : "Decompilation failed at line #217 -> offsets [512]";
    assert false : "Decompilation failed at line #218 -> offsets [520]";
    assert false : "Decompilation failed at line #219 -> offsets [529]";
    assert false : "Decompilation failed at line #220 -> offsets [536, 651]";
    assert false : "Decompilation failed at line #221 -> offsets [546]";
    assert false : "Decompilation failed at line #222 -> offsets [562]";
    assert false : "Decompilation failed at line #223 -> offsets [578]";
    assert false : "Decompilation failed at line #224 -> offsets [596]";
    assert false : "Decompilation failed at line #225 -> offsets [617]";
    assert false : "Decompilation failed at line #226 -> offsets [624]";
    assert false : "Decompilation failed at line #227 -> offsets [631]";
    assert false : "Decompilation failed at line #228 -> offsets [638]";
    assert false : "Decompilation failed at line #229 -> offsets [645]";
    assert false : "Decompilation failed at line #231 -> offsets [657]";
    assert false : "Decompilation failed at line #232 -> offsets [660]";
    assert false : "Decompilation failed at line #233 -> offsets [670]";
    assert false : "Decompilation failed at line #234 -> offsets [684]";
    assert false : "Decompilation failed at line #235 -> offsets [691]";
    assert false : "Decompilation failed at line #236 -> offsets [706]";
    assert false : "Decompilation failed at line #237 -> offsets [717]";
    assert false : "Decompilation failed at line #238 -> offsets [724]";
    assert false : "Decompilation failed at line #239 -> offsets [731]";
    assert false : "Decompilation failed at line #240 -> offsets [738]";
    assert false : "Decompilation failed at line #242 -> offsets [745]";
    assert false : "Decompilation failed at line #243 -> offsets [748]";
    assert false : "Decompilation failed at line #246 -> offsets [753]";
    assert false : "Decompilation failed at line #248 -> offsets [761]";
    assert false : "Decompilation failed at line #249 -> offsets [766]";
    assert false : "Decompilation failed at line #250 -> offsets [774]";
    assert false : "Decompilation failed at line #251 -> offsets [794]";
    assert false : "Decompilation failed at line #252 -> offsets [804]";
  }
  
  protected void extractNameTags(T entity, S state, float partialTicks) {
    extractNameTags(entity, state, partialTicks, 64.0D, 10.0D);
  }
  
  protected final void extractNameTags(T entity, S state, float partialTicks, double nameTagDistance, double belowNameDistance) {
    if (this.entityRenderDispatcher.camera != null) {
      state.distanceToCameraSq = this.entityRenderDispatcher.distanceToSqr(entity);
      boolean shouldShowName = (state.distanceToCameraSq < Mth.square(nameTagDistance) && shouldShowName(entity, state.distanceToCameraSq));
      if (shouldShowName) {
        state.nameTag = getNameTag(entity);
        state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTicks));
      } else {
        state.nameTag = null;
      } 
      if (state.distanceToCameraSq < Mth.square(belowNameDistance)) {
        state.scoreText = entity.belowNameDisplay();
      } else {
        state.scoreText = null;
      } 
    } 
  }
  
  protected void finalizeRenderState(T entity, S state) {
    Minecraft minecraft = Minecraft.getInstance();
    Level level = entity.level();
    extractShadow(state, minecraft, level);
  }
  
  private void extractShadow(S state, Minecraft minecraft, Level level) {
    state.shadowPieces.clear();
    if (minecraft.options.entityShadows().get() && !state.isInvisible) {
      float shadowRadius = Math.min(getShadowRadius(state), 32.0F);
      state.shadowRadius = shadowRadius;
      if (shadowRadius > 0.0F) {
        double distSq = state.distanceToCameraSq;
        float pow = (float)((1.0D - distSq / 256.0D) * (double)getShadowStrength(state));
        if (pow > 0.0F) {
          int x0 = Mth.floor(state.x - (double)shadowRadius);
          int x1 = Mth.floor(state.x + (double)shadowRadius);
          int z0 = Mth.floor(state.z - (double)shadowRadius);
          int z1 = Mth.floor(state.z + (double)shadowRadius);
          float depth = Math.min(pow / 0.5F - 1.0F, shadowRadius);
          int y0 = Mth.floor(state.y - (double)depth);
          int y1 = Mth.floor(state.y);
          BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
          for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
              pos.set(x, 0, z);
              ChunkAccess chunk = level.getChunk(pos);
              for (int y = y0; y <= y1; y++) {
                pos.setY(y);
                extractShadowPiece(state, level, pow, pos, chunk);
              } 
            } 
          } 
        } 
      } 
    } else {
      state.shadowRadius = 0.0F;
    } 
  }
  
  private void extractShadowPiece(S state, Level level, float pow, BlockPos.MutableBlockPos pos, ChunkAccess chunk) {
    float powerAtDepth = pow - (float)(state.y - (double)pos.getY()) * 0.5F;
    BlockPos belowPos = pos.below();
    BlockState belowState = chunk.getBlockState(belowPos);
    if (belowState.getRenderShape() == RenderShape.INVISIBLE)
      return; 
    int brightness = level.getMaxLocalRawBrightness(pos);
    if (brightness <= 3)
      return; 
    if (!belowState.isCollisionShapeFullBlock(chunk, belowPos))
      return; 
    VoxelShape belowShape = belowState.getShape(chunk, belowPos);
    if (belowShape.isEmpty())
      return; 
    float alpha = Mth.clamp(powerAtDepth * 0.5F * Lightmap.getBrightness(level.dimensionType(), brightness), 0.0F, 1.0F);
    float relativeX = (float)((double)pos.getX() - state.x);
    float relativeY = (float)((double)pos.getY() - state.y);
    float relativeZ = (float)((double)pos.getZ() - state.z);
    state.shadowPieces.add(new EntityRenderState.ShadowPiece(relativeX, relativeY, relativeZ, belowShape, alpha));
  }
  
  private static Entity getServerSideEntity(Entity entity) {
    IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
    if (server != null) {
      ServerLevel level = server.getLevel(entity.level().dimension());
      if (level != null)
        return level.getEntity(entity.getId()); 
    } 
    return null;
  }
}
