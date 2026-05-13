package net.minecraft.world.entity.animal.pig;

import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ItemBasedSteering;
import net.minecraft.world.entity.ItemSteerable;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Pig extends Animal implements ItemSteerable {
  private static final EntityDataAccessor<Integer> DATA_BOOST_TIME = SynchedEntityData.defineId(Pig.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Holder<PigVariant>> DATA_VARIANT_ID = SynchedEntityData.defineId(Pig.class, EntityDataSerializers.PIG_VARIANT);
  
  private static final EntityDataAccessor<Holder<PigSoundVariant>> DATA_SOUND_VARIANT_ID = SynchedEntityData.defineId(Pig.class, EntityDataSerializers.PIG_SOUND_VARIANT);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.45F)
    .withEyeHeight(0.40625F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.5F, 0.0F));
  
  private final ItemBasedSteering steering;
  
  public Pig(EntityType<? extends Pig> type, Level level) {
    super((EntityType)type, level);
    this.steering = new ItemBasedSteering(this.entityData, DATA_BOOST_TIME);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new PanicGoal(this, 1.25D));
    this.goalSelector.addGoal(3, new BreedGoal(this, 1.0D));
    this.goalSelector.addGoal(4, new TemptGoal(this, 1.2D, i -> i.is(Items.CARROT_ON_A_STICK), false));
    this.goalSelector.addGoal(4, new TemptGoal(this, 1.2D, i -> i.is(ItemTags.PIG_FOOD), false));
    this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.1D));
    this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 10.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.25D);
  }
  
  public LivingEntity getControllingPassenger() {
    if (isSaddled()) {
      Entity entity = getFirstPassenger();
      if (entity instanceof Player) {
        Player player = (Player)entity;
        if (player.isHolding(Items.CARROT_ON_A_STICK))
          return player; 
      } 
    } 
    return super.getControllingPassenger();
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_BOOST_TIME.equals(accessor) && level().isClientSide())
      this.steering.onSynced(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    Registry<PigSoundVariant> pigSoundVariants = registryAccess().lookupOrThrow(Registries.PIG_SOUND_VARIANT);
    entityData.define(DATA_BOOST_TIME, Integer.valueOf(0));
    entityData.define(DATA_VARIANT_ID, VariantUtils.getDefaultOrAny(registryAccess(), PigVariants.DEFAULT));
    Objects.requireNonNull(pigSoundVariants);
    entityData.define(DATA_SOUND_VARIANT_ID, pigSoundVariants.get(PigSoundVariants.CLASSIC).or(pigSoundVariants::getAny).orElseThrow());
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    VariantUtils.writeVariant(output, getVariant());
    getSoundVariant().unwrapKey().ifPresent(soundVariant -> output.store("sound_variant", (Codec)ResourceKey.codec(Registries.PIG_SOUND_VARIANT), soundVariant));
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    VariantUtils.<PigVariant>readVariant(input, Registries.PIG_VARIANT).ifPresent(this::setVariant);
    input.read("sound_variant", ResourceKey.codec(Registries.PIG_SOUND_VARIANT))
      .flatMap(soundVariant -> registryAccess().<PigSoundVariant>lookupOrThrow(Registries.PIG_SOUND_VARIANT).get(soundVariant)).ifPresent(this::setSoundVariant);
  }
  
  protected SoundEvent getAmbientSound() {
    return getSoundSet().ambientSound().value();
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return getSoundSet().hurtSound().value();
  }
  
  protected SoundEvent getDeathSound() {
    return getSoundSet().deathSound().value();
  }
  
  protected void playEatingSound() {
    makeSound(getSoundSet().eatSound().value());
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(getSoundSet().stepSound().value(), 0.15F, 1.0F);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    boolean hasFood = isFood(player.getItemInHand(hand));
    if (!hasFood && isSaddled() && !isVehicle() && !player.isSecondaryUseActive()) {
      if (!level().isClientSide())
        player.startRiding(this); 
      return InteractionResult.SUCCESS;
    } 
    InteractionResult interactionResult = super.mobInteract(player, hand);
    if (!interactionResult.consumesAction()) {
      ItemStack itemStack = player.getItemInHand(hand);
      if (isEquippableInSlot(itemStack, EquipmentSlot.SADDLE))
        return itemStack.interactLivingEntity(player, this, hand); 
      return InteractionResult.PASS;
    } 
    return interactionResult;
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    if (slot == EquipmentSlot.SADDLE)
      return (isAlive() && !isBaby()); 
    return super.canUseSlot(slot);
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.SADDLE || super.canDispenserEquipIntoSlot(slot));
  }
  
  protected Holder<SoundEvent> getEquipSound(EquipmentSlot slot, ItemStack stack, Equippable equippable) {
    if (slot == EquipmentSlot.SADDLE)
      return SoundEvents.PIG_SADDLE; 
    return super.getEquipSound(slot, stack, equippable);
  }
  
  public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
    if (level.getDifficulty() != Difficulty.PEACEFUL) {
      ZombifiedPiglin zombifiedPiglin = convertTo(EntityTypes.ZOMBIFIED_PIGLIN, ConversionParams.single(this, false, true), zp -> {
            zp.populateDefaultEquipmentSlots(getRandom(), level.getCurrentDifficultyAt(blockPosition()));
            zp.setPersistenceRequired();
          });
      if (zombifiedPiglin == null)
        super.thunderHit(level, lightningBolt); 
    } else {
      super.thunderHit(level, lightningBolt);
    } 
  }
  
  protected void tickRidden(Player controller, Vec3 riddenInput) {
    super.tickRidden(controller, riddenInput);
    setRot(controller.getYRot(), controller.getXRot() * 0.5F);
    this.yRotO = this.yBodyRot = this.yHeadRot = getYRot();
    this.steering.tickBoost();
  }
  
  protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
    return new Vec3(0.0D, 0.0D, 1.0D);
  }
  
  protected float getRiddenSpeed(Player controller) {
    return (float)(getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.225D * (double)this.steering.boostFactor());
  }
  
  public boolean boost() {
    return this.steering.boost(getRandom());
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public Pig getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Pig baby = EntityTypes.PIG.create(level, EntitySpawnReason.BREEDING);
    if (baby != null && partner instanceof Pig) {
      Pig partnerPig = (Pig)partner;
      baby.setVariant(this.random.nextBoolean() ? getVariant() : partnerPig.getVariant());
    } 
    return baby;
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.PIG_FOOD);
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.6F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  private void setVariant(Holder<PigVariant> variant) {
    this.entityData.set(DATA_VARIANT_ID, variant);
  }
  
  public Holder<PigVariant> getVariant() {
    return this.entityData.<Holder<PigVariant>>get(DATA_VARIANT_ID);
  }
  
  private Holder<PigSoundVariant> getSoundVariant() {
    return this.entityData.<Holder<PigSoundVariant>>get(DATA_SOUND_VARIANT_ID);
  }
  
  private void setSoundVariant(Holder<PigSoundVariant> soundVariant) {
    this.entityData.set(DATA_SOUND_VARIANT_ID, soundVariant);
  }
  
  private PigSoundVariant.PigSoundSet getSoundSet() {
    return isBaby() ? getSoundVariant().value().babySounds() : getSoundVariant().value().adultSounds();
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.PIG_VARIANT)
      return castComponentValue(type, getVariant()); 
    if (type == DataComponents.PIG_SOUND_VARIANT)
      return castComponentValue(type, getSoundVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.PIG_VARIANT);
    applyImplicitComponentIfPresent(components, DataComponents.PIG_SOUND_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.PIG_VARIANT) {
      setVariant(Pig.<Holder<PigVariant>>castComponentValue(DataComponents.PIG_VARIANT, value));
      return true;
    } 
    if (type == DataComponents.PIG_SOUND_VARIANT) {
      setSoundVariant(Pig.<Holder<PigSoundVariant>>castComponentValue(DataComponents.PIG_SOUND_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    VariantUtils.<PigVariant>selectVariantToSpawn(SpawnContext.create(level, blockPosition()), Registries.PIG_VARIANT).ifPresent(this::setVariant);
    setSoundVariant(PigSoundVariants.pickRandomSoundVariant(registryAccess(), level.getRandom()));
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
}
