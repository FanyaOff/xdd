package net.minecraft.world.entity.monster.zombie;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.camel.CamelHusk;
import net.minecraft.world.entity.monster.skeleton.Parched;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public class Husk extends Zombie {
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F)
    .withEyeHeight(0.825F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.VEHICLE, 0.0F, 0.1875F, 0.0F));
  
  public Husk(EntityType<? extends Husk> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected boolean isSunSensitive() {
    return false;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.HUSK_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.HUSK_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.HUSK_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.HUSK_STEP;
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    boolean result = super.doHurtTarget(level, target);
    if (result && getMainHandItem().isEmpty() && target instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)target;
      float difficulty = level.getCurrentDifficultyAt(blockPosition()).getEffectiveDifficulty();
      livingEntity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 140 * (int)difficulty), this);
    } 
    return result;
  }
  
  protected boolean convertsInWater() {
    return true;
  }
  
  protected void doUnderWaterConversion(ServerLevel level) {
    convertToZombieType(level, EntityTypes.ZOMBIE);
    if (!isSilent())
      level.levelEvent(null, 1041, blockPosition(), 0); 
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    groupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    float difficultyModifier = difficulty.getSpecialMultiplier();
    if (spawnReason != EntitySpawnReason.CONVERSION)
      setCanPickUpLoot((random.nextFloat() < 0.55F * difficultyModifier)); 
    if (groupData != null) {
      groupData = new HuskGroupData((Zombie.ZombieGroupData)groupData);
      ((HuskGroupData)groupData).triedToSpawnCamelHusk = (spawnReason != EntitySpawnReason.NATURAL);
    } 
    if (groupData instanceof HuskGroupData) {
      HuskGroupData huskGroupData = (HuskGroupData)groupData;
      if (!huskGroupData.triedToSpawnCamelHusk) {
        BlockPos pos = blockPosition();
        if (level.noCollision(EntityTypes.CAMEL_HUSK.getSpawnAABB((double)pos.getX() + 0.5D, (double)pos.getY(), (double)pos.getZ() + 0.5D))) {
          huskGroupData.triedToSpawnCamelHusk = true;
          if (random.nextFloat() < 0.1F) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
            CamelHusk camelHusk = EntityTypes.CAMEL_HUSK.create(level(), EntitySpawnReason.NATURAL);
            if (camelHusk != null) {
              camelHusk.setPos(getX(), getY(), getZ());
              camelHusk.finalizeSpawn(level, difficulty, spawnReason, null);
              startRiding(camelHusk, true, true);
              level.addFreshEntity(camelHusk);
              Parched parched = EntityTypes.PARCHED.create(level(), EntitySpawnReason.NATURAL);
              if (parched != null) {
                parched.snapTo(getX(), getY(), getZ(), getYRot(), 0.0F);
                parched.finalizeSpawn(level, difficulty, spawnReason, null);
                parched.startRiding(camelHusk, false, false);
                level.addFreshEntityWithPassengers(parched);
              } 
            } 
          } 
        } 
      } 
    } 
    return groupData;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public static class HuskGroupData extends Zombie.ZombieGroupData {
    public boolean triedToSpawnCamelHusk = false;
    
    public HuskGroupData(Zombie.ZombieGroupData groupData) {
      super(groupData.isBaby, groupData.canSpawnJockey);
    }
  }
}
