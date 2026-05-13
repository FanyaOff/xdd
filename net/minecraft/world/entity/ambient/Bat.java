package net.minecraft.world.entity.ambient;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Bat extends AmbientCreature {
  public static final float FLAP_LENGTH_SECONDS = 0.5F;
  
  public static final float TICKS_PER_FLAP = 10.0F;
  
  private static final EntityDataAccessor<Byte> DATA_ID_FLAGS = SynchedEntityData.defineId(Bat.class, EntityDataSerializers.BYTE);
  
  private static final int FLAG_RESTING = 1;
  
  private static final TargetingConditions BAT_RESTING_TARGETING = TargetingConditions.forNonCombat().range(4.0D);
  
  private static final byte DEFAULT_FLAGS = 0;
  
  public final AnimationState flyAnimationState = new AnimationState();
  
  public final AnimationState restAnimationState = new AnimationState();
  
  private BlockPos targetPosition;
  
  public Bat(EntityType<? extends Bat> type, Level level) {
    super((EntityType)type, level);
    if (!level.isClientSide())
      setResting(true); 
  }
  
  public boolean isFlapping() {
    return (!isResting() && (float)this.tickCount % 10.0F == 0.0F);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ID_FLAGS, Byte.valueOf((byte)0));
  }
  
  protected float getSoundVolume() {
    return 0.1F;
  }
  
  public float getVoicePitch() {
    return super.getVoicePitch() * 0.95F;
  }
  
  public SoundEvent getAmbientSound() {
    if (isResting() && this.random.nextInt(4) != 0)
      return null; 
    return SoundEvents.BAT_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.BAT_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.BAT_DEATH;
  }
  
  public boolean isPushable() {
    return false;
  }
  
  protected void doPush(Entity entity) {}
  
  protected void pushEntities() {}
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 6.0D);
  }
  
  public boolean isResting() {
    return ((this.entityData.get(DATA_ID_FLAGS) & 0x1) != 0);
  }
  
  public void setResting(boolean value) {
    byte current = this.entityData.get(DATA_ID_FLAGS);
    if (value) {
      this.entityData.set(DATA_ID_FLAGS, Byte.valueOf((byte)(current | 0x1)));
    } else {
      this.entityData.set(DATA_ID_FLAGS, Byte.valueOf((byte)(current & 0xFFFFFFFE)));
    } 
  }
  
  public void tick() {
    super.tick();
    if (isResting()) {
      setDeltaMovement(Vec3.ZERO);
      setPosRaw(getX(), (double)Mth.floor(getY()) + 1.0D - (double)getBbHeight(), getZ());
    } else {
      setDeltaMovement(getDeltaMovement().multiply(1.0D, 0.6D, 1.0D));
    } 
    setupAnimationStates();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    super.customServerAiStep(level);
    BlockPos pos = blockPosition();
    BlockPos above = pos.above();
    if (isResting()) {
      boolean isSilent = isSilent();
      if (level.getBlockState(above).isRedstoneConductor(level, pos)) {
        if (this.random.nextInt(200) == 0)
          this.yHeadRot = (float)this.random.nextInt(360); 
        if (level.getNearestPlayer(BAT_RESTING_TARGETING, this) != null) {
          setResting(false);
          if (!isSilent)
            level.levelEvent(null, 1025, pos, 0); 
        } 
      } else {
        setResting(false);
        if (!isSilent)
          level.levelEvent(null, 1025, pos, 0); 
      } 
    } else {
      if (this.targetPosition != null && (!level.isEmptyBlock(this.targetPosition) || this.targetPosition.getY() <= level.getMinY()))
        this.targetPosition = null; 
      if (this.targetPosition == null || this.random.nextInt(30) == 0 || this.targetPosition.closerToCenterThan(position(), 2.0D))
        this.targetPosition = BlockPos.containing(getX() + (double)this.random.nextInt(7) - (double)this.random.nextInt(7), getY() + (double)this.random.nextInt(6) - 2.0D, getZ() + (double)this.random.nextInt(7) - (double)this.random.nextInt(7)); 
      double dx = (double)this.targetPosition.getX() + 0.5D - getX();
      double dy = (double)this.targetPosition.getY() + 0.1D - getY();
      double dz = (double)this.targetPosition.getZ() + 0.5D - getZ();
      Vec3 movement = getDeltaMovement();
      Vec3 newMovement = movement.add((
          Math.signum(dx) * 0.5D - movement.x) * 0.10000000149011612D, (
          Math.signum(dy) * 0.699999988079071D - movement.y) * 0.10000000149011612D, (
          Math.signum(dz) * 0.5D - movement.z) * 0.10000000149011612D);
      setDeltaMovement(newMovement);
      float yRotD = (float)(Mth.atan2(newMovement.z, newMovement.x) * 57.2957763671875D) - 90.0F;
      float rotDiff = Mth.wrapDegrees(yRotD - getYRot());
      this.zza = 0.5F;
      setYRot(getYRot() + rotDiff);
      if (this.random.nextInt(100) == 0 && level.getBlockState(above).isRedstoneConductor(level, above))
        setResting(true); 
    } 
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.EVENTS;
  }
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}
  
  public boolean isIgnoringBlockTriggers() {
    return true;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableTo(level, source))
      return false; 
    if (isResting())
      setResting(false); 
    return super.hurtServer(level, source, damage);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.entityData.set(DATA_ID_FLAGS, Byte.valueOf(input.getByteOr("BatFlags", (byte)0)));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putByte("BatFlags", this.entityData.get(DATA_ID_FLAGS).byteValue());
  }
  
  public static boolean checkBatSpawnRules(EntityType<Bat> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    if (pos.getY() >= level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, pos).getY())
      return false; 
    if (random.nextBoolean())
      return false; 
    if (level.getMaxLocalRawBrightness(pos) > random.nextInt(4))
      return false; 
    if (!level.getBlockState(pos.below()).is(BlockTags.BATS_SPAWNABLE_ON))
      return false; 
    return checkMobSpawnRules(type, level, spawnReason, pos, random);
  }
  
  private void setupAnimationStates() {
    if (isResting()) {
      this.flyAnimationState.stop();
      this.restAnimationState.startIfStopped(this.tickCount);
    } else {
      this.restAnimationState.stop();
      this.flyAnimationState.startIfStopped(this.tickCount);
    } 
  }
}
