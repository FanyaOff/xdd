package net.minecraft.world.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.ClimbOnTopOfPowderSnowGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Endermite extends Monster {
  private static final int MAX_LIFE = 2400;
  
  private static final int DEFAULT_LIFE = 0;
  
  private int life = 0;
  
  public Endermite(EntityType<? extends Endermite> type, Level level) {
    super((EntityType)type, level);
    this.xpReward = 3;
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new FloatGoal(this));
    this.goalSelector.addGoal(1, new ClimbOnTopOfPowderSnowGoal(this, level()));
    this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, false));
    this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[0]).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 8.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.25D)
      .add(Attributes.ATTACK_DAMAGE, 2.0D);
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.EVENTS;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.ENDERMITE_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ENDERMITE_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ENDERMITE_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.ENDERMITE_STEP, 0.15F, 1.0F);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.life = input.getIntOr("Lifetime", 0);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Lifetime", this.life);
  }
  
  public void tick() {
    this.yBodyRot = getYRot();
    super.tick();
  }
  
  public void setYBodyRot(float yBodyRot) {
    setYRot(yBodyRot);
    super.setYBodyRot(yBodyRot);
  }
  
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide()) {
      for (int i = 0; i < 2; i++)
        level().addParticle(ParticleTypes.PORTAL, getRandomX(0.5D), getRandomY(), getRandomZ(0.5D), (this.random.nextDouble() - 0.5D) * 2.0D, -this.random.nextDouble(), (this.random.nextDouble() - 0.5D) * 2.0D); 
    } else {
      if (!isPersistenceRequired())
        this.life++; 
      if (this.life >= 2400)
        discard(); 
    } 
  }
  
  public static boolean checkEndermiteSpawnRules(EntityType<Endermite> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    if (!checkAnyLightMonsterSpawnRules(type, level, spawnReason, pos, random))
      return false; 
    if (EntitySpawnReason.isSpawner(spawnReason))
      return true; 
    Player nearestPlayer = level.getNearestPlayer((double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, 5.0D, true);
    return (nearestPlayer == null);
  }
}
