package net.minecraft.world.entity.monster.piglin;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

public class PiglinBrute extends AbstractPiglin {
  private static final int MAX_HEALTH = 50;
  
  private static final float MOVEMENT_SPEED_WHEN_FIGHTING = 0.35F;
  
  private static final int ATTACK_DAMAGE = 7;
  
  private static final double TARGETING_RANGE = 12.0D;
  
  public static final Brain.Provider<PiglinBrute> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.NEAREST_VISIBLE_ADULT_PIGLINS), 

      
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.NEAREST_ITEMS, SensorType.HURT_BY, SensorType.PIGLIN_BRUTE_SPECIFIC_SENSOR), PiglinBruteAi::getActivities);
  
  public PiglinBrute(EntityType<? extends PiglinBrute> type, Level level) {
    super((EntityType)type, level);
    this.xpReward = 20;
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 50.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.3499999940395355D)
      .add(Attributes.ATTACK_DAMAGE, 7.0D)
      .add(Attributes.FOLLOW_RANGE, 12.0D);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    PiglinBruteAi.initMemories(this);
    populateDefaultEquipmentSlots(level.getRandom(), difficulty);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
  }
  
  protected Brain<PiglinBrute> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<PiglinBrute> getBrain() {
    return (Brain)super.getBrain();
  }
  
  public boolean canHunt() {
    return false;
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    if (itemStack.is(Items.GOLDEN_AXE))
      return super.wantsToPickUp(level, itemStack); 
    return false;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("piglinBruteBrain");
    getBrain().tick(level, this);
    profiler.pop();
    PiglinBruteAi.updateActivity(this);
    PiglinBruteAi.maybePlayActivitySound(this);
    super.customServerAiStep(level);
  }
  
  public PiglinArmPose getArmPose() {
    if (isAggressive() && isHoldingMeleeWeapon())
      return PiglinArmPose.ATTACKING_WITH_MELEE_WEAPON; 
    return PiglinArmPose.DEFAULT;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (wasHurt) {
      Entity entity = source.getEntity();
      if (entity instanceof LivingEntity) {
        LivingEntity sourceEntity = (LivingEntity)entity;
        PiglinBruteAi.wasHurtBy(level, this, sourceEntity);
      } 
    } 
    return wasHurt;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.PIGLIN_BRUTE_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.PIGLIN_BRUTE_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.PIGLIN_BRUTE_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.PIGLIN_BRUTE_STEP, 0.15F, 1.0F);
  }
  
  protected void playAngrySound() {
    makeSound(SoundEvents.PIGLIN_BRUTE_ANGRY);
  }
  
  protected void playConvertedSound() {
    makeSound(SoundEvents.PIGLIN_BRUTE_CONVERTED_TO_ZOMBIFIED);
  }
}
