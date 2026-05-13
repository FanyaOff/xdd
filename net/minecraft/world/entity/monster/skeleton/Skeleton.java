package net.minecraft.world.entity.monster.skeleton;

import com.google.common.annotations.VisibleForTesting;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Skeleton extends AbstractSkeleton {
  private static final int TOTAL_CONVERSION_TIME = 300;
  
  private static final EntityDataAccessor<Boolean> DATA_STRAY_CONVERSION_ID = SynchedEntityData.defineId(Skeleton.class, EntityDataSerializers.BOOLEAN);
  
  public static final String CONVERSION_TAG = "StrayConversionTime";
  
  private static final int NOT_CONVERTING = -1;
  
  private int inPowderSnowTime;
  
  private int conversionTime;
  
  public Skeleton(EntityType<? extends Skeleton> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_STRAY_CONVERSION_ID, Boolean.valueOf(false));
  }
  
  public boolean isFreezeConverting() {
    return getEntityData().get(DATA_STRAY_CONVERSION_ID);
  }
  
  public void setFreezeConverting(boolean isConverting) {
    this.entityData.set(DATA_STRAY_CONVERSION_ID, Boolean.valueOf(isConverting));
  }
  
  public boolean isShaking() {
    return isFreezeConverting();
  }
  
  public void tick() {
    if (!level().isClientSide() && isAlive() && !isNoAi())
      if (this.isInPowderSnow) {
        if (isFreezeConverting()) {
          this.conversionTime--;
          if (this.conversionTime < 0)
            doFreezeConversion(); 
        } else {
          this.inPowderSnowTime++;
          if (this.inPowderSnowTime >= 140)
            startFreezeConversion(300); 
        } 
      } else {
        this.inPowderSnowTime = -1;
        setFreezeConverting(false);
      }  
    super.tick();
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("StrayConversionTime", isFreezeConverting() ? this.conversionTime : -1);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    int conversionTime = input.getIntOr("StrayConversionTime", -1);
    if (conversionTime != -1) {
      startFreezeConversion(conversionTime);
    } else {
      setFreezeConverting(false);
    } 
  }
  
  @VisibleForTesting
  public void startFreezeConversion(int time) {
    this.conversionTime = time;
    setFreezeConverting(true);
  }
  
  protected void doFreezeConversion() {
    convertTo(EntityTypes.STRAY, ConversionParams.single(this, true, true), stray -> {
          if (!isSilent())
            level().levelEvent(null, 1048, blockPosition(), 0); 
        });
  }
  
  public boolean canFreeze() {
    return false;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.SKELETON_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.SKELETON_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.SKELETON_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.SKELETON_STEP;
  }
}
