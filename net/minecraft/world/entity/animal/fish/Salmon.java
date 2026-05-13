package net.minecraft.world.entity.animal.fish;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Salmon extends AbstractSchoolingFish {
  private static final String TAG_TYPE = "type";
  
  private static final EntityDataAccessor<Integer> DATA_TYPE = SynchedEntityData.defineId(Salmon.class, EntityDataSerializers.INT);
  
  public Salmon(EntityType<? extends Salmon> type, Level level) {
    super((EntityType)type, level);
    refreshDimensions();
  }
  
  public int getMaxSchoolSize() {
    return 5;
  }
  
  public ItemStack getBucketItemStack() {
    return new ItemStack(Items.SALMON_BUCKET);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.SALMON_AMBIENT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.SALMON_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.SALMON_HURT;
  }
  
  protected SoundEvent getFlopSound() {
    return SoundEvents.SALMON_FLOP;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_TYPE, Integer.valueOf(Variant.DEFAULT.id()));
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (DATA_TYPE.equals(accessor))
      refreshDimensions(); 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("type", Variant.CODEC, getVariant());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setVariant(input.<Variant>read("type", Variant.CODEC).orElse(Variant.DEFAULT));
  }
  
  public void saveToBucketTag(ItemStack bucket) {
    Bucketable.saveDefaultDataToBucketTag(this, bucket);
    bucket.copyFrom(DataComponents.SALMON_SIZE, this);
  }
  
  private void setVariant(Variant variant) {
    this.entityData.set(DATA_TYPE, Integer.valueOf(variant.id));
  }
  
  public Variant getVariant() {
    return Variant.BY_ID.apply(this.entityData.get(DATA_TYPE).intValue());
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.SALMON_SIZE)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.SALMON_SIZE);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.SALMON_SIZE) {
      setVariant(Salmon.<Variant>castComponentValue(DataComponents.SALMON_SIZE, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    WeightedList.Builder<Variant> builder = WeightedList.builder();
    builder.add(Variant.SMALL, 30);
    builder.add(Variant.MEDIUM, 50);
    builder.add(Variant.LARGE, 15);
    builder.build().getRandom(this.random).ifPresent(this::setVariant);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public float getSalmonScale() {
    return (getVariant()).boundingBoxScale;
  }
  
  protected EntityDimensions getDefaultDimensions(Pose pose) {
    return super.getDefaultDimensions(pose).scale(getSalmonScale());
  }
  
  public enum Variant implements StringRepresentable {
    SMALL("small", 0, 0.5F),
    MEDIUM("medium", 1, 1.0F),
    LARGE("large", 2, 1.5F);
    
    public static final Variant DEFAULT = MEDIUM;
    
    public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
    
    private static final IntFunction<Variant> BY_ID = ByIdMap.continuous(Variant::id, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);
    
    public static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Variant::id);
    
    private final String name;
    
    private final int id;
    
    private final float boundingBoxScale;
    
    Variant(String name, int id, float boundingBoxScale) {
      this.name = name;
      this.id = id;
      this.boundingBoxScale = boundingBoxScale;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    private int id() {
      return this.id;
    }
  }
}
