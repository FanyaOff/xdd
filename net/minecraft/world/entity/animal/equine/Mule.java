package net.minecraft.world.entity.animal.equine;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;

public class Mule extends AbstractChestedHorse {
  public Mule(EntityType<? extends Mule> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.MULE_AMBIENT;
  }
  
  protected SoundEvent getAngrySound() {
    return SoundEvents.MULE_ANGRY;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.MULE_DEATH;
  }
  
  protected SoundEvent getEatingSound() {
    return SoundEvents.MULE_EAT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.MULE_HURT;
  }
  
  protected void playJumpSound() {
    playSound(SoundEvents.MULE_JUMP, 0.4F, 1.0F);
  }
  
  protected void playChestEquipsSound() {
    playSound(SoundEvents.MULE_CHEST, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.MULE.create(level, EntitySpawnReason.BREEDING);
  }
}
