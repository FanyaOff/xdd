package net.minecraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.entity.ClientAvatarState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class Camera implements TrackedWaypoint.Camera {
  public static final float PROJECTION_Z_NEAR = 0.05F;
  
  private static final float DEFAULT_CAMERA_DISTANCE = 4.0F;
  
  private static final Vector3fc FORWARDS = new Vector3f(0.0F, 0.0F, -1.0F);
  
  private static final Vector3fc UP = new Vector3f(0.0F, 1.0F, 0.0F);
  
  private static final Vector3fc LEFT = new Vector3f(-1.0F, 0.0F, 0.0F);
  
  public static final float BASE_HUD_FOV = 70.0F;
  
  private boolean initialized;
  
  private Level level;
  
  private Entity entity;
  
  private Vec3 position = Vec3.ZERO;
  
  private final BlockPos.MutableBlockPos blockPosition = new BlockPos.MutableBlockPos();
  
  private final Vector3f forwards = new Vector3f(FORWARDS);
  
  private final Vector3f panoramicForwards = new Vector3f(FORWARDS);
  
  private final Vector3f up = new Vector3f(UP);
  
  private final Vector3f left = new Vector3f(LEFT);
  
  private float xRot;
  
  private float yRot;
  
  private final Quaternionf rotation = new Quaternionf();
  
  private boolean detached;
  
  private float eyeHeight;
  
  private float eyeHeightOld;
  
  private final Projection projection = new Projection();
  
  private Frustum cullFrustum = new Frustum(new Matrix4f(), new Matrix4f());
  
  private Frustum capturedFrustum;
  
  private boolean captureFrustum;
  
  private final Matrix4f cachedViewRotMatrix = new Matrix4f();
  
  private final Matrix4f cachedViewRotProjMatrix = new Matrix4f();
  
  private long lastProjectionVersion = -1L;
  
  private int matrixPropertiesDirty = -1;
  
  private static final int DIRTY_VIEW_ROT = 1;
  
  private static final int DIRTY_VIEW_ROT_PROJ = 2;
  
  private float fovModifier;
  
  private float oldFovModifier;
  
  private float fov;
  
  private float hudFov;
  
  private float depthFar;
  
  private boolean isPanoramicMode;
  
  private final EnvironmentAttributeProbe attributeProbe = new EnvironmentAttributeProbe();
  
  private final Minecraft minecraft = Minecraft.getInstance();
  
  public void tick() {
    if (this.level != null && this.entity != null) {
      this.eyeHeightOld = this.eyeHeight;
      this.eyeHeight += (this.entity.getEyeHeight() - this.eyeHeight) * 0.5F;
      this.attributeProbe.tick(this.level, this.position);
    } 
    tickFov();
  }
  
  public void update(DeltaTracker deltaTracker) {
    float renderDistance = (float)(this.minecraft.options.getEffectiveRenderDistance() * 16);
    this.depthFar = Math.max(renderDistance * 4.0F, (float)(this.minecraft.options.cloudRange().get() * 16));
    LocalPlayer player = this.minecraft.player;
    if (player == null || this.level == null)
      return; 
    if (this.entity == null)
      setEntity(player); 
    float partialTicks = getCameraEntityPartialTicks(deltaTracker);
    alignWithEntity(partialTicks);
    this.fov = calculateFov(partialTicks);
    this.hudFov = calculateHudFov(partialTicks);
    prepareCullFrustum((Matrix4fc)getViewRotationMatrix(this.cachedViewRotMatrix), createProjectionMatrixForCulling(), this.position);
    float windowWidth = (float)this.minecraft.getWindow().getWidth();
    float windowHeight = (float)this.minecraft.getWindow().getHeight();
    setupPerspective(0.05F, this.depthFar, this.fov, windowWidth, windowHeight);
    this.initialized = true;
  }
  
  public float getCameraEntityPartialTicks(DeltaTracker deltaTracker) {
    return this.level.tickRateManager().isEntityFrozen(this.entity) ? 1.0F : deltaTracker.getGameTimeDeltaPartialTick(true);
  }
  
  public void extractRenderState(CameraRenderState cameraState, float cameraEntityPartialTicks) {
    cameraState.initialized = isInitialized();
    cameraState.isPanoramicMode = this.isPanoramicMode;
    cameraState.isFrustumCaptured = (this.capturedFrustum != null);
    cameraState.smartCull = this.minecraft.smartCull;
    if (this.minecraft.player.isSpectator() && this.level.getBlockState(this.blockPosition).isSolidRender())
      cameraState.smartCull = false; 
    cameraState.pos = position();
    cameraState.xRot = this.xRot;
    cameraState.yRot = this.yRot;
    cameraState.blockPos = blockPosition();
    cameraState.orientation.set((Quaternionfc)rotation());
    cameraState.cullFrustum.set(this.cullFrustum);
    cameraState.depthFar = this.depthFar;
    this.projection.getMatrix(cameraState.projectionMatrix);
    getViewRotationMatrix(cameraState.viewRotationMatrix);
    Entity entity = this.entity;
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      cameraState.entityRenderState.isLiving = true;
      cameraState.entityRenderState.isSleeping = livingEntity.isSleeping();
      cameraState.entityRenderState.doesMobEffectBlockSky = (livingEntity.hasEffect(MobEffects.BLINDNESS) || livingEntity.hasEffect(MobEffects.DARKNESS));
      cameraState.entityRenderState.isDeadOrDying = livingEntity.isDeadOrDying();
      cameraState.entityRenderState.hurtDir = livingEntity.getHurtDir();
      cameraState.entityRenderState.hurtTime = (float)livingEntity.hurtTime - cameraEntityPartialTicks;
      cameraState.entityRenderState.deathTime = (float)livingEntity.deathTime + cameraEntityPartialTicks;
      cameraState.entityRenderState.hurtDuration = livingEntity.hurtDuration;
    } else {
      cameraState.entityRenderState.isLiving = false;
      cameraState.entityRenderState.isSleeping = false;
      cameraState.entityRenderState.doesMobEffectBlockSky = false;
    } 
    entity = this.entity;
    if (entity instanceof AbstractClientPlayer) {
      AbstractClientPlayer player = (AbstractClientPlayer)entity;
      cameraState.entityRenderState.isPlayer = true;
      ClientAvatarState avatarState = player.avatarState();
      cameraState.entityRenderState.backwardsInterpolatedWalkDistance = avatarState.getBackwardsInterpolatedWalkDistance(cameraEntityPartialTicks);
      cameraState.entityRenderState.bob = avatarState.getInterpolatedBob(cameraEntityPartialTicks);
    } else {
      cameraState.entityRenderState.isPlayer = false;
    } 
    cameraState.hudFov = this.hudFov;
  }
  
  private void tickFov() {
    float targetFovModifier;
    Entity entity = this.minecraft.getCameraEntity();
    if (entity instanceof AbstractClientPlayer) {
      AbstractClientPlayer player = (AbstractClientPlayer)entity;
      Options options = this.minecraft.options;
      boolean firstPerson = options.getCameraType().isFirstPerson();
      float effectScale = options.fovEffectScale().get().floatValue();
      targetFovModifier = player.getFieldOfViewModifier(firstPerson, effectScale);
    } else {
      targetFovModifier = 1.0F;
    } 
    this.oldFovModifier = this.fovModifier;
    this.fovModifier += (targetFovModifier - this.fovModifier) * 0.5F;
    this.fovModifier = Mth.clamp(this.fovModifier, 0.1F, 1.5F);
  }
  
  private Matrix4f createProjectionMatrixForCulling() {
    float fovForCulling = Math.max(this.fov, (float)this.minecraft.options.fov().get());
    Matrix4f projection = new Matrix4f();
    return projection.perspective(fovForCulling * 0.017453292F, (float)this.minecraft.getWindow().getWidth() / (float)this.minecraft.getWindow().getHeight(), 0.05F, this.depthFar, RenderSystem.getDevice().getDeviceInfo().isZZeroToOne());
  }
  
  public Frustum getCullFrustum() {
    return this.cullFrustum;
  }
  
  private void prepareCullFrustum(Matrix4fc modelViewMatrix, Matrix4f projectionMatrixForCulling, Vec3 cameraPos) {
    if (this.capturedFrustum != null && !this.captureFrustum) {
      this.cullFrustum = this.capturedFrustum;
    } else {
      this.cullFrustum = new Frustum(modelViewMatrix, projectionMatrixForCulling);
      this.cullFrustum.prepare(cameraPos.x(), cameraPos.y(), cameraPos.z());
    } 
    if (this.captureFrustum) {
      this.capturedFrustum = this.cullFrustum;
      this.captureFrustum = false;
    } 
  }
  
  public Frustum getCapturedFrustum() {
    return this.capturedFrustum;
  }
  
  public void captureFrustum() {
    this.captureFrustum = true;
  }
  
  public void killFrustum() {
    this.capturedFrustum = null;
  }
  
  private float calculateFov(float partialTicks) {
    if (this.isPanoramicMode)
      return 90.0F; 
    float fov = (float)this.minecraft.options.fov().get() * Mth.lerp(partialTicks, this.oldFovModifier, this.fovModifier);
    return modifyFovBasedOnDeathOrFluid(partialTicks, fov);
  }
  
  private float calculateHudFov(float partialTicks) {
    return modifyFovBasedOnDeathOrFluid(partialTicks, 70.0F);
  }
  
  private float modifyFovBasedOnDeathOrFluid(float partialTicks, float fov) {
    Entity entity = this.entity;
    if (entity instanceof LivingEntity) {
      LivingEntity cameraEntity = (LivingEntity)entity;
      if (cameraEntity.isDeadOrDying()) {
        float duration = Math.min((float)cameraEntity.deathTime + partialTicks, 20.0F);
        fov /= (1.0F - 500.0F / (duration + 500.0F)) * 2.0F + 1.0F;
      } 
    } 
    FogType state = getFluidInCamera();
    if (state == FogType.LAVA || state == FogType.WATER) {
      float effectScale = this.minecraft.options.fovEffectScale().get().floatValue();
      fov *= Mth.lerp(effectScale, 1.0F, 0.85714287F);
    } 
    return fov;
  }
  
  private void alignWithEntity(float partialTicks) {
    assert false : "Decompilation failed at line #261 -> offsets [0]";
    assert false : "Decompilation failed at line #262 -> offsets [33]";
    assert false : "Decompilation failed at line #263 -> offsets [54]";
    assert false : "Decompilation failed at line #266 -> offsets [60]";
    assert false : "Decompilation failed at line #267 -> offsets [69]";
    assert false : "Decompilation failed at line #268 -> offsets [80]";
    assert false : "Decompilation failed at line #269 -> offsets [100]";
    assert false : "Decompilation failed at line #271 -> offsets [113]";
    assert false : "Decompilation failed at line #272 -> offsets [133]";
    assert false : "Decompilation failed at line #273 -> offsets [147]";
    assert false : "Decompilation failed at line #274 -> offsets [150]";
    assert false : "Decompilation failed at line #275 -> offsets [170]";
    assert false : "Decompilation failed at line #277 -> offsets [245]";
    assert false : "Decompilation failed at line #278 -> offsets [270]";
    assert false : "Decompilation failed at line #279 -> offsets [277]";
    assert false : "Decompilation failed at line #280 -> offsets [293]";
    assert false : "Decompilation failed at line #282 -> offsets [310]";
    assert false : "Decompilation failed at line #283 -> offsets [313]";
    assert false : "Decompilation failed at line #284 -> offsets [315]";
    assert false : "Decompilation failed at line #285 -> offsets [336]";
    assert false : "Decompilation failed at line #286 -> offsets [342]";
    assert false : "Decompilation failed at line #288 -> offsets [352]";
    assert false : "Decompilation failed at line #289 -> offsets [355]";
    assert false : "Decompilation failed at line #290 -> offsets [358]";
    assert false : "Decompilation failed at line #291 -> offsets [392]";
    assert false : "Decompilation failed at line #292 -> offsets [399]";
    assert false : "Decompilation failed at line #294 -> offsets [410]";
    assert false : "Decompilation failed at line #295 -> offsets [432]";
    assert false : "Decompilation failed at line #296 -> offsets [458]";
    assert false : "Decompilation failed at line #297 -> offsets [469]";
    assert false : "Decompilation failed at line #298 -> offsets [490]";
    assert false : "Decompilation failed at line #300 -> offsets [499]";
  }
  
  private float getMaxZoom(float cameraDist) {
    float jitterScale = 0.1F;
    for (int i = 0; i < 8; i++) {
      float offsetX = (float)((i & 0x1) * 2 - 1);
      float offsetY = (float)((i >> 1 & 0x1) * 2 - 1);
      float offsetZ = (float)((i >> 2 & 0x1) * 2 - 1);
      Vec3 from = this.position.add((double)(offsetX * 0.1F), (double)(offsetY * 0.1F), (double)(offsetZ * 0.1F));
      Vec3 to = from.add(new Vec3((Vector3fc)this.forwards).scale((double)-cameraDist));
      HitResult hitResult = this.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this.entity));
      if (hitResult.getType() != HitResult.Type.MISS) {
        float distSq = (float)hitResult.getLocation().distanceToSqr(this.position);
        if (distSq < Mth.square(cameraDist))
          cameraDist = Mth.sqrt(distSq); 
      } 
    } 
    return cameraDist;
  }
  
  public boolean isPanoramicMode() {
    return this.isPanoramicMode;
  }
  
  public float getFov() {
    return this.fov;
  }
  
  private void setupPerspective(float zNear, float zFar, float fov, float width, float height) {
    this.projection.setupPerspective(zNear, zFar, fov, width, height);
  }
  
  private void setupOrtho(float zNear, float zFar, float width, float height, boolean invertY) {
    this.projection.setupOrtho(zNear, zFar, width, height, invertY);
  }
  
  protected void move(float forwards, float up, float right) {
    Vector3f offset = new Vector3f(right, up, -forwards).rotate((Quaternionfc)this.rotation);
    setPosition(new Vec3(this.position.x + (double)offset.x, this.position.y + (double)offset.y, this.position.z + (double)offset.z));
  }
  
  protected void setRotation(float yRot, float xRot) {
    this.xRot = xRot;
    this.yRot = yRot;
    this.rotation.rotationYXZ(3.1415927F - yRot * 0.017453292F, -xRot * 0.017453292F, 0.0F);
    FORWARDS.rotate((Quaternionfc)this.rotation, this.forwards);
    UP.rotate((Quaternionfc)this.rotation, this.up);
    LEFT.rotate((Quaternionfc)this.rotation, this.left);
    this.matrixPropertiesDirty |= 0x3;
  }
  
  protected void setPosition(double x, double y, double z) {
    setPosition(new Vec3(x, y, z));
  }
  
  protected void setPosition(Vec3 position) {
    this.position = position;
    this.blockPosition.set(position.x, position.y, position.z);
  }
  
  public Vec3 position() {
    return this.position;
  }
  
  public BlockPos blockPosition() {
    return this.blockPosition;
  }
  
  public float xRot() {
    return this.xRot;
  }
  
  public float yRot() {
    return this.yRot;
  }
  
  public float yaw() {
    return Mth.wrapDegrees(yRot());
  }
  
  public Quaternionf rotation() {
    return this.rotation;
  }
  
  public Matrix4f getViewRotationMatrix(Matrix4f dest) {
    if ((this.matrixPropertiesDirty & 0x1) != 0) {
      Quaternionf inverseRotation = rotation().conjugate(new Quaternionf());
      this.cachedViewRotMatrix.rotation((Quaternionfc)inverseRotation);
      this.matrixPropertiesDirty &= 0xFFFFFFFE;
    } 
    return dest.set((Matrix4fc)this.cachedViewRotMatrix);
  }
  
  public Matrix4f getViewRotationProjectionMatrix(Matrix4f dest) {
    long projectionVersion = this.projection.getMatrixVersion();
    if ((this.matrixPropertiesDirty & 0x2) != 0 || this.lastProjectionVersion != this.projection.getMatrixVersion()) {
      getViewRotationMatrix(this.cachedViewRotMatrix);
      this.projection.getMatrix(this.cachedViewRotProjMatrix);
      this.cachedViewRotProjMatrix.mul((Matrix4fc)this.cachedViewRotMatrix);
      this.matrixPropertiesDirty &= 0xFFFFFFFD;
      this.lastProjectionVersion = projectionVersion;
    } 
    return dest.set((Matrix4fc)this.cachedViewRotProjMatrix);
  }
  
  public Entity entity() {
    return this.entity;
  }
  
  public void setEntity(Entity entity) {
    this.entity = entity;
  }
  
  public boolean isInitialized() {
    return this.initialized;
  }
  
  public boolean isDetached() {
    return this.detached;
  }
  
  public EnvironmentAttributeProbe attributeProbe() {
    return this.attributeProbe;
  }
  
  public NearPlane getNearPlane(float fov) {
    double aspectRatio = (double)this.projection.width() / (double)this.projection.height();
    double planeHeight = Math.tan((double)(fov * 0.017453292F) / 2.0D) * (double)this.projection.zNear();
    double planeWidth = planeHeight * aspectRatio;
    Vec3 forwardsVec3 = new Vec3((Vector3fc)this.forwards).scale((double)this.projection.zNear());
    Vec3 leftVec3 = new Vec3((Vector3fc)this.left).scale(planeWidth);
    Vec3 upVec3 = new Vec3((Vector3fc)this.up).scale(planeHeight);
    return new NearPlane(forwardsVec3, leftVec3, upVec3);
  }
  
  public FogType getFluidInCamera() {
    if (!this.initialized)
      return FogType.NONE; 
    FluidState fluidState1 = this.level.getFluidState(this.blockPosition);
    if (fluidState1.is(FluidTags.WATER) && 
      this.position.y < (double)((float)this.blockPosition.getY() + fluidState1.getHeight(this.level, this.blockPosition)))
      return FogType.WATER; 
    NearPlane plane = getNearPlane((float)this.minecraft.options.fov().get());
    List<Vec3> points = Arrays.asList(plane.forward, plane.getTopLeft(), plane.getTopRight(), plane.getBottomLeft(), plane.getBottomRight());
    for (Vec3 point : points) {
      Vec3 offsetPos = this.position.add(point);
      BlockPos checkPos = BlockPos.containing(offsetPos);
      FluidState fluidState = this.level.getFluidState(checkPos);
      if (fluidState.is(FluidTags.LAVA)) {
        if (offsetPos.y <= (double)(fluidState.getHeight(this.level, checkPos) + (float)checkPos.getY()))
          return FogType.LAVA; 
        continue;
      } 
      BlockState state = this.level.getBlockState(checkPos);
      if (state.is(Blocks.POWDER_SNOW))
        return FogType.POWDER_SNOW; 
    } 
    return FogType.NONE;
  }
  
  public Vector3fc forwardVector() {
    return (Vector3fc)this.forwards;
  }
  
  public Vector3fc panoramicForwards() {
    return (Vector3fc)this.panoramicForwards;
  }
  
  public Vector3fc upVector() {
    return (Vector3fc)this.up;
  }
  
  public Vector3fc leftVector() {
    return (Vector3fc)this.left;
  }
  
  public void reset() {
    this.level = null;
    this.entity = null;
    this.attributeProbe.reset();
    this.initialized = false;
  }
  
  public void setLevel(ClientLevel level) {
    this.level = level;
  }
  
  public void enablePanoramicMode() {
    this.isPanoramicMode = true;
    this.panoramicForwards.set((Vector3fc)this.forwards);
  }
  
  public void disablePanoramicMode() {
    this.isPanoramicMode = false;
  }
  
  public static class NearPlane {
    private final Vec3 forward;
    
    private final Vec3 left;
    
    private final Vec3 up;
    
    private NearPlane(Vec3 forward, Vec3 left, Vec3 up) {
      this.forward = forward;
      this.left = left;
      this.up = up;
    }
    
    public Vec3 getTopLeft() {
      return this.forward.add(this.up).add(this.left);
    }
    
    public Vec3 getTopRight() {
      return this.forward.add(this.up).subtract(this.left);
    }
    
    public Vec3 getBottomLeft() {
      return this.forward.subtract(this.up).add(this.left);
    }
    
    public Vec3 getBottomRight() {
      return this.forward.subtract(this.up).subtract(this.left);
    }
    
    public Vec3 getPointOnPlane(float x, float y) {
      return this.forward.add(this.up.scale((double)y)).subtract(this.left.scale((double)x));
    }
  }
}
