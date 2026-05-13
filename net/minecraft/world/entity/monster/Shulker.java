package net.minecraft.world.entity.monster;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class Shulker extends AbstractGolem implements Enemy {
  private static final Identifier COVERED_ARMOR_MODIFIER_ID = Identifier.withDefaultNamespace("covered");
  
  private static final AttributeModifier COVERED_ARMOR_MODIFIER = new AttributeModifier(COVERED_ARMOR_MODIFIER_ID, 20.0D, AttributeModifier.Operation.ADD_VALUE);
  
  protected static final EntityDataAccessor<Direction> DATA_ATTACH_FACE_ID = SynchedEntityData.defineId(Shulker.class, EntityDataSerializers.DIRECTION);
  
  protected static final EntityDataAccessor<Byte> DATA_PEEK_ID = SynchedEntityData.defineId(Shulker.class, EntityDataSerializers.BYTE);
  
  protected static final EntityDataAccessor<Byte> DATA_COLOR_ID = SynchedEntityData.defineId(Shulker.class, EntityDataSerializers.BYTE);
  
  private static final int TELEPORT_STEPS = 6;
  
  private static final byte NO_COLOR = 16;
  
  private static final byte DEFAULT_COLOR = 16;
  
  private static final int MAX_TELEPORT_DISTANCE = 8;
  
  private static final int OTHER_SHULKER_SCAN_RADIUS = 8;
  
  private static final int OTHER_SHULKER_LIMIT = 5;
  
  private static final float PEEK_PER_TICK = 0.05F;
  
  private static final byte DEFAULT_PEEK = 0;
  
  private static final Direction DEFAULT_ATTACH_FACE = Direction.DOWN;
  
  private static final Vector3fc FORWARD = Direction.SOUTH.getUnitVec3f();
  
  private static final float MAX_SCALE = 3.0F;
  
  private float currentPeekAmountO;
  
  private float currentPeekAmount;
  
  private BlockPos clientOldAttachPosition;
  
  private int clientSideTeleportInterpolation;
  
  private static final float MAX_LID_OPEN = 1.0F;
  
  public Shulker(EntityType<? extends Shulker> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F, 0.02F, true));
    this.goalSelector.addGoal(4, new ShulkerAttackGoal());
    this.goalSelector.addGoal(7, new ShulkerPeekGoal());
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[] { getClass() }).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(2, new ShulkerNearestAttackGoal(this));
    this.targetSelector.addGoal(3, new ShulkerDefenseAttackGoal(this));
  }
  
  private class ShulkerLookControl extends LookControl {
    public ShulkerLookControl(Mob mob) {
      super(mob);
    }
    
    protected void clampHeadRotationToBody() {}
    
    protected Optional<Float> getYRotD() {
      Direction attachFace = Shulker.this.getAttachFace().getOpposite();
      Vector3f forward = attachFace.getRotation().transform(new Vector3f(Shulker.FORWARD));
      Vec3i upNormal = attachFace.getUnitVec3i();
      Vector3f right = new Vector3f((float)upNormal.getX(), (float)upNormal.getY(), (float)upNormal.getZ());
      right.cross((Vector3fc)forward);
      double xd = this.wantedX - this.mob.getX();
      double yd = this.wantedY - this.mob.getEyeY();
      double zd = this.wantedZ - this.mob.getZ();
      Vector3f out = new Vector3f((float)xd, (float)yd, (float)zd);
      float deltaRight = right.dot((Vector3fc)out);
      float deltaForward = forward.dot((Vector3fc)out);
      return (Math.abs(deltaRight) > 1.0E-5F || Math.abs(deltaForward) > 1.0E-5F) ? Optional.<Float>of(Float.valueOf((float)(Mth.atan2((double)-deltaRight, (double)deltaForward) * 57.2957763671875D))) : Optional.<Float>empty();
    }
    
    protected Optional<Float> getXRotD() {
      return Optional.of(Float.valueOf(0.0F));
    }
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.HOSTILE;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.SHULKER_AMBIENT;
  }
  
  public void playAmbientSound() {
    if (!isClosed())
      super.playAmbientSound(); 
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.SHULKER_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isClosed())
      return SoundEvents.SHULKER_HURT_CLOSED; 
    return SoundEvents.SHULKER_HURT;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ATTACH_FACE_ID, DEFAULT_ATTACH_FACE);
    entityData.define(DATA_PEEK_ID, Byte.valueOf((byte)0));
    entityData.define(DATA_COLOR_ID, Byte.valueOf((byte)16));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 30.0D);
  }
  
  protected BodyRotationControl createBodyControl() {
    return new ShulkerBodyRotationControl(this);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setAttachFace(input.<Direction>read("AttachFace", Direction.LEGACY_ID_CODEC).orElse(DEFAULT_ATTACH_FACE));
    this.entityData.set(DATA_PEEK_ID, Byte.valueOf(input.getByteOr("Peek", (byte)0)));
    this.entityData.set(DATA_COLOR_ID, Byte.valueOf(input.getByteOr("Color", (byte)16)));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("AttachFace", Direction.LEGACY_ID_CODEC, getAttachFace());
    output.putByte("Peek", this.entityData.get(DATA_PEEK_ID).byteValue());
    output.putByte("Color", this.entityData.get(DATA_COLOR_ID).byteValue());
  }
  
  public void tick() {
    super.tick();
    if (!level().isClientSide() && !isPassenger() && !canStayAt(blockPosition(), getAttachFace()))
      findNewAttachment(); 
    if (updatePeekAmount())
      onPeekAmountChange(); 
    if (level().isClientSide())
      if (this.clientSideTeleportInterpolation > 0) {
        this.clientSideTeleportInterpolation--;
      } else {
        this.clientOldAttachPosition = null;
      }  
  }
  
  private void findNewAttachment() {
    Direction attachmentDirection = findAttachableSurface(blockPosition());
    if (attachmentDirection != null) {
      setAttachFace(attachmentDirection);
    } else {
      teleportSomewhere();
    } 
  }
  
  protected AABB makeBoundingBox(Vec3 position) {
    float physPeek = getPhysicalPeek(this.currentPeekAmount);
    Direction direction = getAttachFace().getOpposite();
    return getProgressAabb(getScale(), direction, physPeek, position);
  }
  
  private static float getPhysicalPeek(float amount) {
    return 0.5F - Mth.sin((double)((0.5F + amount) * 3.1415927F)) * 0.5F;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    EntityDimensions dimension = super.getDefaultDimensions(pose);
    if (this.currentPeekAmount > 0.0F) {
      float heightScaleFactor = 1.0F + this.currentPeekAmount;
      return dimension.scale(1.0F, heightScaleFactor);
    } 
    return dimension;
  }
  
  private boolean updatePeekAmount() {
    this.currentPeekAmountO = this.currentPeekAmount;
    float targetPeekAmount = (float)getRawPeekAmount() * 0.01F;
    if (this.currentPeekAmount == targetPeekAmount)
      return false; 
    if (this.currentPeekAmount > targetPeekAmount) {
      this.currentPeekAmount = Mth.clamp(this.currentPeekAmount - 0.05F, targetPeekAmount, 1.0F);
    } else {
      this.currentPeekAmount = Mth.clamp(this.currentPeekAmount + 0.05F, 0.0F, targetPeekAmount);
    } 
    return true;
  }
  
  private void onPeekAmountChange() {
    reapplyPosition();
    refreshDimensions();
    float physicalPeek = getPhysicalPeek(this.currentPeekAmount);
    float physicalPeekOld = getPhysicalPeek(this.currentPeekAmountO);
    Direction direction = getAttachFace().getOpposite();
    float push = (physicalPeek - physicalPeekOld) * getScale();
    if (push <= 0.0F)
      return; 
    List<Entity> entities = level().getEntities(this, getProgressDeltaAabb(getScale(), direction, physicalPeekOld, physicalPeek, position()), EntitySelector.NO_SPECTATORS.and(e -> !e.isPassengerOfSameVehicle(this)));
    for (Entity entity : entities) {
      if (!(entity instanceof Shulker) && !entity.noPhysics)
        entity.move(MoverType.SHULKER, new Vec3(
              (double)(push * (float)direction.getStepX()), 
              (double)(push * (float)direction.getStepY()), 
              (double)(push * (float)direction.getStepZ()))); 
    } 
  }
  
  public static AABB getProgressAabb(float size, Direction direction, float progressTo, Vec3 position) {
    return getProgressDeltaAabb(size, direction, -1.0F, progressTo, position);
  }
  
  public static AABB getProgressDeltaAabb(float size, Direction direction, float progressFrom, float progressTo, Vec3 position) {
    AABB boundsAtBottomCenter = new AABB((double)-size * 0.5D, 0.0D, (double)-size * 0.5D, (double)size * 0.5D, (double)size, (double)size * 0.5D);
    double maxMovement = (double)Math.max(progressFrom, progressTo);
    double minMovement = (double)Math.min(progressFrom, progressTo);
    AABB aabb = boundsAtBottomCenter.expandTowards(
        (double)direction.getStepX() * maxMovement * (double)size, 
        (double)direction.getStepY() * maxMovement * (double)size, 
        (double)direction.getStepZ() * maxMovement * (double)size)
      .contract(
        (double)-direction.getStepX() * (1.0D + minMovement) * (double)size, 
        (double)-direction.getStepY() * (1.0D + minMovement) * (double)size, 
        (double)-direction.getStepZ() * (1.0D + minMovement) * (double)size);
    return aabb.move(position.x, position.y, position.z);
  }
  
  public boolean startRiding(Entity entity, boolean force, boolean sendEventAndTriggers) {
    if (level().isClientSide()) {
      this.clientOldAttachPosition = null;
      this.clientSideTeleportInterpolation = 0;
    } 
    setAttachFace(Direction.DOWN);
    return super.startRiding(entity, force, sendEventAndTriggers);
  }
  
  public void stopRiding() {
    super.stopRiding();
    if (level().isClientSide())
      this.clientOldAttachPosition = blockPosition(); 
    this.yBodyRotO = 0.0F;
    this.yBodyRot = 0.0F;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    setYRot(0.0F);
    this.yHeadRot = getYRot();
    setOldPosAndRot();
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public void move(MoverType moverType, Vec3 delta) {
    if (moverType == MoverType.SHULKER_BOX) {
      teleportSomewhere();
    } else {
      super.move(moverType, delta);
    } 
  }
  
  public Vec3 getDeltaMovement() {
    return Vec3.ZERO;
  }
  
  public void setDeltaMovement(Vec3 deltaMovement) {}
  
  public void setPos(double x, double y, double z) {
    BlockPos oldPos = blockPosition();
    if (isPassenger()) {
      super.setPos(x, y, z);
    } else {
      super.setPos((double)Mth.floor(x) + 0.5D, (double)Mth.floor(y + 0.5D), (double)Mth.floor(z) + 0.5D);
    } 
    if (this.tickCount == 0)
      return; 
    BlockPos pos = blockPosition();
    if (!pos.equals(oldPos)) {
      this.entityData.set(DATA_PEEK_ID, Byte.valueOf((byte)0));
      this.needsSync = true;
      if (level().isClientSide() && !isPassenger() && !pos.equals(this.clientOldAttachPosition)) {
        this.clientOldAttachPosition = oldPos;
        this.clientSideTeleportInterpolation = 6;
        this.xOld = getX();
        this.yOld = getY();
        this.zOld = getZ();
      } 
    } 
  }
  
  protected Direction findAttachableSurface(BlockPos target) {
    for (Direction direction : Direction.values()) {
      if (canStayAt(target, direction))
        return direction; 
    } 
    return null;
  }
  
  private boolean canStayAt(BlockPos target, Direction face) {
    if (isPositionBlocked(target))
      return false; 
    Direction oppositeFace = face.getOpposite();
    if (!level().loadedAndEntityCanStandOnFace(target.relative(face), this, oppositeFace))
      return false; 
    AABB fullyOpened = getProgressAabb(getScale(), oppositeFace, 1.0F, Vec3.atBottomCenterOf(target)).deflate(1.0E-6D);
    return level().noCollision(this, fullyOpened);
  }
  
  private boolean isPositionBlocked(BlockPos target) {
    BlockState state = level().getBlockState(target);
    if (state.isAir())
      return false; 
    boolean movingPistonInOurCurrentPosition = (state.is(Blocks.MOVING_PISTON) && target.equals(blockPosition()));
    return !movingPistonInOurCurrentPosition;
  }
  
  protected boolean teleportSomewhere() {
    if (isNoAi() || !isAlive())
      return false; 
    BlockPos current = blockPosition();
    for (int attempt = 0; attempt < 5; attempt++) {
      BlockPos target = current.offset(
          Mth.randomBetweenInclusive(this.random, -8, 8), 
          Mth.randomBetweenInclusive(this.random, -8, 8), 
          Mth.randomBetweenInclusive(this.random, -8, 8));
      if (target.getY() > level().getMinY() && level().isEmptyBlock(target) && level().getWorldBorder().isWithinBounds(target) && level().noCollision(this, new AABB(target).deflate(1.0E-6D))) {
        Direction attachmentDirection = findAttachableSurface(target);
        if (attachmentDirection != null) {
          unRide();
          setAttachFace(attachmentDirection);
          playSound(SoundEvents.SHULKER_TELEPORT, 1.0F, 1.0F);
          setPos((double)target.getX() + 0.5D, (double)target.getY(), (double)target.getZ() + 0.5D);
          level().gameEvent(GameEvent.TELEPORT, current, GameEvent.Context.of(this));
          this.entityData.set(DATA_PEEK_ID, Byte.valueOf((byte)0));
          setTarget(null);
          return true;
        } 
      } 
    } 
    return false;
  }
  
  public InterpolationHandler getInterpolation() {
    return null;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isClosed()) {
      Entity directEntity = source.getDirectEntity();
      if (directEntity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow)
        return false; 
    } 
    if (super.hurtServer(level, source, damage)) {
      if ((double)getHealth() < (double)getMaxHealth() * 0.5D && this.random.nextInt(4) == 0) {
        teleportSomewhere();
      } else if (source.is(DamageTypeTags.IS_PROJECTILE)) {
        Entity directEntity = source.getDirectEntity();
        if (directEntity != null && directEntity.is(EntityTypes.SHULKER_BULLET))
          hitByShulkerBullet(); 
      } 
      return true;
    } 
    return false;
  }
  
  private boolean isClosed() {
    return (getRawPeekAmount() == 0);
  }
  
  private void hitByShulkerBullet() {
    Vec3 oldPosition = position();
    AABB oldAabb = getBoundingBox();
    if (isClosed() || !teleportSomewhere())
      return; 
    int shulkerCount = level().getEntities((EntityTypeTest)EntityTypes.SHULKER, oldAabb.inflate(8.0D), Entity::isAlive).size();
    float failureChance = (float)(shulkerCount - 1) / 5.0F;
    if (level().getRandom().nextFloat() < failureChance)
      return; 
    Shulker baby = EntityTypes.SHULKER.create(level(), EntitySpawnReason.BREEDING);
    if (baby != null) {
      baby.setVariant(getVariant());
      baby.snapTo(oldPosition);
      level().addFreshEntity(baby);
    } 
  }
  
  public boolean canBeCollidedWith(Entity other) {
    return isAlive();
  }
  
  public Direction getAttachFace() {
    return this.entityData.<Direction>get(DATA_ATTACH_FACE_ID);
  }
  
  private void setAttachFace(Direction attachmentDirection) {
    this.entityData.set(DATA_ATTACH_FACE_ID, attachmentDirection);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_ATTACH_FACE_ID.equals(accessor))
      setBoundingBox(makeBoundingBox()); 
    super.onSyncedDataUpdated(accessor);
  }
  
  private int getRawPeekAmount() {
    return this.entityData.get(DATA_PEEK_ID);
  }
  
  private void setRawPeekAmount(int amount) {
    if (!level().isClientSide()) {
      getAttribute(Attributes.ARMOR).removeModifier(COVERED_ARMOR_MODIFIER_ID);
      if (amount == 0) {
        getAttribute(Attributes.ARMOR).addPermanentModifier(COVERED_ARMOR_MODIFIER);
        playSound(SoundEvents.SHULKER_CLOSE, 1.0F, 1.0F);
        gameEvent(GameEvent.CONTAINER_CLOSE);
      } else {
        playSound(SoundEvents.SHULKER_OPEN, 1.0F, 1.0F);
        gameEvent(GameEvent.CONTAINER_OPEN);
      } 
    } 
    this.entityData.set(DATA_PEEK_ID, Byte.valueOf((byte)amount));
  }
  
  public float getClientPeekAmount(float a) {
    return Mth.lerp(a, this.currentPeekAmountO, this.currentPeekAmount);
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    this.yBodyRot = 0.0F;
    this.yBodyRotO = 0.0F;
  }
  
  public int getMaxHeadXRot() {
    return 180;
  }
  
  public int getMaxHeadYRot() {
    return 180;
  }
  
  public void push(Entity entity) {}
  
  public Vec3 getRenderPosition(float a) {
    if (this.clientOldAttachPosition == null || this.clientSideTeleportInterpolation <= 0)
      return null; 
    double scale = (double)((float)this.clientSideTeleportInterpolation - a) / 6.0D;
    scale *= scale;
    scale *= (double)getScale();
    BlockPos currentPos = blockPosition();
    double ox = (double)(currentPos.getX() - this.clientOldAttachPosition.getX()) * scale;
    double oy = (double)(currentPos.getY() - this.clientOldAttachPosition.getY()) * scale;
    double oz = (double)(currentPos.getZ() - this.clientOldAttachPosition.getZ()) * scale;
    return new Vec3(-ox, -oy, -oz);
  }
  
  protected float sanitizeScale(float scale) {
    return Math.min(scale, 3.0F);
  }
  
  private static class ShulkerBodyRotationControl extends BodyRotationControl {
    public ShulkerBodyRotationControl(Mob mob) {
      super(mob);
    }
    
    public void clientTick() {}
  }
  
  private class ShulkerPeekGoal extends Goal {
    private int peekTime;
    
    public boolean canUse() {
      return (Shulker.this.getTarget() == null && Shulker.this.random.nextInt(reducedTickDelay(40)) == 0 && Shulker.this.canStayAt(Shulker.this.blockPosition(), Shulker.this.getAttachFace()));
    }
    
    public boolean canContinueToUse() {
      return (Shulker.this.getTarget() == null && this.peekTime > 0);
    }
    
    public void start() {
      this.peekTime = adjustedTickDelay(20 * (1 + Shulker.this.random.nextInt(3)));
      Shulker.this.setRawPeekAmount(30);
    }
    
    public void stop() {
      if (Shulker.this.getTarget() == null)
        Shulker.this.setRawPeekAmount(0); 
    }
    
    public void tick() {
      this.peekTime--;
    }
  }
  
  private class ShulkerAttackGoal extends Goal {
    private int attackTime;
    
    public ShulkerAttackGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      LivingEntity target = Shulker.this.getTarget();
      if (target == null || !target.isAlive())
        return false; 
      if (Shulker.this.level().getDifficulty() == Difficulty.PEACEFUL)
        return false; 
      return true;
    }
    
    public void start() {
      this.attackTime = 20;
      Shulker.this.setRawPeekAmount(100);
    }
    
    public void stop() {
      Shulker.this.setRawPeekAmount(0);
    }
    
    public boolean requiresUpdateEveryTick() {
      return true;
    }
    
    public void tick() {
      if (Shulker.this.level().getDifficulty() == Difficulty.PEACEFUL)
        return; 
      this.attackTime--;
      LivingEntity target = Shulker.this.getTarget();
      if (target == null)
        return; 
      Shulker.this.getLookControl().setLookAt(target, 180.0F, 180.0F);
      double distance = Shulker.this.distanceToSqr(target);
      if (distance < 400.0D) {
        if (this.attackTime <= 0) {
          this.attackTime = 20 + Shulker.this.random.nextInt(10) * 20 / 2;
          Shulker.this.level().addFreshEntity(new ShulkerBullet(Shulker.this.level(), Shulker.this, target, Shulker.this.getAttachFace().getAxis()));
          Shulker.this.playSound(SoundEvents.SHULKER_SHOOT, 2.0F, (Shulker.this.random.nextFloat() - Shulker.this.random.nextFloat()) * 0.2F + 1.0F);
        } 
      } else {
        Shulker.this.setTarget(null);
      } 
      super.tick();
    }
  }
  
  private class ShulkerNearestAttackGoal extends NearestAttackableTargetGoal<Player> {
    public ShulkerNearestAttackGoal(Shulker mob) {
      super(mob, Player.class, true);
    }
    
    public boolean canUse() {
      if (Shulker.this.level().getDifficulty() == Difficulty.PEACEFUL)
        return false; 
      return super.canUse();
    }
    
    protected AABB getTargetSearchArea(double followDistance) {
      Direction attachFace = ((Shulker)this.mob).getAttachFace();
      if (attachFace.getAxis() == Direction.Axis.X)
        return this.mob.getBoundingBox().inflate(4.0D, followDistance, followDistance); 
      if (attachFace.getAxis() == Direction.Axis.Z)
        return this.mob.getBoundingBox().inflate(followDistance, followDistance, 4.0D); 
      return this.mob.getBoundingBox().inflate(followDistance, 4.0D, followDistance);
    }
  }
  
  private static class ShulkerDefenseAttackGoal extends NearestAttackableTargetGoal<LivingEntity> {
    public ShulkerDefenseAttackGoal(Shulker mob) {
      super(mob, LivingEntity.class, 10, true, false, (input, level) -> input instanceof Enemy);
    }
    
    public boolean canUse() {
      if (this.mob.getTeam() == null)
        return false; 
      return super.canUse();
    }
    
    protected AABB getTargetSearchArea(double followDistance) {
      Direction attachFace = ((Shulker)this.mob).getAttachFace();
      if (attachFace.getAxis() == Direction.Axis.X)
        return this.mob.getBoundingBox().inflate(4.0D, followDistance, followDistance); 
      if (attachFace.getAxis() == Direction.Axis.Z)
        return this.mob.getBoundingBox().inflate(followDistance, followDistance, 4.0D); 
      return this.mob.getBoundingBox().inflate(followDistance, 4.0D, followDistance);
    }
  }
  
  private void setVariant(Optional<DyeColor> color) {
    this.entityData.set(DATA_COLOR_ID, color.map(dyeColor -> (byte)dyeColor.getId()).orElse(Byte.valueOf((byte)16)));
  }
  
  public Optional<DyeColor> getVariant() {
    return Optional.ofNullable(getColor());
  }
  
  public DyeColor getColor() {
    byte color = this.entityData.get(DATA_COLOR_ID);
    if (color == 16 || color > 15)
      return null; 
    return DyeColor.byId(color);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.SHULKER_COLOR)
      return castComponentValue(type, getColor()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.SHULKER_COLOR);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.SHULKER_COLOR) {
      setVariant(Optional.of(Shulker.<DyeColor>castComponentValue(DataComponents.SHULKER_COLOR, value)));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
}
