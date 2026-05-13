package net.minecraft.world.entity.animal.frog;

import com.google.common.annotations.VisibleForTesting;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Tadpole extends AbstractFish {
  private static final int DEFAULT_AGE = 0;
  
  private static final EntityDataAccessor<Boolean> AGE_LOCKED = SynchedEntityData.defineId(Tadpole.class, EntityDataSerializers.BOOLEAN);
  
  @VisibleForTesting
  public static int ticksToBeFrog = Math.abs(-24000);
  
  public static final float HITBOX_WIDTH = 0.4F;
  
  public static final float HITBOX_HEIGHT = 0.3F;
  
  private int age = 0;
  
  protected int ageLockParticleTimer = 0;
  
  private static final Brain.Provider<Tadpole> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.HURT_BY, SensorType.FROG_TEMPTATIONS), paramTadpole -> 




      
      TadpoleAi.getActivities());
  
  public Tadpole(EntityType<? extends AbstractFish> type, Level level) {
    super(type, level);
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new WaterBoundPathNavigation(this, level);
  }
  
  protected Brain<Tadpole> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Tadpole> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected SoundEvent getFlopSound() {
    return SoundEvents.TADPOLE_FLOP;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("tadpoleBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("tadpoleActivityUpdate");
    TadpoleAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 1.0D)
      .add(Attributes.MAX_HEALTH, 6.0D);
  }
  
  public void aiStep() {
    super.aiStep();
    if (!level().isClientSide() && !isAgeLocked())
      setAge(this.age + 1); 
    this.ageLockParticleTimer = AgeableMob.makeAgeLockedParticle(level(), this, this.ageLockParticleTimer, isAgeLocked());
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Age", this.age);
    output.putBoolean("AgeLocked", isAgeLocked());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setAge(input.getIntOr("Age", 0));
    setAgeLocked(input.getBooleanOr("AgeLocked", false));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(AGE_LOCKED, Boolean.valueOf(false));
  }
  
  protected void setAgeLocked(boolean locked) {
    this.entityData.set(AGE_LOCKED, Boolean.valueOf(locked));
  }
  
  public boolean isAgeLocked() {
    return this.entityData.get(AGE_LOCKED);
  }
  
  protected SoundEvent getAmbientSound() {
    return null;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.TADPOLE_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.TADPOLE_DEATH;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (isFood(itemStack) && !isAgeLocked()) {
      feed(player, itemStack);
      return InteractionResult.SUCCESS;
    } 
    if (AgeableMob.canUseGoldenDandelion(itemStack, true, this.ageLockParticleTimer, this)) {
      AgeableMob.setAgeLocked(this, this::isAgeLocked, player, itemStack, mob -> setAgeLockedData());
      return InteractionResult.SUCCESS;
    } 
    return Bucketable.bucketMobPickup(player, hand, this).orElse(super.mobInteract(player, hand));
  }
  
  private void setAgeLockedData() {
    setAgeLocked(!isAgeLocked());
    setAge(0);
    this.ageLockParticleTimer = 40;
  }
  
  public boolean fromBucket() {
    return true;
  }
  
  public void setFromBucket(boolean fromBucket) {}
  
  public void saveToBucketTag(ItemStack bucket) {
    Bucketable.saveDefaultDataToBucketTag(this, bucket);
    CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket, tag -> {
          tag.putInt("Age", getAge());
          tag.putBoolean("AgeLocked", isAgeLocked());
        });
  }
  
  public void loadFromBucketTag(CompoundTag tag) {
    Bucketable.loadDefaultDataFromBucketTag(this, tag);
    tag.getInt("Age").ifPresent(this::setAge);
    setAgeLocked(tag.getBooleanOr("AgeLocked", false));
  }
  
  public ItemStack getBucketItemStack() {
    return new ItemStack(Items.TADPOLE_BUCKET);
  }
  
  public SoundEvent getPickupSound() {
    return SoundEvents.BUCKET_FILL_TADPOLE;
  }
  
  private boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.FROG_FOOD);
  }
  
  private void feed(Player player, ItemStack itemStack) {
    usePlayerItem(player, itemStack);
    ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(getTicksLeftUntilAdult()));
    level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), 0.0D, 0.0D, 0.0D);
  }
  
  private void usePlayerItem(Player player, ItemStack itemStack) {
    itemStack.consume(1, player);
  }
  
  private int getAge() {
    return this.age;
  }
  
  private void ageUp(int ticksToAgeUp) {
    setAge(this.age + ticksToAgeUp * 20);
  }
  
  private void setAge(int newAge) {
    this.age = newAge;
    if (this.age >= ticksToBeFrog)
      ageUp(); 
  }
  
  private void ageUp() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      convertTo(EntityTypes.FROG, ConversionParams.single(this, false, false), frog -> {
            frog.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(frog.blockPosition()), EntitySpawnReason.CONVERSION, null);
            frog.setPersistenceRequired();
            frog.fudgePositionAfterSizeChange(getDimensions(getPose()));
            playSound(SoundEvents.TADPOLE_GROW_UP, 0.15F, 1.0F);
          });
    } 
  }
  
  private int getTicksLeftUntilAdult() {
    return Math.max(0, ticksToBeFrog - this.age);
  }
  
  public boolean shouldDropExperience() {
    return false;
  }
}
