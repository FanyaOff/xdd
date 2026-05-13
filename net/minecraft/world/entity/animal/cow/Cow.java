package net.minecraft.world.entity.animal.cow;

import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.Optional;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Cow extends AbstractCow {
  private static final EntityDataAccessor<Holder<CowVariant>> DATA_VARIANT_ID = SynchedEntityData.defineId(Cow.class, EntityDataSerializers.COW_VARIANT);
  
  private static final EntityDataAccessor<Holder<CowSoundVariant>> DATA_SOUND_VARIANT_ID = SynchedEntityData.defineId(Cow.class, EntityDataSerializers.COW_SOUND_VARIANT);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.7F)
    .withEyeHeight(0.69F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.75F, 0.0F));
  
  public Cow(EntityType<? extends Cow> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    Registry<CowSoundVariant> cowSoundVariants = registryAccess().lookupOrThrow(Registries.COW_SOUND_VARIANT);
    entityData.define(DATA_VARIANT_ID, VariantUtils.getDefaultOrAny(registryAccess(), CowVariants.TEMPERATE));
    Objects.requireNonNull(cowSoundVariants);
    entityData.define(DATA_SOUND_VARIANT_ID, cowSoundVariants.get(CowSoundVariants.CLASSIC).or(cowSoundVariants::getAny).orElseThrow());
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    super.addAdditionalSaveData(output);
    VariantUtils.writeVariant(output, getVariant());
    getSoundVariant().unwrapKey().ifPresent(soundVariant -> output.store("sound_variant", (Codec)ResourceKey.codec(Registries.COW_SOUND_VARIANT), soundVariant));
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    VariantUtils.<CowVariant>readVariant(input, Registries.COW_VARIANT).ifPresent(this::setVariant);
    input.read("sound_variant", ResourceKey.codec(Registries.COW_SOUND_VARIANT))
      .flatMap(soundVariant -> registryAccess().<CowSoundVariant>lookupOrThrow(Registries.COW_SOUND_VARIANT).get(soundVariant)).ifPresent(this::setSoundVariant);
  }
  
  public Cow getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Cow baby = EntityTypes.COW.create(level, EntitySpawnReason.BREEDING);
    if (baby != null && partner instanceof Cow) {
      Cow partnerCow = (Cow)partner;
      baby.setVariant(this.random.nextBoolean() ? getVariant() : partnerCow.getVariant());
    } 
    return baby;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    VariantUtils.<CowVariant>selectVariantToSpawn(SpawnContext.create(level, blockPosition()), Registries.COW_VARIANT).ifPresent(this::setVariant);
    setSoundVariant(CowSoundVariants.pickRandomSoundVariant(registryAccess(), level.getRandom()));
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public void setVariant(Holder<CowVariant> variant) {
    this.entityData.set(DATA_VARIANT_ID, variant);
  }
  
  public Holder<CowVariant> getVariant() {
    return this.entityData.<Holder<CowVariant>>get(DATA_VARIANT_ID);
  }
  
  private Holder<CowSoundVariant> getSoundVariant() {
    return this.entityData.<Holder<CowSoundVariant>>get(DATA_SOUND_VARIANT_ID);
  }
  
  private void setSoundVariant(Holder<CowSoundVariant> soundVariant) {
    this.entityData.set(DATA_SOUND_VARIANT_ID, soundVariant);
  }
  
  protected CowSoundVariant getSoundSet() {
    return getSoundVariant().value();
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.COW_VARIANT)
      return castComponentValue(type, getVariant()); 
    if (type == DataComponents.COW_SOUND_VARIANT)
      return castComponentValue(type, getSoundVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.COW_VARIANT);
    applyImplicitComponentIfPresent(components, DataComponents.COW_SOUND_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.COW_VARIANT) {
      setVariant(Cow.<Holder<CowVariant>>castComponentValue(DataComponents.COW_VARIANT, value));
      return true;
    } 
    if (type == DataComponents.COW_SOUND_VARIANT) {
      setSoundVariant(Cow.<Holder<CowSoundVariant>>castComponentValue(DataComponents.COW_SOUND_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
}
