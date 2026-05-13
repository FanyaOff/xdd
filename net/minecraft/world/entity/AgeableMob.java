package net.minecraft.world.entity;

import com.google.common.annotations.VisibleForTesting;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class AgeableMob extends PathfinderMob {
  private static final EntityDataAccessor<Boolean> DATA_BABY_ID = SynchedEntityData.defineId(AgeableMob.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> AGE_LOCKED = SynchedEntityData.defineId(AgeableMob.class, EntityDataSerializers.BOOLEAN);
  
  public static final int BABY_START_AGE = -24000;
  
  public static final int AGE_LOCK_COOLDOWN_TICKS = 40;
  
  public static final float AGE_LOCK_DOWNWARDS_MOVING_PARTICLE_Y_OFFSET = 0.2F;
  
  private static final int FORCED_AGE_PARTICLE_TICKS = 40;
  
  protected static final int DEFAULT_AGE = 0;
  
  protected static final int DEFAULT_FORCED_AGE = 0;
  
  protected int age = 0;
  
  protected int forcedAge = 0;
  
  protected int forcedAgeTimer;
  
  protected int ageLockParticleTimer = 0;
  
  protected AgeableMob(EntityType<? extends AgeableMob> type, Level level) {
    super((EntityType)type, level);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (groupData == null)
      groupData = new AgeableMobGroupData(true); 
    AgeableMobGroupData ageableMobGroupData = (AgeableMobGroupData)groupData;
    if (ageableMobGroupData.isShouldSpawnBaby() && ageableMobGroupData.getGroupSize() > 0 && level.getRandom().nextFloat() <= ageableMobGroupData.getBabySpawnChance())
      setAge(getBabyStartAge()); 
    ageableMobGroupData.increaseGroupSizeByOne();
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemInHand = player.getItemInHand(hand);
    if (canUseGoldenDandelion(itemInHand, isBaby(), this.ageLockParticleTimer, this)) {
      setAgeLocked(this, this::isAgeLocked, player, itemInHand, mob -> setAgeLockedData());
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  public static boolean canUseGoldenDandelion(ItemStack itemInHand, boolean isBaby, int cooldown, Mob mob) {
    return (itemInHand.getItem() == Items.GOLDEN_DANDELION && isBaby && cooldown == 0 && !mob.is(EntityTypeTags.CANNOT_BE_AGE_LOCKED));
  }
  
  private void setAgeLockedData() {
    setAgeLocked(!isAgeLocked());
    setAge(getBabyStartAge());
    this.ageLockParticleTimer = 40;
  }
  
  public static void setAgeLocked(Mob mob, Supplier<Boolean> isAgedLocked, Player player, ItemStack itemInHand, Consumer<Mob> setAgeLockData) {
    setAgeLockData.accept(mob);
    itemInHand.consume(1, player);
    boolean isAgeLocked = isAgedLocked.get();
    if (isAgeLocked)
      mob.setPersistenceRequired(); 
    mob.level().playSound(null, mob.blockPosition(), isAgeLocked ? SoundEvents.GOLDEN_DANDELION_USE : SoundEvents.GOLDEN_DANDELION_UNUSE, SoundSource.PLAYERS, 1.0F, 1.0F);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_BABY_ID, Boolean.valueOf(false));
    entityData.define(AGE_LOCKED, Boolean.valueOf(false));
  }
  
  public boolean canBreed() {
    return false;
  }
  
  public int getAge() {
    if (level().isClientSide())
      return this.entityData.get(DATA_BABY_ID) ? -1 : 1; 
    return this.age;
  }
  
  public void ageUp(int seconds, boolean forced) {
    int age = getAge();
    int oldAge = age;
    age += seconds * 20;
    if (age > 0)
      age = 0; 
    int delta = age - oldAge;
    setAge(age);
    if (forced) {
      this.forcedAge += delta;
      if (this.forcedAgeTimer == 0)
        this.forcedAgeTimer = 40; 
    } 
    if (getAge() == 0)
      setAge(this.forcedAge); 
  }
  
  public void ageUp(int seconds) {
    ageUp(seconds, false);
  }
  
  public void setAge(int newAge) {
    int oldAge = getAge();
    this.age = newAge;
    if ((oldAge < 0 && newAge >= 0) || (oldAge >= 0 && newAge < 0)) {
      this.entityData.set(DATA_BABY_ID, Boolean.valueOf((newAge < 0)));
      ageBoundaryReached();
    } 
  }
  
  protected void setAgeLocked(boolean locked) {
    this.entityData.set(AGE_LOCKED, Boolean.valueOf(locked));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    if (canBeABaby()) {
      output.putInt("Age", getAge());
      output.putInt("ForcedAge", this.forcedAge);
      output.putBoolean("AgeLocked", isAgeLocked());
    } 
  }
  
  protected boolean canBeABaby() {
    return true;
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    if (canBeABaby()) {
      setAge(input.getIntOr("Age", 0));
      this.forcedAge = input.getIntOr("ForcedAge", 0);
      setAgeLocked(input.getBooleanOr("AgeLocked", false));
    } 
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_BABY_ID.equals(accessor))
      refreshDimensions(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide()) {
      if (this.forcedAgeTimer > 0) {
        if (this.forcedAgeTimer % 4 == 0)
          level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), 0.0D, 0.0D, 0.0D); 
        this.forcedAgeTimer--;
      } 
    } else if (isAlive()) {
      int age = getAge();
      if (canAgeUp()) {
        age++;
        setAge(age);
      } else if (age > 0) {
        age--;
        setAge(age);
      } 
    } 
    this.ageLockParticleTimer = makeAgeLockedParticle(level(), this, this.ageLockParticleTimer, isAgeLocked());
  }
  
  public boolean canAgeUp() {
    return (isBaby() && !isAgeLocked());
  }
  
  public static int makeAgeLockedParticle(Level level, Mob mob, int ageLockParticleTimer, boolean isAgeLocked) {
    if (ageLockParticleTimer > 0) {
      if (level.isClientSide() && ageLockParticleTimer % 2 == 0) {
        float yParticleOffset = isAgeLocked ? 0.2F : 0.0F;
        Vec3 spawnPosition = new Vec3(mob.getRandomX(1.0D), mob.getRandomY(0.2D) + (double)mob.getBbHeight() + (double)yParticleOffset, mob.getRandomZ(1.0D));
        level.addParticle(isAgeLocked ? ParticleTypes.PAUSE_MOB_GROWTH : ParticleTypes.RESET_MOB_GROWTH, spawnPosition.x, spawnPosition.y, spawnPosition.z, 0.0D, 0.0D, 0.0D);
      } 
      ageLockParticleTimer--;
    } 
    return ageLockParticleTimer;
  }
  
  protected void ageBoundaryReached() {
    if (!isBaby() && 
      isPassenger()) {
      Entity entity = getVehicle();
      if (entity instanceof AbstractBoat) {
        AbstractBoat boat = (AbstractBoat)entity;
        if (!boat.hasEnoughSpaceFor(this))
          stopRiding(); 
      } 
    } 
  }
  
  protected int getBabyStartAge() {
    return -24000;
  }
  
  public final boolean isBaby() {
    return (canBeABaby() && getAge() < 0);
  }
  
  public final void setBaby(boolean baby) {
    if (canBeABaby())
      setAge(baby ? getBabyStartAge() : 0); 
  }
  
  public static int getSpeedUpSecondsWhenFeeding(int ticksUntilAdult) {
    return (int)((float)(ticksUntilAdult / 20) * 0.1F);
  }
  
  @VisibleForTesting
  public int getForcedAge() {
    return this.forcedAge;
  }
  
  @VisibleForTesting
  public int getForcedAgeTimer() {
    return this.forcedAgeTimer;
  }
  
  public boolean isAgeLocked() {
    return this.entityData.get(AGE_LOCKED);
  }
  
  public abstract AgeableMob getBreedOffspring(ServerLevel paramServerLevel, AgeableMob paramAgeableMob);
  
  public static class AgeableMobGroupData implements SpawnGroupData {
    private int groupSize;
    
    private final boolean shouldSpawnBaby;
    
    private final float babySpawnChance;
    
    public AgeableMobGroupData(boolean shouldSpawnBaby, float babySpawnChance) {
      this.shouldSpawnBaby = shouldSpawnBaby;
      this.babySpawnChance = babySpawnChance;
    }
    
    public AgeableMobGroupData(boolean shouldSpawnBaby) {
      this(shouldSpawnBaby, 0.05F);
    }
    
    public AgeableMobGroupData(float babySpawnChance) {
      this(true, babySpawnChance);
    }
    
    public int getGroupSize() {
      return this.groupSize;
    }
    
    public void increaseGroupSizeByOne() {
      this.groupSize++;
    }
    
    public boolean isShouldSpawnBaby() {
      return this.shouldSpawnBaby;
    }
    
    public float getBabySpawnChance() {
      return this.babySpawnChance;
    }
  }
}
