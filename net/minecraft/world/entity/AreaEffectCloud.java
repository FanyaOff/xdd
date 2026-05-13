package net.minecraft.world.entity;

import com.google.common.collect.Maps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class AreaEffectCloud extends Entity implements TraceableEntity {
  private static final int TIME_BETWEEN_APPLICATIONS = 5;
  
  private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(AreaEffectCloud.class, EntityDataSerializers.FLOAT);
  
  private static final EntityDataAccessor<Boolean> DATA_WAITING = SynchedEntityData.defineId(AreaEffectCloud.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<ParticleOptions> DATA_PARTICLE = SynchedEntityData.defineId(AreaEffectCloud.class, EntityDataSerializers.PARTICLE);
  
  private static final float MAX_RADIUS = 32.0F;
  
  private static final int DEFAULT_AGE = 0;
  
  private static final int DEFAULT_DURATION_ON_USE = 0;
  
  private static final float DEFAULT_RADIUS_ON_USE = 0.0F;
  
  private static final float DEFAULT_RADIUS_PER_TICK = 0.0F;
  
  private static final float DEFAULT_POTION_DURATION_SCALE = 1.0F;
  
  private static final float MINIMAL_RADIUS = 0.5F;
  
  private static final float DEFAULT_RADIUS = 3.0F;
  
  public static final float DEFAULT_WIDTH = 6.0F;
  
  public static final float HEIGHT = 0.5F;
  
  public static final int INFINITE_DURATION = -1;
  
  public static final int DEFAULT_LINGERING_DURATION = 600;
  
  private static final int DEFAULT_WAIT_TIME = 20;
  
  private static final int DEFAULT_REAPPLICATION_DELAY = 20;
  
  private static final ColorParticleOption DEFAULT_PARTICLE = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, -1);
  
  private ParticleOptions customParticle;
  
  private PotionContents potionContents = PotionContents.EMPTY;
  
  private float potionDurationScale = 1.0F;
  
  private final Map<Entity, Integer> victims = Maps.newHashMap();
  
  private int duration = -1;
  
  private int waitTime = 20;
  
  private int reapplicationDelay = 20;
  
  private int durationOnUse = 0;
  
  private float radiusOnUse = 0.0F;
  
  private float radiusPerTick = 0.0F;
  
  private EntityReference<LivingEntity> owner;
  
  public AreaEffectCloud(EntityType<? extends AreaEffectCloud> type, Level level) {
    super(type, level);
    this.noPhysics = true;
  }
  
  public AreaEffectCloud(Level level, double x, double y, double z) {
    this(EntityTypes.AREA_EFFECT_CLOUD, level);
    setPos(x, y, z);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_RADIUS, Float.valueOf(3.0F));
    entityData.define(DATA_WAITING, Boolean.valueOf(false));
    entityData.define(DATA_PARTICLE, DEFAULT_PARTICLE);
  }
  
  public void setRadius(float radius) {
    if (!level().isClientSide())
      getEntityData().set(DATA_RADIUS, Float.valueOf(Mth.clamp(radius, 0.0F, 32.0F))); 
  }
  
  public void refreshDimensions() {
    double x = getX();
    double y = getY();
    double z = getZ();
    super.refreshDimensions();
    setPos(x, y, z);
  }
  
  public float getRadius() {
    return getEntityData().get(DATA_RADIUS);
  }
  
  public void setPotionContents(PotionContents contents) {
    this.potionContents = contents;
    updateParticle();
  }
  
  public void setCustomParticle(ParticleOptions customParticle) {
    this.customParticle = customParticle;
    updateParticle();
  }
  
  public void setPotionDurationScale(float scale) {
    this.potionDurationScale = scale;
  }
  
  private void updateParticle() {
    if (this.customParticle != null) {
      this.entityData.set(DATA_PARTICLE, this.customParticle);
    } else {
      int color = ARGB.opaque(this.potionContents.getColor());
      this.entityData.set(DATA_PARTICLE, ColorParticleOption.create(DEFAULT_PARTICLE.getType(), color));
    } 
  }
  
  public void addEffect(MobEffectInstance effect) {
    setPotionContents(this.potionContents.withEffectAdded(effect));
  }
  
  public ParticleOptions getParticle() {
    return getEntityData().<ParticleOptions>get(DATA_PARTICLE);
  }
  
  protected void setWaiting(boolean waiting) {
    getEntityData().set(DATA_WAITING, Boolean.valueOf(waiting));
  }
  
  public boolean isWaiting() {
    return getEntityData().get(DATA_WAITING);
  }
  
  public int getDuration() {
    return this.duration;
  }
  
  public void setDuration(int duration) {
    this.duration = duration;
  }
  
  public void tick() {
    super.tick();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      serverTick(serverLevel);
    } else {
      clientTick();
    } 
  }
  
  private void clientTick() {
    int particleCount;
    float particleRadius;
    boolean isWaiting = isWaiting();
    float radius = getRadius();
    if (isWaiting && this.random.nextBoolean())
      return; 
    ParticleOptions particle = getParticle();
    if (isWaiting) {
      particleCount = 2;
      particleRadius = 0.2F;
    } else {
      particleCount = Mth.ceil(3.1415927F * radius * radius);
      particleRadius = radius;
    } 
    for (int i = 0; i < particleCount; i++) {
      float angle = this.random.nextFloat() * 6.2831855F;
      float distance = Mth.sqrt(this.random.nextFloat()) * particleRadius;
      double x = getX() + (double)(Mth.cos((double)angle) * distance);
      double y = getY();
      double z = getZ() + (double)(Mth.sin((double)angle) * distance);
      if (particle.getType() == ParticleTypes.ENTITY_EFFECT) {
        if (isWaiting && this.random.nextBoolean()) {
          level().addAlwaysVisibleParticle(DEFAULT_PARTICLE, x, y, z, 0.0D, 0.0D, 0.0D);
        } else {
          level().addAlwaysVisibleParticle(particle, x, y, z, 0.0D, 0.0D, 0.0D);
        } 
      } else if (isWaiting) {
        level().addAlwaysVisibleParticle(particle, x, y, z, 0.0D, 0.0D, 0.0D);
      } else {
        level().addAlwaysVisibleParticle(particle, x, y, z, (0.5D - this.random.nextDouble()) * 0.15D, 0.009999999776482582D, (0.5D - this.random.nextDouble()) * 0.15D);
      } 
    } 
  }
  
  private void serverTick(ServerLevel serverLevel) {
    if (this.duration != -1 && this.tickCount - this.waitTime >= this.duration) {
      discard();
      return;
    } 
    boolean isWaiting = isWaiting();
    boolean shouldWait = (this.tickCount < this.waitTime);
    if (isWaiting != shouldWait)
      setWaiting(shouldWait); 
    if (shouldWait)
      return; 
    float radius = getRadius();
    if (this.radiusPerTick != 0.0F) {
      radius += this.radiusPerTick;
      if (radius < 0.5F) {
        discard();
        return;
      } 
      setRadius(radius);
    } 
    if (this.tickCount % 5 == 0) {
      this.victims.entrySet().removeIf(entry -> (this.tickCount >= (Integer)entry.getValue()));
      if (!this.potionContents.hasEffects()) {
        this.victims.clear();
      } else {
        List<MobEffectInstance> allEffects = new ArrayList<>();
        Objects.requireNonNull(allEffects);
        this.potionContents.forEachEffect(allEffects::add, this.potionDurationScale);
        List<LivingEntity> entities = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox());
        if (!entities.isEmpty())
          for (LivingEntity entity : entities) {
            Objects.requireNonNull(entity);
            if (this.victims.containsKey(entity) || !entity.isAffectedByPotions() || allEffects.stream().noneMatch(entity::canBeAffected))
              continue; 
            double xd = entity.getX() - getX();
            double zd = entity.getZ() - getZ();
            double dist = xd * xd + zd * zd;
            if (dist <= (double)(radius * radius)) {
              this.victims.put(entity, Integer.valueOf(this.tickCount + this.reapplicationDelay));
              for (MobEffectInstance effect : allEffects) {
                if (effect.getEffect().value().isInstantaneous()) {
                  effect.getEffect().value().applyInstantaneousEffect(serverLevel, this, getOwner(), entity, effect.getAmplifier(), 0.5D);
                  continue;
                } 
                entity.addEffect(new MobEffectInstance(effect), this);
              } 
              if (this.radiusOnUse != 0.0F) {
                radius += this.radiusOnUse;
                if (radius < 0.5F) {
                  discard();
                  return;
                } 
                setRadius(radius);
              } 
              if (this.durationOnUse != 0 && this.duration != -1) {
                this.duration += this.durationOnUse;
                if (this.duration <= 0) {
                  discard();
                  return;
                } 
              } 
            } 
          }  
      } 
    } 
  }
  
  public float getRadiusOnUse() {
    return this.radiusOnUse;
  }
  
  public void setRadiusOnUse(float radiusOnUse) {
    this.radiusOnUse = radiusOnUse;
  }
  
  public float getRadiusPerTick() {
    return this.radiusPerTick;
  }
  
  public void setRadiusPerTick(float radiusPerTick) {
    this.radiusPerTick = radiusPerTick;
  }
  
  public int getDurationOnUse() {
    return this.durationOnUse;
  }
  
  public void setDurationOnUse(int durationOnUse) {
    this.durationOnUse = durationOnUse;
  }
  
  public int getWaitTime() {
    return this.waitTime;
  }
  
  public void setWaitTime(int waitTime) {
    this.waitTime = waitTime;
  }
  
  public void setOwner(LivingEntity owner) {
    this.owner = EntityReference.of(owner);
  }
  
  public LivingEntity getOwner() {
    return EntityReference.getLivingEntity(this.owner, level());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    this.tickCount = input.getIntOr("Age", 0);
    this.duration = input.getIntOr("Duration", -1);
    this.waitTime = input.getIntOr("WaitTime", 20);
    this.reapplicationDelay = input.getIntOr("ReapplicationDelay", 20);
    this.durationOnUse = input.getIntOr("DurationOnUse", 0);
    this.radiusOnUse = input.getFloatOr("RadiusOnUse", 0.0F);
    this.radiusPerTick = input.getFloatOr("RadiusPerTick", 0.0F);
    setRadius(input.getFloatOr("Radius", 3.0F));
    this.owner = EntityReference.read(input, "Owner");
    setCustomParticle(input.<ParticleOptions>read("custom_particle", ParticleTypes.CODEC).orElse(null));
    setPotionContents(input.<PotionContents>read("potion_contents", PotionContents.CODEC).orElse(PotionContents.EMPTY));
    this.potionDurationScale = input.getFloatOr("potion_duration_scale", 1.0F);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.putInt("Age", this.tickCount);
    output.putInt("Duration", this.duration);
    output.putInt("WaitTime", this.waitTime);
    output.putInt("ReapplicationDelay", this.reapplicationDelay);
    output.putInt("DurationOnUse", this.durationOnUse);
    output.putFloat("RadiusOnUse", this.radiusOnUse);
    output.putFloat("RadiusPerTick", this.radiusPerTick);
    output.putFloat("Radius", getRadius());
    output.storeNullable("custom_particle", ParticleTypes.CODEC, this.customParticle);
    EntityReference.store(this.owner, output, "Owner");
    if (!this.potionContents.equals(PotionContents.EMPTY))
      output.store("potion_contents", PotionContents.CODEC, this.potionContents); 
    if (this.potionDurationScale != 1.0F)
      output.putFloat("potion_duration_scale", this.potionDurationScale); 
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_RADIUS.equals(accessor))
      refreshDimensions(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  public PushReaction getPistonPushReaction() {
    return PushReaction.IGNORE;
  }
  
  public EntityDimensions getDimensions(Pose pose) {
    return EntityDimensions.scalable(getRadius() * 2.0F, 0.5F);
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.POTION_CONTENTS)
      return castComponentValue(type, this.potionContents); 
    if (type == DataComponents.POTION_DURATION_SCALE)
      return castComponentValue(type, Float.valueOf(this.potionDurationScale)); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.POTION_CONTENTS);
    applyImplicitComponentIfPresent(components, DataComponents.POTION_DURATION_SCALE);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.POTION_CONTENTS) {
      setPotionContents(AreaEffectCloud.<PotionContents>castComponentValue(DataComponents.POTION_CONTENTS, value));
      return true;
    } 
    if (type == DataComponents.POTION_DURATION_SCALE) {
      setPotionDurationScale(castComponentValue(DataComponents.POTION_DURATION_SCALE, value).floatValue());
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
}
