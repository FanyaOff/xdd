package net.minecraft.world.entity.animal.equine;

import java.util.Objects;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Horse extends AbstractHorse {
  private static final EntityDataAccessor<Integer> DATA_ID_TYPE_VARIANT = SynchedEntityData.defineId(Horse.class, EntityDataSerializers.INT);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.HORSE.getDimensions()
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, EntityTypes.HORSE.getHeight() - 0.125F, 0.0F))
    .scale(0.7F);
  
  private static final int DEFAULT_VARIANT = 0;
  
  public Horse(EntityType<? extends Horse> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void randomizeAttributes(RandomSource random) {
    Objects.requireNonNull(random);
    getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)generateMaxHealth(random::nextInt));
    Objects.requireNonNull(random);
    getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(generateSpeed(random::nextDouble));
    Objects.requireNonNull(random);
    getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(generateJumpStrength(random::nextDouble));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ID_TYPE_VARIANT, Integer.valueOf(0));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Variant", getTypeVariant());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setTypeVariant(input.getIntOr("Variant", 0));
  }
  
  private void setTypeVariant(int i) {
    this.entityData.set(DATA_ID_TYPE_VARIANT, Integer.valueOf(i));
  }
  
  private int getTypeVariant() {
    return this.entityData.get(DATA_ID_TYPE_VARIANT);
  }
  
  private void setVariantAndMarkings(Variant variant, Markings markings) {
    setTypeVariant(variant.getId() & 0xFF | markings.getId() << 8 & 0xFF00);
  }
  
  public Variant getVariant() {
    return Variant.byId(getTypeVariant() & 0xFF);
  }
  
  private void setVariant(Variant variant) {
    setTypeVariant(variant.getId() & 0xFF | getTypeVariant() & 0xFFFFFF00);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.HORSE_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.HORSE_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.HORSE_VARIANT) {
      setVariant(Horse.<Variant>castComponentValue(DataComponents.HORSE_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public Markings getMarkings() {
    return Markings.byId((getTypeVariant() & 0xFF00) >> 8);
  }
  
  protected void playGallopSound(SoundType soundType) {
    super.playGallopSound(soundType);
    if (this.random.nextInt(10) == 0)
      playSound(isBaby() ? SoundEvents.HORSE_BREATHE_BABY : SoundEvents.HORSE_BREATHE, soundType.getVolume() * 0.6F, soundType.getPitch()); 
  }
  
  protected SoundEvent getAmbientSound() {
    return isBaby() ? SoundEvents.HORSE_AMBIENT_BABY : SoundEvents.HORSE_AMBIENT;
  }
  
  protected SoundEvent getDeathSound() {
    return isBaby() ? SoundEvents.HORSE_DEATH_BABY : SoundEvents.HORSE_DEATH;
  }
  
  protected SoundEvent getEatingSound() {
    return isBaby() ? SoundEvents.HORSE_EAT_BABY : SoundEvents.HORSE_EAT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return isBaby() ? SoundEvents.HORSE_HURT_BABY : SoundEvents.HORSE_HURT;
  }
  
  protected SoundEvent getAngrySound() {
    return isBaby() ? SoundEvents.HORSE_ANGRY_BABY : SoundEvents.HORSE_ANGRY;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    boolean shouldOpenInventory = (!isBaby() && isTamed() && player.isSecondaryUseActive());
    if (isVehicle() || shouldOpenInventory || (isBaby() && player.isHolding(Items.GOLDEN_DANDELION)))
      return super.mobInteract(player, hand); 
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.isEmpty()) {
      if (isFood(itemStack))
        return fedFood(player, itemStack); 
      if (!isTamed()) {
        makeMad();
        return InteractionResult.SUCCESS;
      } 
    } 
    return super.mobInteract(player, hand);
  }
  
  public boolean canMate(Animal partner) {
    if (partner == this)
      return false; 
    if (partner instanceof Donkey || partner instanceof Horse)
      return (canParent() && ((AbstractHorse)partner).canParent()); 
    return false;
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    if (partner instanceof Donkey) {
      Mule mule = EntityTypes.MULE.create(level, EntitySpawnReason.BREEDING);
      if (mule != null)
        setOffspringAttributes(partner, mule); 
      return mule;
    } 
    Horse horsePartner = (Horse)partner;
    Horse baby = EntityTypes.HORSE.create(level, EntitySpawnReason.BREEDING);
    if (baby != null) {
      Variant variant;
      Markings markings;
      int selectSkin = this.random.nextInt(9);
      if (selectSkin < 4) {
        variant = getVariant();
      } else if (selectSkin < 8) {
        variant = horsePartner.getVariant();
      } else {
        variant = Util.<Variant>getRandom(Variant.values(), this.random);
      } 
      int selectMarking = this.random.nextInt(5);
      if (selectMarking < 2) {
        markings = getMarkings();
      } else if (selectMarking < 4) {
        markings = horsePartner.getMarkings();
      } else {
        markings = Util.<Markings>getRandom(Markings.values(), this.random);
      } 
      baby.setVariantAndMarkings(variant, markings);
      setOffspringAttributes(partner, baby);
    } 
    return baby;
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    return true;
  }
  
  protected void hurtArmor(DamageSource damageSource, float damage) {
    doHurtEquipment(damageSource, damage, EquipmentSlot.BODY);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    Variant variant;
    RandomSource random = level.getRandom();
    if (groupData instanceof HorseGroupData) {
      variant = ((HorseGroupData)groupData).variant;
    } else {
      variant = Util.<Variant>getRandom(Variant.values(), random);
      groupData = new HorseGroupData(variant);
    } 
    setVariantAndMarkings(variant, Util.<Markings>getRandom(Markings.values(), random));
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public static class HorseGroupData extends AgeableMob.AgeableMobGroupData {
    public final Variant variant;
    
    public HorseGroupData(Variant variant) {
      super(true);
      this.variant = variant;
    }
  }
}
