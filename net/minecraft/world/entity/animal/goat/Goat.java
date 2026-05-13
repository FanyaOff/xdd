package net.minecraft.world.entity.animal.goat;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.InstrumentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Goat extends Animal {
  public static final float LONG_JUMPING_DIMENSION_SCALE_FACTOR = 0.7F;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.65F)
    .withEyeHeight(0.59375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.53125F, 0.0F));
  
  public static final float BABY_DEFAULT_X_HEAD_ROT = 22.5F;
  
  public static final float MAX_ADDED_RAMMING_X_HEAD_ROT = 30.0F;
  
  private static final float BABY_SCALE = 0.55F;
  
  private static final int ADULT_ATTACK_DAMAGE = 2;
  
  private static final int BABY_ATTACK_DAMAGE = 1;
  
  private static final Brain.Provider<Goat> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.NEAREST_ITEMS, SensorType.NEAREST_ADULT, SensorType.HURT_BY, SensorType.FOOD_TEMPTATIONS), paramGoat -> 






      
      GoatAi.getActivities());
  
  public static final int GOAT_FALL_DAMAGE_REDUCTION = 10;
  
  public static final double GOAT_SCREAMING_CHANCE = 0.02D;
  
  public static final double UNIHORN_CHANCE = 0.10000000149011612D;
  
  private static final EntityDataAccessor<Boolean> DATA_IS_SCREAMING_GOAT = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_HAS_LEFT_HORN = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_HAS_RIGHT_HORN = SynchedEntityData.defineId(Goat.class, EntityDataSerializers.BOOLEAN);
  
  private static final boolean DEFAULT_IS_SCREAMING = false;
  
  private static final boolean DEFAULT_HAS_LEFT_HORN = true;
  
  private static final boolean DEFAULT_HAS_RIGHT_HORN = true;
  
  private boolean isLoweringHead;
  
  private int lowerHeadTick;
  
  public Goat(EntityType<? extends Goat> type, Level level) {
    super((EntityType)type, level);
    getNavigation().setCanFloat(true);
    setPathfindingMalus(PathType.POWDER_SNOW, -1.0F);
    setPathfindingMalus(PathType.ON_TOP_OF_POWDER_SNOW, -1.0F);
  }
  
  public ItemStack createHorn() {
    RandomSource random = RandomSource.createThreadLocalInstance((long)getUUID().hashCode());
    TagKey<Instrument> key = isScreamingGoat() ? InstrumentTags.SCREAMING_GOAT_HORNS : InstrumentTags.REGULAR_GOAT_HORNS;
    return level().registryAccess().<Instrument>lookupOrThrow(Registries.INSTRUMENT)
      .getRandomElementOf(key, random)
      .map(instrument -> InstrumentItem.create(Items.GOAT_HORN, instrument))
      .orElseGet(() -> new ItemStack(Items.GOAT_HORN));
  }
  
  protected Brain<Goat> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 10.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.20000000298023224D)
      .add(Attributes.ATTACK_DAMAGE, 2.0D);
  }
  
  protected void ageBoundaryReached() {
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(isBaby() ? 1.0D : 2.0D);
  }
  
  protected int calculateFallDamage(double fallDistance, float damageModifier) {
    return super.calculateFallDamage(fallDistance, damageModifier) - 10;
  }
  
  protected SoundEvent getAmbientSound() {
    if (isScreamingGoat())
      return SoundEvents.GOAT_SCREAMING_AMBIENT; 
    return SoundEvents.GOAT_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isScreamingGoat())
      return SoundEvents.GOAT_SCREAMING_HURT; 
    return SoundEvents.GOAT_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    if (isScreamingGoat())
      return SoundEvents.GOAT_SCREAMING_DEATH; 
    return SoundEvents.GOAT_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.GOAT_STEP, 0.15F, 1.0F);
  }
  
  protected SoundEvent getMilkingSound() {
    if (isScreamingGoat())
      return SoundEvents.GOAT_SCREAMING_MILK; 
    return SoundEvents.GOAT_MILK;
  }
  
  public Goat getBreedOffspring(ServerLevel level, AgeableMob partner) {
    assert false : "Decompilation failed at line #180 -> offsets [0]";
    assert false : "Decompilation failed at line #182 -> offsets [14]";
    assert false : "Decompilation failed at line #183 -> offsets [18]";
    assert false : "Decompilation failed at line #184 -> offsets [26]";
    assert false : "Decompilation failed at line #185 -> offsets [45]";
    assert false : "Decompilation failed at line #186 -> offsets [91]";
    assert false : "Decompilation failed at line #189 -> offsets [97]";
  }
  
  public float getAgeScale() {
    return isBaby() ? 0.55F : 1.0F;
  }
  
  public Brain<Goat> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("goatBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("goatActivityUpdate");
    GoatAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  public int getMaxHeadYRot() {
    return 15;
  }
  
  public void setYHeadRot(float yHeadRot) {
    int maxHeadYRot = getMaxHeadYRot();
    float deltaFromBody = Mth.degreesDifference(this.yBodyRot, yHeadRot);
    float deltaFromBodyClamped = Mth.clamp(deltaFromBody, (float)-maxHeadYRot, (float)maxHeadYRot);
    super.setYHeadRot(this.yBodyRot + deltaFromBodyClamped);
  }
  
  protected void playEatingSound() {
    level().playSound(null, this, isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_EAT : SoundEvents.GOAT_EAT, SoundSource.NEUTRAL, 1.0F, Mth.randomBetween(level().getRandom(), 0.8F, 1.2F));
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.GOAT_FOOD);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack heldItem = player.getItemInHand(hand);
    if (heldItem.is(Items.BUCKET) && !isBaby()) {
      player.playSound(getMilkingSound(), 1.0F, 1.0F);
      ItemStack bucketOrMilkBucket = ItemUtils.createFilledResult(heldItem, player, Items.MILK_BUCKET.getDefaultInstance());
      player.setItemInHand(hand, bucketOrMilkBucket);
      return InteractionResult.SUCCESS;
    } 
    InteractionResult interactionResult = super.mobInteract(player, hand);
    if (interactionResult.consumesAction() && isFood(heldItem))
      playEatingSound(); 
    return interactionResult;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    GoatAi.initMemories(this, random);
    setScreamingGoat((random.nextDouble() < 0.02D));
    ageBoundaryReached();
    if (!isBaby() && (double)random.nextFloat() < 0.10000000149011612D) {
      EntityDataAccessor<Boolean> hornToRemove = random.nextBoolean() ? DATA_HAS_LEFT_HORN : DATA_HAS_RIGHT_HORN;
      this.entityData.set(hornToRemove, Boolean.valueOf(false));
    } 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    EntityDimensions entityDimensions = isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    return (pose == Pose.LONG_JUMPING) ? entityDimensions.scale(0.7F) : entityDimensions;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("IsScreamingGoat", isScreamingGoat());
    output.putBoolean("HasLeftHorn", hasLeftHorn());
    output.putBoolean("HasRightHorn", hasRightHorn());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setScreamingGoat(input.getBooleanOr("IsScreamingGoat", false));
    this.entityData.set(DATA_HAS_LEFT_HORN, Boolean.valueOf(input.getBooleanOr("HasLeftHorn", true)));
    this.entityData.set(DATA_HAS_RIGHT_HORN, Boolean.valueOf(input.getBooleanOr("HasRightHorn", true)));
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 58) {
      this.isLoweringHead = true;
    } else if (id == 59) {
      this.isLoweringHead = false;
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public void aiStep() {
    if (this.isLoweringHead) {
      this.lowerHeadTick++;
    } else {
      this.lowerHeadTick -= 2;
    } 
    this.lowerHeadTick = Mth.clamp(this.lowerHeadTick, 0, 20);
    super.aiStep();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_IS_SCREAMING_GOAT, Boolean.valueOf(false));
    entityData.define(DATA_HAS_LEFT_HORN, Boolean.valueOf(true));
    entityData.define(DATA_HAS_RIGHT_HORN, Boolean.valueOf(true));
  }
  
  public boolean hasLeftHorn() {
    return this.entityData.get(DATA_HAS_LEFT_HORN);
  }
  
  public boolean hasRightHorn() {
    return this.entityData.get(DATA_HAS_RIGHT_HORN);
  }
  
  public boolean dropHorn() {
    EntityDataAccessor<Boolean> hornToDrop;
    if (isBaby())
      return false; 
    boolean hasLeft = hasLeftHorn();
    boolean hasRight = hasRightHorn();
    if (!hasLeft && !hasRight)
      return false; 
    if (!hasLeft) {
      hornToDrop = DATA_HAS_RIGHT_HORN;
    } else if (!hasRight) {
      hornToDrop = DATA_HAS_LEFT_HORN;
    } else {
      hornToDrop = this.random.nextBoolean() ? DATA_HAS_LEFT_HORN : DATA_HAS_RIGHT_HORN;
    } 
    this.entityData.set(hornToDrop, Boolean.valueOf(false));
    Vec3 bodyPosition = position();
    ItemStack item = createHorn();
    double deltaX = (double)Mth.randomBetween(this.random, -0.2F, 0.2F);
    double deltaY = (double)Mth.randomBetween(this.random, 0.3F, 0.7F);
    double deltaZ = (double)Mth.randomBetween(this.random, -0.2F, 0.2F);
    ItemEntity itemEntity = new ItemEntity(level(), bodyPosition.x(), bodyPosition.y(), bodyPosition.z(), item, deltaX, deltaY, deltaZ);
    level().addFreshEntity(itemEntity);
    return true;
  }
  
  public boolean isScreamingGoat() {
    return this.entityData.get(DATA_IS_SCREAMING_GOAT);
  }
  
  public void setScreamingGoat(boolean isScreamingGoat) {
    this.entityData.set(DATA_IS_SCREAMING_GOAT, Boolean.valueOf(isScreamingGoat));
  }
  
  public float getRammingXHeadRot() {
    float maxRammingXHeadRot = isBaby() ? 52.5F : 30.0F;
    return (float)this.lowerHeadTick / 20.0F * maxRammingXHeadRot * 0.017453292F;
  }
  
  public static boolean checkGoatSpawnRules(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.GOATS_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
}
