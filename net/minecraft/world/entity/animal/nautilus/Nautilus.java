package net.minecraft.world.entity.animal.nautilus;

import java.util.Collection;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.level.Level;

public class Nautilus extends AbstractNautilus {
  private static final int NAUTILUS_TOTAL_AIR_SUPPLY = 300;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.NAUTILUS.getDimensions()
    .scale(0.5F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.5F, 0.0F));
  
  private static final Brain.Provider<Nautilus> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.ANGRY_AT, MemoryModuleType.ATTACK_TARGET_COOLDOWN), 


      
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_ADULT, SensorType.NEAREST_PLAYERS, SensorType.HURT_BY, SensorType.NAUTILUS_TEMPTATIONS), paramNautilus -> 





      
      NautilusAi.getActivities());
  
  public Nautilus(EntityType<? extends Nautilus> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected Brain<Nautilus> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Nautilus> getBrain() {
    return (Brain)super.getBrain();
  }
  
  public Nautilus getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Nautilus baby = EntityTypes.NAUTILUS.create(level, EntitySpawnReason.BREEDING);
    if (baby != null && 
      isTame()) {
      baby.setOwnerReference(getOwnerReference());
      baby.setTame(true, true);
    } 
    return baby;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("nautilusBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("nautilusActivityUpdate");
    NautilusAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  protected SoundEvent getAmbientSound() {
    if (isBaby())
      return isUnderWater() ? SoundEvents.BABY_NAUTILUS_AMBIENT : SoundEvents.BABY_NAUTILUS_AMBIENT_ON_LAND; 
    return isUnderWater() ? SoundEvents.NAUTILUS_AMBIENT : SoundEvents.NAUTILUS_AMBIENT_ON_LAND;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isBaby())
      return isUnderWater() ? SoundEvents.BABY_NAUTILUS_HURT : SoundEvents.BABY_NAUTILUS_HURT_ON_LAND; 
    return isUnderWater() ? SoundEvents.NAUTILUS_HURT : SoundEvents.NAUTILUS_HURT_ON_LAND;
  }
  
  protected SoundEvent getDeathSound() {
    if (isBaby())
      return isUnderWater() ? SoundEvents.BABY_NAUTILUS_DEATH : SoundEvents.BABY_NAUTILUS_DEATH_ON_LAND; 
    return isUnderWater() ? SoundEvents.NAUTILUS_DEATH : SoundEvents.NAUTILUS_DEATH_ON_LAND;
  }
  
  protected SoundEvent getDashSound() {
    return isUnderWater() ? SoundEvents.NAUTILUS_DASH : SoundEvents.NAUTILUS_DASH_ON_LAND;
  }
  
  protected SoundEvent getDashReadySound() {
    return isUnderWater() ? SoundEvents.NAUTILUS_DASH_READY : SoundEvents.NAUTILUS_DASH_READY_ON_LAND;
  }
  
  protected void playEatingSound() {
    SoundEvent nautilusEatSound = isBaby() ? SoundEvents.BABY_NAUTILUS_EAT : SoundEvents.NAUTILUS_EAT;
    makeSound(nautilusEatSound);
  }
  
  protected SoundEvent getSwimSound() {
    return isBaby() ? SoundEvents.BABY_NAUTILUS_SWIM : SoundEvents.NAUTILUS_SWIM;
  }
  
  public int getMaxAirSupply() {
    return 300;
  }
  
  protected void handleAirSupply(ServerLevel level, int preTickAirSupply) {
    if (isAlive() && !isInWater()) {
      setAirSupply(preTickAirSupply - 1);
      if (getAirSupply() <= -20) {
        setAirSupply(0);
        hurtServer(level, damageSources().dryOut(), 2.0F);
      } 
    } else {
      setAirSupply(300);
    } 
  }
  
  public void baseTick() {
    int airSupply = getAirSupply();
    super.baseTick();
    if (!isNoAi()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        handleAirSupply(serverLevel, airSupply);
      } 
    } 
  }
  
  public boolean canBeLeashed() {
    return !isAggravated();
  }
}
