package net.minecraft.world.entity.animal.wolf;

import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BegGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Wolf extends TamableAnimal implements NeutralMob {
  private static final EntityDataAccessor<Boolean> DATA_INTERESTED_ID = SynchedEntityData.defineId(Wolf.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Integer> DATA_COLLAR_COLOR = SynchedEntityData.defineId(Wolf.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Long> DATA_ANGER_END_TIME = SynchedEntityData.defineId(Wolf.class, EntityDataSerializers.LONG);
  
  private static final EntityDataAccessor<Holder<WolfVariant>> DATA_VARIANT_ID = SynchedEntityData.defineId(Wolf.class, EntityDataSerializers.WOLF_VARIANT);
  
  private static final EntityDataAccessor<Holder<WolfSoundVariant>> DATA_SOUND_VARIANT_ID = SynchedEntityData.defineId(Wolf.class, EntityDataSerializers.WOLF_SOUND_VARIANT);
  
  public static final TargetingConditions.Selector PREY_SELECTOR = (target, level) -> (target.is(EntityTypes.SHEEP) || target.is(EntityTypes.RABBIT) || target.is(EntityTypes.FOX));
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.3F, 0.425F)
    .withEyeHeight(0.34375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.4375F, 0.0F));
  
  private static final float START_HEALTH = 8.0F;
  
  private static final float TAME_HEALTH = 40.0F;
  
  private static final float ARMOR_REPAIR_UNIT = 0.125F;
  
  public static final float DEFAULT_TAIL_ANGLE = 0.62831855F;
  
  private static final DyeColor DEFAULT_COLLAR_COLOR = DyeColor.RED;
  
  private float interestedAngle;
  
  private float interestedAngleO;
  
  private boolean isWet;
  
  private boolean isShaking;
  
  private float shakeAnim;
  
  private float shakeAnimO;
  
  private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
  
  private EntityReference<LivingEntity> persistentAngerTarget;
  
  public Wolf(EntityType<? extends Wolf> type, Level level) {
    super((EntityType)type, level);
    setTame(false, false);
    setPathfindingMalus(PathType.POWDER_SNOW, -1.0F);
    setPathfindingMalus(PathType.ON_TOP_OF_POWDER_SNOW, -1.0F);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new FloatGoal(this));
    this.goalSelector.addGoal(1, new TamableAnimal.TamableAnimalPanicGoal(this, 1.5D, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
    this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
    this.goalSelector.addGoal(3, new WolfAvoidEntityGoal<>(this, Llama.class, 24.0F, 1.5D, 1.5D));
    this.goalSelector.addGoal(4, new LeapAtTargetGoal(this, 0.4F));
    this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.0D, true));
    this.goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F));
    this.goalSelector.addGoal(7, new BreedGoal(this, 1.0D));
    this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.goalSelector.addGoal(9, new BegGoal(this, 8.0F));
    this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
    this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    this.targetSelector.addGoal(3, new HurtByTargetGoal(this, new Class<?>[0]).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
    this.targetSelector.addGoal(5, new NonTameRandomTargetGoal<>(this, Animal.class, false, PREY_SELECTOR));
    this.targetSelector.addGoal(6, new NonTameRandomTargetGoal<>(this, Turtle.class, false, Turtle.BABY_ON_LAND_SELECTOR));
    this.targetSelector.addGoal(7, new NearestAttackableTargetGoal<>(this, AbstractSkeleton.class, false));
    this.targetSelector.addGoal(8, new ResetUniversalAngerTargetGoal(this, true));
  }
  
  public Identifier getTexture() {
    WolfVariant variant = getVariant().value();
    WolfVariant.AssetInfo assetInfo = isBaby() ? variant.babyInfo() : variant.adultInfo();
    if (isTame())
      return assetInfo.tame().texturePath(); 
    if (isAngry())
      return assetInfo.angry().texturePath(); 
    return assetInfo.wild().texturePath();
  }
  
  private Holder<WolfVariant> getVariant() {
    return this.entityData.<Holder<WolfVariant>>get(DATA_VARIANT_ID);
  }
  
  private void setVariant(Holder<WolfVariant> variant) {
    this.entityData.set(DATA_VARIANT_ID, variant);
  }
  
  private Holder<WolfSoundVariant> getSoundVariant() {
    return this.entityData.<Holder<WolfSoundVariant>>get(DATA_SOUND_VARIANT_ID);
  }
  
  private WolfSoundVariant.WolfSoundSet getSoundSet() {
    return isBaby() ? getSoundVariant().value().babySounds() : getSoundVariant().value().adultSounds();
  }
  
  private void setSoundVariant(Holder<WolfSoundVariant> soundVariant) {
    this.entityData.set(DATA_SOUND_VARIANT_ID, soundVariant);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.WOLF_VARIANT)
      return castComponentValue(type, getVariant()); 
    if (type == DataComponents.WOLF_SOUND_VARIANT)
      return castComponentValue(type, getSoundVariant()); 
    if (type == DataComponents.WOLF_COLLAR)
      return castComponentValue(type, getCollarColor()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.WOLF_VARIANT);
    applyImplicitComponentIfPresent(components, DataComponents.WOLF_SOUND_VARIANT);
    applyImplicitComponentIfPresent(components, DataComponents.WOLF_COLLAR);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.WOLF_VARIANT) {
      setVariant(Wolf.<Holder<WolfVariant>>castComponentValue(DataComponents.WOLF_VARIANT, value));
      return true;
    } 
    if (type == DataComponents.WOLF_SOUND_VARIANT) {
      setSoundVariant(Wolf.<Holder<WolfSoundVariant>>castComponentValue(DataComponents.WOLF_SOUND_VARIANT, value));
      return true;
    } 
    if (type == DataComponents.WOLF_COLLAR) {
      setCollarColor(Wolf.<DyeColor>castComponentValue(DataComponents.WOLF_COLLAR, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.MAX_HEALTH, 8.0D)
      .add(Attributes.ATTACK_DAMAGE, 4.0D);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    Registry<WolfSoundVariant> wolfSoundVariants = registryAccess().lookupOrThrow(Registries.WOLF_SOUND_VARIANT);
    entityData.define(DATA_VARIANT_ID, VariantUtils.getDefaultOrAny(registryAccess(), WolfVariants.DEFAULT));
    Objects.requireNonNull(wolfSoundVariants);
    entityData.define(DATA_SOUND_VARIANT_ID, wolfSoundVariants.get(WolfSoundVariants.CLASSIC).or(wolfSoundVariants::getAny).orElseThrow());
    entityData.define(DATA_INTERESTED_ID, Boolean.valueOf(false));
    entityData.define(DATA_COLLAR_COLOR, Integer.valueOf(DEFAULT_COLLAR_COLOR.getId()));
    entityData.define(DATA_ANGER_END_TIME, Long.valueOf(-1L));
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(getSoundSet().stepSound().value(), 0.15F, 1.0F);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("CollarColor", DyeColor.LEGACY_ID_CODEC, getCollarColor());
    VariantUtils.writeVariant(output, getVariant());
    addPersistentAngerSaveData(output);
    getSoundVariant().unwrapKey().ifPresent(soundVariant -> output.store("sound_variant", (Codec)ResourceKey.codec(Registries.WOLF_SOUND_VARIANT), soundVariant));
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    VariantUtils.<WolfVariant>readVariant(input, Registries.WOLF_VARIANT).ifPresent(this::setVariant);
    setCollarColor(input.<DyeColor>read("CollarColor", DyeColor.LEGACY_ID_CODEC).orElse(DEFAULT_COLLAR_COLOR));
    readPersistentAngerSaveData(level(), input);
    input.read("sound_variant", ResourceKey.codec(Registries.WOLF_SOUND_VARIANT))
      .flatMap(soundVariant -> registryAccess().<WolfSoundVariant>lookupOrThrow(Registries.WOLF_SOUND_VARIANT).get(soundVariant)).ifPresent(this::setSoundVariant);
  }
  
  public static class WolfPackData extends AgeableMob.AgeableMobGroupData {
    public final Holder<WolfVariant> type;
    
    public WolfPackData(Holder<WolfVariant> type) {
      super(false);
      this.type = type;
    }
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (groupData instanceof WolfPackData) {
      WolfPackData wolfGroupData = (WolfPackData)groupData;
      setVariant(wolfGroupData.type);
    } else {
      Optional<? extends Holder<WolfVariant>> selectedVariant = VariantUtils.selectVariantToSpawn(SpawnContext.create(level, blockPosition()), Registries.WOLF_VARIANT);
      if (selectedVariant.isPresent()) {
        setVariant(selectedVariant.get());
        groupData = new WolfPackData(selectedVariant.get());
      } 
    } 
    setSoundVariant(WolfSoundVariants.pickRandomSoundVariant(registryAccess(), level.getRandom()));
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected SoundEvent getAmbientSound() {
    if (isAngry())
      return getSoundSet().growlSound().value(); 
    if (this.random.nextInt(3) == 0) {
      if (isTame() && getHealth() < 20.0F)
        return getSoundSet().whineSound().value(); 
      return getSoundSet().pantSound().value();
    } 
    return getSoundSet().ambientSound().value();
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (canArmorAbsorb(source))
      return SoundEvents.WOLF_ARMOR_DAMAGE; 
    return getSoundSet().hurtSound().value();
  }
  
  protected SoundEvent getDeathSound() {
    return getSoundSet().deathSound().value();
  }
  
  protected float getSoundVolume() {
    return 0.4F;
  }
  
  public void aiStep() {
    super.aiStep();
    if (!level().isClientSide() && this.isWet && !this.isShaking && !isPathFinding() && onGround()) {
      this.isShaking = true;
      this.shakeAnim = 0.0F;
      this.shakeAnimO = 0.0F;
      level().broadcastEntityEvent(this, (byte)8);
    } 
    if (!level().isClientSide())
      updatePersistentAnger((ServerLevel)level(), true); 
  }
  
  public void tick() {
    super.tick();
    if (!isAlive())
      return; 
    this.interestedAngleO = this.interestedAngle;
    if (isInterested()) {
      this.interestedAngle += (1.0F - this.interestedAngle) * 0.4F;
    } else {
      this.interestedAngle += (0.0F - this.interestedAngle) * 0.4F;
    } 
    if (isInWaterOrRain()) {
      this.isWet = true;
      if (this.isShaking && !level().isClientSide()) {
        level().broadcastEntityEvent(this, (byte)56);
        cancelShake();
      } 
    } else if ((this.isWet || this.isShaking) && 
      this.isShaking) {
      if (this.shakeAnim == 0.0F) {
        playSound(SoundEvents.WOLF_SHAKE, getSoundVolume(), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
        gameEvent(GameEvent.ENTITY_ACTION);
      } 
      this.shakeAnimO = this.shakeAnim;
      this.shakeAnim += 0.05F;
      if (this.shakeAnimO >= 2.0F) {
        this.isWet = false;
        this.isShaking = false;
        this.shakeAnimO = 0.0F;
        this.shakeAnim = 0.0F;
      } 
      if (this.shakeAnim > 0.4F) {
        float yt = (float)getY();
        int shakeCount = (int)(Mth.sin((double)((this.shakeAnim - 0.4F) * 3.1415927F)) * 7.0F);
        Vec3 movement = getDeltaMovement();
        for (int i = 0; i < shakeCount; i++) {
          float xo = (this.random.nextFloat() * 2.0F - 1.0F) * getBbWidth() * 0.5F;
          float zo = (this.random.nextFloat() * 2.0F - 1.0F) * getBbWidth() * 0.5F;
          level().addParticle(ParticleTypes.SPLASH, getX() + (double)xo, (double)(yt + 0.8F), getZ() + (double)zo, movement.x, movement.y, movement.z);
        } 
      } 
    } 
  }
  
  private void cancelShake() {
    this.isShaking = false;
    this.shakeAnim = 0.0F;
    this.shakeAnimO = 0.0F;
  }
  
  public void die(DamageSource source) {
    this.isWet = false;
    this.isShaking = false;
    this.shakeAnimO = 0.0F;
    this.shakeAnim = 0.0F;
    super.die(source);
  }
  
  public float getWetShade(float a) {
    if (!this.isWet)
      return 1.0F; 
    return Math.min(0.75F + Mth.lerp(a, this.shakeAnimO, this.shakeAnim) / 2.0F * 0.25F, 1.0F);
  }
  
  public float getShakeAnim(float a) {
    return Mth.lerp(a, this.shakeAnimO, this.shakeAnim);
  }
  
  public float getHeadRollAngle(float a) {
    return Mth.lerp(a, this.interestedAngleO, this.interestedAngle) * 0.15F * 3.1415927F;
  }
  
  public int getMaxHeadXRot() {
    if (isInSittingPose())
      return 20; 
    return super.getMaxHeadXRot();
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableTo(level, source))
      return false; 
    setOrderedToSit(false);
    return super.hurtServer(level, source, damage);
  }
  
  protected void actuallyHurt(ServerLevel level, DamageSource source, float damage) {
    if (!canArmorAbsorb(source)) {
      super.actuallyHurt(level, source, damage);
      return;
    } 
    ItemStack armorBefore = getBodyArmorItem();
    int damageBefore = armorBefore.getDamageValue();
    int maxDamage = armorBefore.getMaxDamage();
    armorBefore.hurtAndBreak(Mth.ceil(damage), this, EquipmentSlot.BODY);
    if (Crackiness.WOLF_ARMOR.byDamage(damageBefore, maxDamage) != Crackiness.WOLF_ARMOR.byDamage(getBodyArmorItem())) {
      playSound(SoundEvents.WOLF_ARMOR_CRACK);
      level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.ARMADILLO_SCUTE), getX(), getY() + 1.0D, getZ(), 20, 0.2D, 0.1D, 0.2D, 0.1D);
    } 
  }
  
  private boolean canArmorAbsorb(DamageSource source) {
    return (getBodyArmorItem().is(Items.WOLF_ARMOR) && !source.is(DamageTypeTags.BYPASSES_WOLF_ARMOR));
  }
  
  protected void applyTamingSideEffects() {
    if (isTame()) {
      getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0D);
      setHealth(40.0F);
    } else {
      getAttribute(Attributes.MAX_HEALTH).setBaseValue(8.0D);
    } 
  }
  
  protected void hurtArmor(DamageSource damageSource, float damage) {
    doHurtEquipment(damageSource, damage, EquipmentSlot.BODY);
  }
  
  protected boolean canShearEquipment(Player player) {
    return isOwnedBy(player);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (isTame()) {
      if (isFood(itemStack) && getHealth() < getMaxHealth()) {
        feed(player, hand, itemStack, 2.0F, 2.0F);
        return InteractionResult.SUCCESS;
      } 
      if (itemStack.is(ItemTags.WOLF_COLLAR_DYES) && isOwnedBy(player)) {
        DyeColor color = itemStack.<DyeColor>get(DataComponents.DYE);
        if (color != null && color != getCollarColor()) {
          setCollarColor(color);
          itemStack.consume(1, player);
          return InteractionResult.SUCCESS;
        } 
      } else {
        if (isEquippableInSlot(itemStack, EquipmentSlot.BODY) && !isWearingBodyArmor() && isOwnedBy(player) && !isBaby()) {
          setItemSlotAndDropWhenKilled(EquipmentSlot.BODY, itemStack.copyWithCount(1));
          itemStack.consume(1, player);
          return InteractionResult.SUCCESS;
        } 
        if (isInSittingPose() && isWearingBodyArmor() && isOwnedBy(player) && getBodyArmorItem().isDamaged() && getBodyArmorItem().isValidRepairItem(itemStack)) {
          itemStack.shrink(1);
          playSound(SoundEvents.WOLF_ARMOR_REPAIR);
          ItemStack armor = getBodyArmorItem();
          int repairUnit = (int)((float)armor.getMaxDamage() * 0.125F);
          armor.setDamageValue(Math.max(0, armor.getDamageValue() - repairUnit));
          return InteractionResult.SUCCESS;
        } 
        InteractionResult interactionResult = super.mobInteract(player, hand);
        if (!interactionResult.consumesAction() && isOwnedBy(player)) {
          setOrderedToSit(!isOrderedToSit());
          this.jumping = false;
          this.navigation.stop();
          setTarget(null);
          return InteractionResult.SUCCESS.withoutItem();
        } 
        return interactionResult;
      } 
    } else if (!level().isClientSide() && itemStack.is(Items.BONE) && !isAngry()) {
      itemStack.consume(1, player);
      tryToTame(player);
      return InteractionResult.SUCCESS_SERVER;
    } 
    return super.mobInteract(player, hand);
  }
  
  private void tryToTame(Player player) {
    if (this.random.nextInt(3) == 0) {
      tame(player);
      this.navigation.stop();
      setTarget(null);
      setOrderedToSit(true);
      level().broadcastEntityEvent(this, (byte)7);
    } else {
      level().broadcastEntityEvent(this, (byte)6);
    } 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 8) {
      this.isShaking = true;
      this.shakeAnim = 0.0F;
      this.shakeAnimO = 0.0F;
    } else if (id == 56) {
      cancelShake();
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public float getTailAngle() {
    if (isAngry())
      return 1.5393804F; 
    if (isTame()) {
      float maxHealth = getMaxHealth();
      float damageRatio = (maxHealth - getHealth()) / maxHealth;
      return (0.55F - damageRatio * 0.4F) * 3.1415927F;
    } 
    return 0.62831855F;
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.WOLF_FOOD);
  }
  
  public int getMaxSpawnClusterSize() {
    return 8;
  }
  
  public long getPersistentAngerEndTime() {
    return this.entityData.get(DATA_ANGER_END_TIME);
  }
  
  public void setPersistentAngerEndTime(long endTime) {
    this.entityData.set(DATA_ANGER_END_TIME, Long.valueOf(endTime));
  }
  
  public void startPersistentAngerTimer() {
    setTimeToRemainAngry((long)PERSISTENT_ANGER_TIME.sample(this.random));
  }
  
  public EntityReference<LivingEntity> getPersistentAngerTarget() {
    return this.persistentAngerTarget;
  }
  
  public void setPersistentAngerTarget(EntityReference<LivingEntity> persistentAngerTarget) {
    this.persistentAngerTarget = persistentAngerTarget;
  }
  
  public DyeColor getCollarColor() {
    return DyeColor.byId(this.entityData.get(DATA_COLLAR_COLOR).intValue());
  }
  
  private void setCollarColor(DyeColor color) {
    this.entityData.set(DATA_COLLAR_COLOR, Integer.valueOf(color.getId()));
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public Wolf getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Wolf baby = EntityTypes.WOLF.create(level, EntitySpawnReason.BREEDING);
    if (baby != null && partner instanceof Wolf) {
      Wolf partnerWolf = (Wolf)partner;
      if (this.random.nextBoolean()) {
        baby.setVariant(getVariant());
      } else {
        baby.setVariant(partnerWolf.getVariant());
      } 
      if (isTame()) {
        baby.setOwnerReference(getOwnerReference());
        baby.setTame(true, true);
        DyeColor parent1CollarColor = getCollarColor();
        DyeColor parent2CollarColor = partnerWolf.getCollarColor();
        baby.setCollarColor(DyeColor.getMixedColor(level, parent1CollarColor, parent2CollarColor));
      } 
      baby.setSoundVariant(WolfSoundVariants.pickRandomSoundVariant(registryAccess(), this.random));
    } 
    return baby;
  }
  
  public void setIsInterested(boolean value) {
    this.entityData.set(DATA_INTERESTED_ID, Boolean.valueOf(value));
  }
  
  public boolean canMate(Animal partner) {
    Wolf wolf;
    if (partner == this)
      return false; 
    if (!isTame())
      return false; 
    if (partner instanceof Wolf) {
      wolf = (Wolf)partner;
    } else {
      return false;
    } 
    if (!wolf.isTame())
      return false; 
    if (wolf.isInSittingPose())
      return false; 
    return (isInLove() && wolf.isInLove());
  }
  
  public boolean isInterested() {
    return this.entityData.get(DATA_INTERESTED_ID);
  }
  
  public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
    if (target instanceof net.minecraft.world.entity.monster.Creeper || target instanceof net.minecraft.world.entity.monster.Ghast || target instanceof net.minecraft.world.entity.decoration.ArmorStand)
      return false; 
    if (target instanceof Wolf) {
      Wolf wolfTarget = (Wolf)target;
      return (!wolfTarget.isTame() || wolfTarget.getOwner() != owner);
    } 
    if (target instanceof Player) {
      Player playerTarget = (Player)target;
      if (owner instanceof Player) {
        Player playerOwner = (Player)owner;
        if (!playerOwner.canHarmPlayer(playerTarget))
          return false; 
      } 
    } 
    if (target instanceof AbstractHorse) {
      AbstractHorse horse = (AbstractHorse)target;
      if (horse.isTamed())
        return false; 
    } 
    if (target instanceof TamableAnimal) {
      TamableAnimal animal = (TamableAnimal)target;
      return !animal.isTame();
    } 
  }
  
  public boolean canBeLeashed() {
    return !isAngry();
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.6F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  public static boolean checkWolfSpawnRules(EntityType<Wolf> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.WOLVES_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
  
  private class WolfAvoidEntityGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
    private final Wolf wolf;
    
    public WolfAvoidEntityGoal(Wolf wolf, Class<T> avoidClass, float maxDist, double walkSpeedModifier, double sprintSpeedModifier) {
      super(wolf, avoidClass, maxDist, walkSpeedModifier, sprintSpeedModifier);
      this.wolf = wolf;
    }
    
    public boolean canUse() {
      if (super.canUse() && 
        this.toAvoid instanceof Llama)
        return (!this.wolf.isTame() && avoidLlama((Llama)this.toAvoid)); 
      return false;
    }
    
    private boolean avoidLlama(Llama llama) {
      return (llama.getStrength() >= Wolf.this.random.nextInt(5));
    }
    
    public void start() {
      Wolf.this.setTarget(null);
      super.start();
    }
    
    public void tick() {
      Wolf.this.setTarget(null);
      super.tick();
    }
  }
}
