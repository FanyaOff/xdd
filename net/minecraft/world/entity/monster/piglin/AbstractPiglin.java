package net.minecraft.world.entity.monster.piglin;

import com.google.common.annotations.VisibleForTesting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class AbstractPiglin extends Monster {
  protected static final EntityDataAccessor<Boolean> DATA_IMMUNE_TO_ZOMBIFICATION = SynchedEntityData.defineId(AbstractPiglin.class, EntityDataSerializers.BOOLEAN);
  
  public static final int CONVERSION_TIME = 300;
  
  private static final boolean DEFAULT_IMMUNE_TO_ZOMBIFICATION = false;
  
  private static final boolean DEFAULT_PICK_UP_LOOT = true;
  
  private static final int DEFAULT_TIME_IN_OVERWORLD = 0;
  
  protected int timeInOverworld = 0;
  
  public AbstractPiglin(EntityType<? extends AbstractPiglin> type, Level level) {
    super((EntityType)type, level);
    setCanPickUpLoot(true);
    applyOpenDoorsAbility();
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16.0F);
    setPathfindingMalus(PathType.FIRE, -1.0F);
  }
  
  private void applyOpenDoorsAbility() {
    if (GoalUtils.hasGroundPathNavigation(this))
      getNavigation().setCanOpenDoors(true); 
  }
  
  public void setImmuneToZombification(boolean isImmuneToZombification) {
    getEntityData().set(DATA_IMMUNE_TO_ZOMBIFICATION, Boolean.valueOf(isImmuneToZombification));
  }
  
  protected boolean isImmuneToZombification() {
    return getEntityData().get(DATA_IMMUNE_TO_ZOMBIFICATION);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_IMMUNE_TO_ZOMBIFICATION, Boolean.valueOf(false));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("IsImmuneToZombification", isImmuneToZombification());
    output.putInt("TimeInOverworld", this.timeInOverworld);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setCanPickUpLoot(input.getBooleanOr("CanPickUpLoot", true));
    setImmuneToZombification(input.getBooleanOr("IsImmuneToZombification", false));
    this.timeInOverworld = input.getIntOr("TimeInOverworld", 0);
  }
  
  protected void customServerAiStep(ServerLevel level) {
    super.customServerAiStep(level);
    if (isConverting()) {
      this.timeInOverworld++;
    } else {
      this.timeInOverworld = 0;
    } 
    if (this.timeInOverworld > 300) {
      playConvertedSound();
      finishConversion(level);
    } 
  }
  
  @VisibleForTesting
  public void setTimeInOverworld(int timeInOverworld) {
    this.timeInOverworld = timeInOverworld;
  }
  
  public boolean isConverting() {
    return (!isImmuneToZombification() && !isNoAi() && level().environmentAttributes().getValue(EnvironmentAttributes.PIGLINS_ZOMBIFY, position()));
  }
  
  protected void finishConversion(ServerLevel level) {
    convertTo(EntityTypes.ZOMBIFIED_PIGLIN, 
        
        ConversionParams.single(this, true, true), zombified -> 
        zombified.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0)));
  }
  
  public boolean isAdult() {
    return !isBaby();
  }
  
  public LivingEntity getTarget() {
    return getTargetFromBrain();
  }
  
  protected boolean isHoldingMeleeWeapon() {
    return getMainHandItem().has(DataComponents.TOOL);
  }
  
  public void playAmbientSound() {
    if (PiglinAi.isIdle(this))
      super.playAmbientSound(); 
  }
  
  protected abstract boolean canHunt();
  
  public abstract PiglinArmPose getArmPose();
  
  protected abstract void playConvertedSound();
}
