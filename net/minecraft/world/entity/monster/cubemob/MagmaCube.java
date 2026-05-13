package net.minecraft.world.entity.monster.cubemob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

public class MagmaCube extends AbstractCubeMob implements Enemy {
  public MagmaCube(EntityType<? extends MagmaCube> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(2, new AbstractCubeMob.CubeMobAttackGoal(this));
  }
  
  protected void addTargetingGoals() {
    this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target, level) -> (Math.abs(target.getY() - getY()) <= 4.0D)));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.20000000298023224D);
  }
  
  public static boolean checkMagmaCubeSpawnRules(EntityType<MagmaCube> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getDifficulty() != Difficulty.PEACEFUL);
  }
  
  public void setSize(int size, boolean updateHealth) {
    super.setSize(size, updateHealth);
    int actualSize = this.entityData.get(ID_SIZE);
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((double)actualSize);
    getAttribute(Attributes.ARMOR).setBaseValue((double)(size * 3));
    this.xpReward = actualSize;
  }
  
  public float getLightLevelDependentMagicValue() {
    return 1.0F;
  }
  
  protected ParticleOptions getParticleType() {
    return ParticleTypes.FLAME;
  }
  
  public boolean isOnFire() {
    return false;
  }
  
  protected int getJumpDelay() {
    return super.getJumpDelay() * 4;
  }
  
  protected void decreaseSquish() {
    this.targetSquish *= 0.9F;
  }
  
  public void jumpFromGround() {
    Vec3 movement = getDeltaMovement();
    float sizeJumpBoostPower = (float)getSize() * 0.1F;
    setDeltaMovement(movement.x, (double)(getJumpPower() + sizeJumpBoostPower), movement.z);
    this.needsSync = true;
  }
  
  protected void jumpInLiquid(TagKey<Fluid> type) {
    if (type == FluidTags.LAVA) {
      Vec3 movement = getDeltaMovement();
      setDeltaMovement(movement.x, (double)(0.22F + (float)getSize() * 0.05F), movement.z);
      this.needsSync = true;
    } else {
      super.jumpInLiquid(type);
    } 
  }
  
  protected boolean isDealsDamage() {
    return isEffectiveAi();
  }
  
  protected float getAttackDamage() {
    return super.getAttackDamage() + 2.0F;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isTiny())
      return SoundEvents.MAGMA_CUBE_HURT_SMALL; 
    return SoundEvents.MAGMA_CUBE_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    if (isTiny())
      return SoundEvents.MAGMA_CUBE_DEATH_SMALL; 
    return SoundEvents.MAGMA_CUBE_DEATH;
  }
  
  protected SoundEvent getSquishSound() {
    if (isTiny())
      return SoundEvents.MAGMA_CUBE_SQUISH_SMALL; 
    return SoundEvents.MAGMA_CUBE_SQUISH;
  }
  
  protected SoundEvent getJumpSound() {
    return SoundEvents.MAGMA_CUBE_JUMP;
  }
  
  protected boolean canBeABaby() {
    return false;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(false); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
}
