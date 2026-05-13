package net.minecraft.world.entity.animal.equine;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

public class Donkey extends AbstractChestedHorse {
  public Donkey(EntityType<? extends Donkey> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.DONKEY_AMBIENT;
  }
  
  protected SoundEvent getAngrySound() {
    return SoundEvents.DONKEY_ANGRY;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.DONKEY_DEATH;
  }
  
  protected SoundEvent getEatingSound() {
    return SoundEvents.DONKEY_EAT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.DONKEY_HURT;
  }
  
  public boolean canMate(Animal partner) {
    if (partner == this)
      return false; 
    if (partner instanceof Donkey || partner instanceof Horse)
      return (canParent() && ((AbstractHorse)partner).canParent()); 
    return false;
  }
  
  protected void playJumpSound() {
    playSound(SoundEvents.DONKEY_JUMP, 0.4F, 1.0F);
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    EntityType<? extends AbstractHorse> babyType = (partner instanceof Horse) ? EntityTypes.MULE : EntityTypes.DONKEY;
    AbstractHorse baby = babyType.create(level, EntitySpawnReason.BREEDING);
    if (baby != null)
      setOffspringAttributes(partner, baby); 
    return baby;
  }
}
