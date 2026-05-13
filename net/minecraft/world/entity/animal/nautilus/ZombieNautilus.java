package net.minecraft.world.entity.animal.nautilus;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ZombieNautilus extends AbstractNautilus {
  private static final Brain.Provider<ZombieNautilus> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.ANGRY_AT, MemoryModuleType.ATTACK_TARGET_COOLDOWN), 


      
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_ADULT, SensorType.NEAREST_PLAYERS, SensorType.HURT_BY, SensorType.NAUTILUS_TEMPTATIONS), paramZombieNautilus -> 





      
      ZombieNautilusAi.getActivities());
  
  private static final EntityDataAccessor<Holder<ZombieNautilusVariant>> DATA_VARIANT_ID = SynchedEntityData.defineId(ZombieNautilus.class, EntityDataSerializers.ZOMBIE_NAUTILUS_VARIANT);
  
  public ZombieNautilus(EntityType<? extends ZombieNautilus> type, Level level) {
    super((EntityType)type, level);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return AbstractNautilus.createAttributes()
      .add(Attributes.MOVEMENT_SPEED, 1.100000023841858D);
  }
  
  public ZombieNautilus getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }
  
  protected EquipmentSlot sunProtectionSlot() {
    return EquipmentSlot.BODY;
  }
  
  protected Brain<ZombieNautilus> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<ZombieNautilus> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("zombieNautilusBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("zombieNautilusActivityUpdate");
    ZombieNautilusAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  protected SoundEvent getAmbientSound() {
    return isUnderWater() ? SoundEvents.ZOMBIE_NAUTILUS_AMBIENT : SoundEvents.ZOMBIE_NAUTILUS_AMBIENT_ON_LAND;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return isUnderWater() ? SoundEvents.ZOMBIE_NAUTILUS_HURT : SoundEvents.ZOMBIE_NAUTILUS_HURT_ON_LAND;
  }
  
  protected SoundEvent getDeathSound() {
    return isUnderWater() ? SoundEvents.ZOMBIE_NAUTILUS_DEATH : SoundEvents.ZOMBIE_NAUTILUS_DEATH_ON_LAND;
  }
  
  protected SoundEvent getDashSound() {
    return isUnderWater() ? SoundEvents.ZOMBIE_NAUTILUS_DASH : SoundEvents.ZOMBIE_NAUTILUS_DASH_ON_LAND;
  }
  
  protected SoundEvent getDashReadySound() {
    return isUnderWater() ? SoundEvents.ZOMBIE_NAUTILUS_DASH_READY : SoundEvents.ZOMBIE_NAUTILUS_DASH_READY_ON_LAND;
  }
  
  protected void playEatingSound() {
    makeSound(SoundEvents.ZOMBIE_NAUTILUS_EAT);
  }
  
  protected SoundEvent getSwimSound() {
    return SoundEvents.ZOMBIE_NAUTILUS_SWIM;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_VARIANT_ID, VariantUtils.getDefaultOrAny(registryAccess(), ZombieNautilusVariants.TEMPERATE));
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    VariantUtils.<ZombieNautilusVariant>readVariant(input, Registries.ZOMBIE_NAUTILUS_VARIANT).ifPresent(this::setVariant);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    VariantUtils.writeVariant(output, getVariant());
  }
  
  public void setVariant(Holder<ZombieNautilusVariant> variant) {
    this.entityData.set(DATA_VARIANT_ID, variant);
  }
  
  public Holder<ZombieNautilusVariant> getVariant() {
    return this.entityData.<Holder<ZombieNautilusVariant>>get(DATA_VARIANT_ID);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.ZOMBIE_NAUTILUS_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.ZOMBIE_NAUTILUS_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.ZOMBIE_NAUTILUS_VARIANT) {
      Holder<ZombieNautilusVariant> variant = ZombieNautilus.<Holder<ZombieNautilusVariant>>castComponentValue(DataComponents.ZOMBIE_NAUTILUS_VARIANT, value);
      setVariant(variant);
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    VariantUtils.<ZombieNautilusVariant>selectVariantToSpawn(SpawnContext.create(level, blockPosition()), Registries.ZOMBIE_NAUTILUS_VARIANT).ifPresent(this::setVariant);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public boolean canBeLeashed() {
    return (!isAggravated() && !isMobControlled());
  }
  
  protected boolean canBeABaby() {
    return false;
  }
}
