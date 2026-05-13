package net.minecraft.world.entity.animal.squid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class GlowSquid extends Squid {
  private static final EntityDataAccessor<Integer> DATA_DARK_TICKS_REMAINING = SynchedEntityData.defineId(GlowSquid.class, EntityDataSerializers.INT);
  
  private static final int DEFAULT_DARK_TICKS_REMAINING = 0;
  
  public GlowSquid(EntityType<? extends GlowSquid> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected ParticleOptions getInkParticle() {
    return ParticleTypes.GLOW_SQUID_INK;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_DARK_TICKS_REMAINING, Integer.valueOf(0));
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.GLOW_SQUID.create(level, EntitySpawnReason.BREEDING);
  }
  
  protected SoundEvent getSquirtSound() {
    return SoundEvents.GLOW_SQUID_SQUIRT;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.GLOW_SQUID_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.GLOW_SQUID_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.GLOW_SQUID_DEATH;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("DarkTicksRemaining", getDarkTicksRemaining());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setDarkTicks(input.getIntOr("DarkTicksRemaining", 0));
  }
  
  public void aiStep() {
    super.aiStep();
    int darkTicks = getDarkTicksRemaining();
    if (darkTicks > 0)
      setDarkTicks(darkTicks - 1); 
    level().addParticle(ParticleTypes.GLOW, getRandomX(0.6D), getRandomY(), getRandomZ(0.6D), 0.0D, 0.0D, 0.0D);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean hurt = super.hurtServer(level, source, damage);
    if (hurt)
      setDarkTicks(100); 
    return hurt;
  }
  
  private void setDarkTicks(int ticks) {
    this.entityData.set(DATA_DARK_TICKS_REMAINING, Integer.valueOf(ticks));
  }
  
  public int getDarkTicksRemaining() {
    return this.entityData.get(DATA_DARK_TICKS_REMAINING);
  }
  
  public static boolean checkGlowSquidSpawnRules(EntityType<? extends LivingEntity> type, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (pos.getY() <= level.getSeaLevel() - 33 && level.getRawBrightness(pos, 0) == 0 && level.getBlockState(pos).is(Blocks.WATER));
  }
}
