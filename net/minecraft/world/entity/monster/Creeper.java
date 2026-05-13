package net.minecraft.world.entity.monster;

import java.util.Collection;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class Creeper extends Monster {
  private static final EntityDataAccessor<Integer> DATA_SWELL_DIR = SynchedEntityData.defineId(Creeper.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Boolean> DATA_IS_POWERED = SynchedEntityData.defineId(Creeper.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_IS_IGNITED = SynchedEntityData.defineId(Creeper.class, EntityDataSerializers.BOOLEAN);
  
  private static final boolean DEFAULT_IGNITED = false;
  
  private static final boolean DEFAULT_POWERED = false;
  
  private static final short DEFAULT_MAX_SWELL = 30;
  
  private static final byte DEFAULT_EXPLOSION_RADIUS = 3;
  
  private int oldSwell;
  
  private int swell;
  
  private int maxSwell = 30;
  
  private int explosionRadius = 3;
  
  private boolean droppedSkulls;
  
  public Creeper(EntityType<? extends Creeper> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new FloatGoal(this));
    this.goalSelector.addGoal(2, new SwellGoal(this));
    this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Ocelot.class, 6.0F, 1.0D, 1.2D));
    this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Cat.class, 6.0F, 1.0D, 1.2D));
    this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0D, false));
    this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8D));
    this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class<?>[0]));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.25D);
  }
  
  public int getMaxFallDistance() {
    if (getTarget() == null)
      return getComfortableFallDistance(0.0F); 
    return getComfortableFallDistance(getHealth() - 1.0F);
  }
  
  public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
    boolean damaged = super.causeFallDamage(fallDistance, damageModifier, damageSource);
    this.swell += (int)(fallDistance * 1.5D);
    if (this.swell > this.maxSwell - 5)
      this.swell = this.maxSwell - 5; 
    return damaged;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_SWELL_DIR, Integer.valueOf(-1));
    entityData.define(DATA_IS_POWERED, Boolean.valueOf(false));
    entityData.define(DATA_IS_IGNITED, Boolean.valueOf(false));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("powered", isPowered());
    output.putShort("Fuse", (short)this.maxSwell);
    output.putByte("ExplosionRadius", (byte)this.explosionRadius);
    output.putBoolean("ignited", isIgnited());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.entityData.set(DATA_IS_POWERED, Boolean.valueOf(input.getBooleanOr("powered", false)));
    this.maxSwell = input.getShortOr("Fuse", (short)30);
    this.explosionRadius = input.getByteOr("ExplosionRadius", (byte)3);
    if (input.getBooleanOr("ignited", false))
      ignite(); 
  }
  
  public void tick() {
    if (isAlive()) {
      this.oldSwell = this.swell;
      if (isIgnited())
        setSwellDir(1); 
      int swellDir = getSwellDir();
      if (swellDir > 0 && this.swell == 0) {
        playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.5F);
        gameEvent(GameEvent.PRIME_FUSE);
      } 
      this.swell += swellDir;
      if (this.swell < 0)
        this.swell = 0; 
      if (this.swell >= this.maxSwell) {
        this.swell = this.maxSwell;
        explodeCreeper();
      } 
    } 
    super.tick();
  }
  
  public void setTarget(LivingEntity target) {
    if (target instanceof net.minecraft.world.entity.animal.goat.Goat)
      return; 
    super.setTarget(target);
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.CREEPER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.CREEPER_DEATH;
  }
  
  public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
    if (shouldDropLoot(level) && isPowered() && !this.droppedSkulls)
      entity.dropFromLootTable(level, source, false, BuiltInLootTables.CHARGED_CREEPER, itemStack -> {
            entity.spawnAtLocation(level, itemStack);
            this.droppedSkulls = true;
          }); 
    return super.killedEntity(level, entity, source);
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    return true;
  }
  
  public boolean isPowered() {
    return this.entityData.get(DATA_IS_POWERED);
  }
  
  public float getSwelling(float a) {
    return Mth.lerp(a, (float)this.oldSwell, (float)this.swell) / (float)(this.maxSwell - 2);
  }
  
  public int getSwellDir() {
    return this.entityData.get(DATA_SWELL_DIR);
  }
  
  public void setSwellDir(int dir) {
    this.entityData.set(DATA_SWELL_DIR, Integer.valueOf(dir));
  }
  
  public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
    super.thunderHit(level, lightningBolt);
    this.entityData.set(DATA_IS_POWERED, Boolean.valueOf(true));
  }
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (itemStack.is(ItemTags.CREEPER_IGNITERS)) {
      SoundEvent soundEvent = itemStack.is(Items.FIRE_CHARGE) ? SoundEvents.FIRECHARGE_USE : SoundEvents.FLINTANDSTEEL_USE;
      level().playSound(player, getX(), getY(), getZ(), soundEvent, getSoundSource(), 1.0F, this.random.nextFloat() * 0.4F + 0.8F);
      if (!level().isClientSide()) {
        ignite();
        if (!itemStack.isDamageableItem()) {
          itemStack.shrink(1);
        } else {
          itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
        } 
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  private void explodeCreeper() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      float explosionMultiplier = isPowered() ? 2.0F : 1.0F;
      this.dead = true;
      serverLevel.explode(this, getX(), getY(), getZ(), (float)this.explosionRadius * explosionMultiplier, Level.ExplosionInteraction.MOB);
      spawnLingeringCloud();
      triggerOnDeathMobEffects(serverLevel, Entity.RemovalReason.KILLED);
      discard();
    } 
  }
  
  private void spawnLingeringCloud() {
    Collection<MobEffectInstance> activeEffects = getActiveEffects();
    if (!activeEffects.isEmpty()) {
      AreaEffectCloud cloud = new AreaEffectCloud(level(), getX(), getY(), getZ());
      cloud.setRadius(2.5F);
      cloud.setRadiusOnUse(-0.5F);
      cloud.setWaitTime(10);
      cloud.setDuration(300);
      cloud.setPotionDurationScale(0.25F);
      cloud.setRadiusPerTick(-cloud.getRadius() / (float)cloud.getDuration());
      for (MobEffectInstance mobEffect : activeEffects)
        cloud.addEffect(new MobEffectInstance(mobEffect)); 
      level().addFreshEntity(cloud);
    } 
  }
  
  public boolean isIgnited() {
    return this.entityData.get(DATA_IS_IGNITED);
  }
  
  public void ignite() {
    this.entityData.set(DATA_IS_IGNITED, Boolean.valueOf(true));
  }
}
