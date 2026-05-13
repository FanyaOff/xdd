package net.minecraft.world.entity.monster.zombie;

import com.google.common.annotations.VisibleForTesting;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SpecialDates;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RemoveBlockGoal;
import net.minecraft.world.entity.ai.goal.SpearUseGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Zombie extends Monster {
  private static final Identifier SPEED_MODIFIER_BABY_ID = Identifier.withDefaultNamespace("baby");
  
  private static final AttributeModifier SPEED_MODIFIER_BABY = new AttributeModifier(SPEED_MODIFIER_BABY_ID, 0.5D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
  
  private static final Identifier REINFORCEMENT_CALLER_CHARGE_ID = Identifier.withDefaultNamespace("reinforcement_caller_charge");
  
  private static final AttributeModifier ZOMBIE_REINFORCEMENT_CALLEE_CHARGE = new AttributeModifier(Identifier.withDefaultNamespace("reinforcement_callee_charge"), -0.05000000074505806D, AttributeModifier.Operation.ADD_VALUE);
  
  private static final Identifier LEADER_ZOMBIE_BONUS_ID = Identifier.withDefaultNamespace("leader_zombie_bonus");
  
  private static final Identifier ZOMBIE_RANDOM_SPAWN_BONUS_ID = Identifier.withDefaultNamespace("zombie_random_spawn_bonus");
  
  private static final EntityDataAccessor<Boolean> DATA_BABY_ID = SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Integer> DATA_SPECIAL_TYPE_ID = SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Boolean> DATA_DROWNED_CONVERSION_ID = SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.BOOLEAN);
  
  public static final float ZOMBIE_LEADER_CHANCE = 0.05F;
  
  public static final int REINFORCEMENT_ATTEMPTS = 50;
  
  public static final int REINFORCEMENT_RANGE_MAX = 40;
  
  public static final int REINFORCEMENT_RANGE_MIN = 7;
  
  private static final int NOT_CONVERTING = -1;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F)
    .withEyeHeight(0.775F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.VEHICLE, 0.0F, 0.1875F, 0.0F));
  
  private static final float BREAK_DOOR_CHANCE = 0.1F;
  
  private static final Predicate<Difficulty> DOOR_BREAKING_PREDICATE = d -> (d == Difficulty.HARD);
  
  private static final boolean DEFAULT_BABY = false;
  
  private static final boolean DEFAULT_CAN_BREAK_DOORS = false;
  
  private static final int DEFAULT_IN_WATER_TIME = 0;
  
  private final BreakDoorGoal breakDoorGoal = new BreakDoorGoal(this, DOOR_BREAKING_PREDICATE);
  
  private boolean canBreakDoors = false;
  
  private int inWaterTime = 0;
  
  private int conversionTime;
  
  public Zombie(EntityType<? extends Zombie> type, Level level) {
    super((EntityType)type, level);
  }
  
  public Zombie(Level level) {
    this(EntityTypes.ZOMBIE, level);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(4, new ZombieAttackTurtleEggGoal(this, 1.0D, 3));
    this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    addBehaviourGoals();
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(2, new SpearUseGoal(this, 1.0D, 1.0D, 10.0F, 2.0F));
    this.goalSelector.addGoal(3, new ZombieAttackGoal(this, 1.0D, false));
    this.goalSelector.addGoal(6, new MoveThroughVillageGoal(this, 1.0D, true, 4, this::canBreakDoors));
    this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[0]).setAlertOthers(new Class<?>[] { ZombifiedPiglin.class }));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Turtle.class, 10, true, false, Turtle.BABY_ON_LAND_SELECTOR));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.FOLLOW_RANGE, 35.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.23000000417232513D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D)
      .add(Attributes.ARMOR, 2.0D)
      .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_BABY_ID, Boolean.valueOf(false));
    entityData.define(DATA_SPECIAL_TYPE_ID, Integer.valueOf(0));
    entityData.define(DATA_DROWNED_CONVERSION_ID, Boolean.valueOf(false));
  }
  
  public boolean isUnderWaterConverting() {
    return getEntityData().get(DATA_DROWNED_CONVERSION_ID);
  }
  
  public boolean canBreakDoors() {
    return this.canBreakDoors;
  }
  
  public void setCanBreakDoors(boolean canBreakDoors) {
    if (this.navigation.canNavigateGround()) {
      if (this.canBreakDoors != canBreakDoors) {
        this.canBreakDoors = canBreakDoors;
        this.navigation.setCanOpenDoors(canBreakDoors);
        if (canBreakDoors) {
          this.goalSelector.addGoal(1, this.breakDoorGoal);
        } else {
          this.goalSelector.removeGoal(this.breakDoorGoal);
        } 
      } 
    } else if (this.canBreakDoors) {
      this.goalSelector.removeGoal(this.breakDoorGoal);
      this.canBreakDoors = false;
    } 
  }
  
  public boolean isBaby() {
    return getEntityData().get(DATA_BABY_ID);
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    if (isBaby())
      this.xpReward = (int)((double)this.xpReward * 2.5D); 
    return super.getBaseExperienceReward(level);
  }
  
  public void setBaby(boolean baby) {
    getEntityData().set(DATA_BABY_ID, Boolean.valueOf(baby));
    if (level() != null && !level().isClientSide()) {
      AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
      speed.removeModifier(SPEED_MODIFIER_BABY_ID);
      if (baby)
        speed.addTransientModifier(SPEED_MODIFIER_BABY); 
    } 
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_BABY_ID.equals(accessor))
      refreshDimensions(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  protected boolean convertsInWater() {
    return true;
  }
  
  public void tick() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive() && !isNoAi())
        if (isUnderWaterConverting()) {
          this.conversionTime--;
          if (this.conversionTime < 0)
            doUnderWaterConversion(serverLevel); 
        } else if (convertsInWater()) {
          if (isEyeInFluid(FluidTags.WATER)) {
            this.inWaterTime++;
            if (this.inWaterTime >= 600)
              startUnderWaterConversion(300); 
          } else {
            this.inWaterTime = -1;
          } 
        }  
    } 
    super.tick();
  }
  
  private void startUnderWaterConversion(int time) {
    this.conversionTime = time;
    getEntityData().set(DATA_DROWNED_CONVERSION_ID, Boolean.valueOf(true));
  }
  
  protected void doUnderWaterConversion(ServerLevel level) {
    convertToZombieType(level, EntityTypes.DROWNED);
    if (!isSilent())
      level.levelEvent(null, 1040, blockPosition(), 0); 
  }
  
  protected void convertToZombieType(ServerLevel level, EntityType<? extends Zombie> zombieType) {
    convertTo(zombieType, ConversionParams.single(this, true, true), newZombie -> 
        newZombie.handleAttributes(level.getCurrentDifficultyAt(newZombie.blockPosition()).getSpecialMultiplier(), EntitySpawnReason.CONVERSION));
  }
  
  @VisibleForTesting
  public boolean convertVillagerToZombieVillager(ServerLevel level, Villager villager) {
    ZombieVillager zombieVillager = villager.<ZombieVillager>convertTo(EntityTypes.ZOMBIE_VILLAGER, ConversionParams.single(villager, true, true), zombie -> {
          zombie.setVillagerDataFinalized(villager.getVillagerDataFinalized());
          zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(zombie.blockPosition()), EntitySpawnReason.CONVERSION, new ZombieGroupData(false, true));
          zombie.setVillagerData(villager.getVillagerData());
          zombie.setGossips(villager.getGossips().copy());
          zombie.setTradeOffers(villager.getOffers().copy());
          zombie.setVillagerXp(villager.getVillagerXp());
          if (!isSilent())
            level.levelEvent(null, 1026, blockPosition(), 0); 
        });
    return (zombieVillager != null);
  }
  
  protected boolean isSunSensitive() {
    return true;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (!super.hurtServer(level, source, damage))
      return false; 
    LivingEntity target = getTarget();
    if (target == null && source.getEntity() instanceof LivingEntity)
      target = (LivingEntity)source.getEntity(); 
    if (target != null && level.getDifficulty() == Difficulty.HARD && (double)this.random.nextFloat() < getAttributeValue(Attributes.SPAWN_REINFORCEMENTS_CHANCE) && level.isSpawningMonsters()) {
      int x = Mth.floor(getX());
      int y = Mth.floor(getY());
      int z = Mth.floor(getZ());
      EntityType<? extends Zombie> type = getType();
      Zombie reinforcement = type.create(level, EntitySpawnReason.REINFORCEMENT);
      if (reinforcement == null)
        return true; 
      for (int i = 0; i < 50; i++) {
        int xt = x + Mth.nextInt(this.random, 7, 40) * Mth.nextInt(this.random, -1, 1);
        int yt = y + Mth.nextInt(this.random, 7, 40) * Mth.nextInt(this.random, -1, 1);
        int zt = z + Mth.nextInt(this.random, 7, 40) * Mth.nextInt(this.random, -1, 1);
        BlockPos spawnPos = new BlockPos(xt, yt, zt);
        if (SpawnPlacements.isSpawnPositionOk(type, level, spawnPos) && 
          SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.REINFORCEMENT, spawnPos, level.getRandom())) {
          reinforcement.setPos((double)xt, (double)yt, (double)zt);
          if (!level.hasNearbyAlivePlayer((double)xt, (double)yt, (double)zt, 7.0D) && level.isUnobstructed(reinforcement) && level.noCollision(reinforcement) && (reinforcement.canSpawnInLiquids() || !level.containsAnyLiquid(reinforcement.getBoundingBox()))) {
            reinforcement.setTarget(target);
            reinforcement.finalizeSpawn(level, level.getCurrentDifficultyAt(reinforcement.blockPosition()), EntitySpawnReason.REINFORCEMENT, null);
            level.addFreshEntityWithPassengers(reinforcement);
            AttributeInstance attribute = getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
            AttributeModifier modifier = attribute.getModifier(REINFORCEMENT_CALLER_CHARGE_ID);
            double existingAmount = (modifier != null) ? modifier.amount() : 0.0D;
            attribute.removeModifier(REINFORCEMENT_CALLER_CHARGE_ID);
            attribute.addPermanentModifier(new AttributeModifier(REINFORCEMENT_CALLER_CHARGE_ID, existingAmount - 0.05D, AttributeModifier.Operation.ADD_VALUE));
            reinforcement.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).addPermanentModifier(ZOMBIE_REINFORCEMENT_CALLEE_CHARGE);
            break;
          } 
        } 
      } 
    } 
    return true;
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    boolean result = super.doHurtTarget(level, target);
    if (result) {
      float difficulty = level.getCurrentDifficultyAt(blockPosition()).getEffectiveDifficulty();
      if (getMainHandItem().isEmpty() && 
        isOnFire() && this.random.nextFloat() < difficulty * 0.3F)
        target.igniteForSeconds((float)(2 * (int)difficulty)); 
    } 
    return result;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.ZOMBIE_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ZOMBIE_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ZOMBIE_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.ZOMBIE_STEP;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(getStepSound(), 0.15F, 1.0F);
  }
  
  public EntityType<? extends Zombie> getType() {
    return (EntityType)super.getType();
  }
  
  protected boolean canSpawnInLiquids() {
    return false;
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    super.populateDefaultEquipmentSlots(random, difficulty);
    if (random.nextFloat() < ((level().getDifficulty() == Difficulty.HARD) ? 0.05F : 0.01F)) {
      int rand = random.nextInt(6);
      if (rand == 0) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
      } else if (rand == 1) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
      } else {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
      } 
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("IsBaby", isBaby());
    output.putBoolean("CanBreakDoors", canBreakDoors());
    output.putInt("InWaterTime", isInWater() ? this.inWaterTime : -1);
    output.putInt("DrownedConversionTime", isUnderWaterConverting() ? this.conversionTime : -1);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setBaby(input.getBooleanOr("IsBaby", false));
    setCanBreakDoors(input.getBooleanOr("CanBreakDoors", false));
    this.inWaterTime = input.getIntOr("InWaterTime", 0);
    int conversionTime = input.getIntOr("DrownedConversionTime", -1);
    if (conversionTime != -1) {
      startUnderWaterConversion(conversionTime);
    } else {
      getEntityData().set(DATA_DROWNED_CONVERSION_ID, Boolean.valueOf(false));
    } 
  }
  
  public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
    boolean perished = super.killedEntity(level, entity, source);
    if ((level.getDifficulty() == Difficulty.NORMAL || level.getDifficulty() == Difficulty.HARD) && entity instanceof Villager) {
      Villager villager = (Villager)entity;
      if (level.getDifficulty() != Difficulty.HARD && this.random.nextBoolean())
        return perished; 
      if (convertVillagerToZombieVillager(level, villager))
        perished = false; 
    } 
    return perished;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public boolean canHoldItem(ItemStack itemStack) {
    if (itemStack.is(ItemTags.EGGS) && isBaby() && isPassenger())
      return false; 
    return super.canHoldItem(itemStack);
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    if (itemStack.is(Items.GLOW_INK_SAC))
      return false; 
    return super.wantsToPickUp(level, itemStack);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    groupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    float difficultyModifier = difficulty.getSpecialMultiplier();
    if (spawnReason != EntitySpawnReason.CONVERSION)
      setCanPickUpLoot((random.nextFloat() < 0.55F * difficultyModifier)); 
    if (groupData == null)
      groupData = new ZombieGroupData(getSpawnAsBabyOdds(random), true); 
    if (groupData instanceof ZombieGroupData) {
      ZombieGroupData zombieData = (ZombieGroupData)groupData;
      if (zombieData.isBaby) {
        setBaby(true);
        if (zombieData.canSpawnJockey)
          if ((double)random.nextFloat() < 0.05D) {
            List<Chicken> chickens = (List)level.getEntitiesOfClass((Class)Chicken.class, getBoundingBox().inflate(5.0D, 3.0D, 5.0D), EntitySelector.ENTITY_NOT_BEING_RIDDEN);
            if (!chickens.isEmpty()) {
              Chicken chicken = chickens.get(0);
              chicken.setChickenJockey(true);
              startRiding(chicken, false, false);
            } 
          } else if ((double)random.nextFloat() < 0.05D) {
            Chicken chicken = EntityTypes.CHICKEN.create(level(), EntitySpawnReason.JOCKEY);
            if (chicken != null) {
              chicken.snapTo(getX(), getY(), getZ(), getYRot(), 0.0F);
              chicken.finalizeSpawn(level, difficulty, EntitySpawnReason.JOCKEY, null);
              chicken.setChickenJockey(true);
              startRiding(chicken, false, false);
              level.addFreshEntity(chicken);
            } 
          }  
      } 
      setCanBreakDoors((random.nextFloat() < difficultyModifier * 0.1F));
      if (spawnReason != EntitySpawnReason.CONVERSION) {
        populateDefaultEquipmentSlots(random, difficulty);
        populateDefaultEquipmentEnchantments(level, random, difficulty);
      } 
    } 
    if (getItemBySlot(EquipmentSlot.HEAD).isEmpty() && 
      SpecialDates.isHalloween() && random.nextFloat() < 0.25F) {
      setItemSlot(EquipmentSlot.HEAD, new ItemStack((random.nextFloat() < 0.1F) ? Blocks.JACK_O_LANTERN : Blocks.CARVED_PUMPKIN));
      setDropChance(EquipmentSlot.HEAD, 0.0F);
    } 
    handleAttributes(difficultyModifier, spawnReason);
    return groupData;
  }
  
  protected void onOffspringSpawnedFromEgg(Player spawner, Mob offspring) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      float difficultyModifier = serverLevel.getCurrentDifficultyAt(offspring.blockPosition()).getSpecialMultiplier();
      offspring.setCanPickUpLoot((this.random.nextFloat() < 0.55F * difficultyModifier));
    } 
  }
  
  @VisibleForTesting
  public void setInWaterTime(int inWaterTime) {
    this.inWaterTime = inWaterTime;
  }
  
  @VisibleForTesting
  public void setConversionTime(int conversionTime) {
    this.conversionTime = conversionTime;
  }
  
  public static boolean getSpawnAsBabyOdds(RandomSource random) {
    return (random.nextFloat() < 0.05F);
  }
  
  protected void handleAttributes(float difficultyModifier, EntitySpawnReason spawnReason) {
    randomizeReinforcementsChance();
    getAttribute(Attributes.KNOCKBACK_RESISTANCE).addOrReplacePermanentModifier(new AttributeModifier(RANDOM_SPAWN_BONUS_ID, this.random.nextDouble() * 0.05000000074505806D, AttributeModifier.Operation.ADD_VALUE));
    double followRangeModifier = this.random.nextDouble() * 1.5D * (double)difficultyModifier;
    if (followRangeModifier > 1.0D)
      getAttribute(Attributes.FOLLOW_RANGE).addOrReplacePermanentModifier(new AttributeModifier(ZOMBIE_RANDOM_SPAWN_BONUS_ID, followRangeModifier, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)); 
    if (this.random.nextFloat() < difficultyModifier * 0.05F) {
      getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).addOrReplacePermanentModifier(new AttributeModifier(LEADER_ZOMBIE_BONUS_ID, this.random.nextDouble() * 0.25D + 0.5D, AttributeModifier.Operation.ADD_VALUE));
      getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(LEADER_ZOMBIE_BONUS_ID, this.random.nextDouble() * 3.0D + 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
      if (spawnReason != EntitySpawnReason.CONVERSION && spawnReason != EntitySpawnReason.LOAD && spawnReason != EntitySpawnReason.DIMENSION_TRAVEL)
        setHealth(getMaxHealth()); 
      setCanBreakDoors(true);
    } 
  }
  
  protected void randomizeReinforcementsChance() {
    getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).setBaseValue(this.random.nextDouble() * 0.10000000149011612D);
  }
  
  public static class ZombieGroupData implements SpawnGroupData {
    public final boolean isBaby;
    
    public final boolean canSpawnJockey;
    
    public ZombieGroupData(boolean baby, boolean canSpawnJockey) {
      this.isBaby = baby;
      this.canSpawnJockey = canSpawnJockey;
    }
  }
  
  private class ZombieAttackTurtleEggGoal extends RemoveBlockGoal {
    public ZombieAttackTurtleEggGoal(PathfinderMob mob, double speedModifier, int verticalSearchRange) {
      super(Blocks.TURTLE_EGG, mob, speedModifier, verticalSearchRange);
    }
    
    public void playDestroyProgressSound(LevelAccessor level, BlockPos pos) {
      level.playSound(null, pos, SoundEvents.ZOMBIE_DESTROY_EGG, SoundSource.HOSTILE, 0.5F, 0.9F + Zombie.this.random.nextFloat() * 0.2F);
    }
    
    public void playBreakSound(Level level, BlockPos pos) {
      level.playSound(null, pos, SoundEvents.TURTLE_EGG_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F + level.getRandom().nextFloat() * 0.2F);
    }
    
    public double acceptedDistance() {
      return 1.14D;
    }
  }
}
