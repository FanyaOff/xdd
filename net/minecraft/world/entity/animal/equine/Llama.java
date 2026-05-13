package net.minecraft.world.entity.animal.equine;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LlamaFollowCaravanGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Llama extends AbstractChestedHorse implements RangedAttackMob {
  private static final int MAX_STRENGTH = 5;
  
  private static final EntityDataAccessor<Integer> DATA_STRENGTH_ID = SynchedEntityData.defineId(Llama.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Integer> DATA_VARIANT_ID = SynchedEntityData.defineId(Llama.class, EntityDataSerializers.INT);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.LLAMA.getDimensions()
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, EntityTypes.LLAMA.getHeight() - 0.25F, -0.3F))
    
    .scale(0.5F);
  
  private boolean didSpit;
  
  private Llama caravanHead;
  
  private Llama caravanTail;
  
  public enum Variant implements StringRepresentable {
    CREAMY(0, "creamy"),
    WHITE(1, "white"),
    BROWN(2, "brown"),
    GRAY(3, "gray");
    
    public static final Variant DEFAULT = CREAMY;
    
    private static final IntFunction<Variant> BY_ID = ByIdMap.continuous(Variant::getId, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);
    
    public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
    
    @Deprecated
    public static final Codec<Variant> LEGACY_CODEC = Codec.INT.xmap(BY_ID::apply, Variant::getId);
    
    static {
      Objects.requireNonNull(BY_ID);
    }
    
    public static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Variant::getId);
    
    private final int id;
    
    private final String name;
    
    Variant(int id, String name) {
      this.id = id;
      this.name = name;
    }
    
    public int getId() {
      return this.id;
    }
    
    public static Variant byId(int id) {
      return BY_ID.apply(id);
    }
    
    public String getSerializedName() {
      return this.name;
    }
  }
  
  public Llama(EntityType<? extends Llama> type, Level level) {
    super((EntityType)type, level);
    getNavigation().setRequiredPathLength(40.0F);
  }
  
  public boolean isTraderLlama() {
    return false;
  }
  
  private void setStrength(int strength) {
    this.entityData.set(DATA_STRENGTH_ID, Integer.valueOf(Math.max(1, Math.min(5, strength))));
  }
  
  private void setRandomStrength(RandomSource random) {
    int maxStrength = (random.nextFloat() < 0.04F) ? 5 : 3;
    setStrength(1 + random.nextInt(maxStrength));
  }
  
  public int getStrength() {
    return this.entityData.get(DATA_STRENGTH_ID);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Variant", Variant.LEGACY_CODEC, getVariant());
    output.putInt("Strength", getStrength());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setStrength(input.getIntOr("Strength", 0));
    super.readAdditionalSaveData(input);
    setVariant(input.<Variant>read("Variant", Variant.LEGACY_CODEC).orElse(Variant.DEFAULT));
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new RunAroundLikeCrazyGoal(this, 1.2D));
    this.goalSelector.addGoal(2, new LlamaFollowCaravanGoal(this, 2.0999999046325684D));
    this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.25D, 40, 20.0F));
    this.goalSelector.addGoal(3, new PanicGoal(this, 1.2D));
    this.goalSelector.addGoal(4, new BreedGoal(this, 1.0D));
    this.goalSelector.addGoal(5, new TemptGoal(this, 1.25D, i -> i.is(ItemTags.LLAMA_TEMPT_ITEMS), false));
    this.goalSelector.addGoal(6, new FollowParentGoal(this, 1.0D));
    this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.7D));
    this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
    this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new LlamaHurtByTargetGoal(this));
    this.targetSelector.addGoal(2, new LlamaAttackWolfGoal(this));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return createBaseChestedHorseAttributes();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_STRENGTH_ID, Integer.valueOf(0));
    entityData.define(DATA_VARIANT_ID, Integer.valueOf(0));
  }
  
  public Variant getVariant() {
    return Variant.byId(this.entityData.get(DATA_VARIANT_ID).intValue());
  }
  
  private void setVariant(Variant variant) {
    this.entityData.set(DATA_VARIANT_ID, Integer.valueOf(variant.id));
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.LLAMA_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.LLAMA_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.LLAMA_VARIANT) {
      setVariant(Llama.<Variant>castComponentValue(DataComponents.LLAMA_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.LLAMA_FOOD);
  }
  
  protected boolean handleEating(Player player, ItemStack itemStack) {
    int ageUp = 0;
    int temper = 0;
    float heal = 0.0F;
    boolean itemUsed = false;
    if (itemStack.is(Items.WHEAT)) {
      ageUp = 10;
      temper = 3;
      heal = 2.0F;
    } else if (itemStack.is(Items.HAY_BLOCK)) {
      ageUp = 90;
      temper = 6;
      heal = 10.0F;
      if (isTamed() && getAge() == 0 && canFallInLove()) {
        itemUsed = true;
        setInLove(player);
      } 
    } 
    if (getHealth() < getMaxHealth() && heal > 0.0F) {
      heal(heal);
      itemUsed = true;
    } 
    if (isBaby() && ageUp > 0 && !isAgeLocked()) {
      level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), 0.0D, 0.0D, 0.0D);
      if (!level().isClientSide()) {
        ageUp(ageUp);
        itemUsed = true;
      } 
    } 
    if (temper > 0 && (itemUsed || !isTamed()) && getTemper() < getMaxTemper() && 
      !level().isClientSide()) {
      modifyTemper(temper);
      itemUsed = true;
    } 
    if (itemUsed && 
      !isSilent()) {
      SoundEvent eatingSound = getEatingSound();
      if (eatingSound != null)
        level().playSound(null, getX(), getY(), getZ(), getEatingSound(), getSoundSource(), 1.0F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F); 
    } 
    return itemUsed;
  }
  
  public boolean isImmobile() {
    return (isDeadOrDying() || isEating());
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    Variant variant;
    RandomSource random = level.getRandom();
    setRandomStrength(random);
    if (groupData instanceof LlamaGroupData) {
      variant = ((LlamaGroupData)groupData).variant;
    } else {
      variant = Util.<Variant>getRandom(Variant.values(), random);
      groupData = new LlamaGroupData(variant);
    } 
    setVariant(variant);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  private static class LlamaGroupData extends AgeableMob.AgeableMobGroupData {
    public final Llama.Variant variant;
    
    private LlamaGroupData(Llama.Variant variant) {
      super(true);
      this.variant = variant;
    }
  }
  
  protected boolean canPerformRearing() {
    return false;
  }
  
  protected SoundEvent getAngrySound() {
    return SoundEvents.LLAMA_ANGRY;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.LLAMA_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.LLAMA_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.LLAMA_DEATH;
  }
  
  protected SoundEvent getEatingSound() {
    return SoundEvents.LLAMA_EAT;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.LLAMA_STEP, 0.15F, 1.0F);
  }
  
  protected void playChestEquipsSound() {
    playSound(SoundEvents.LLAMA_CHEST, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
  }
  
  public int getInventoryColumns() {
    return hasChest() ? getStrength() : 0;
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    return true;
  }
  
  public int getMaxTemper() {
    return 30;
  }
  
  public boolean canMate(Animal partner) {
    if (partner != this && partner instanceof Llama) {
      Llama llama = (Llama)partner;
      if (canParent() && llama.canParent())
        return true; 
    } 
    return false;
  }
  
  public Llama getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Llama baby = makeNewLlama();
    if (baby != null) {
      setOffspringAttributes(partner, baby);
      Llama otherLlama = (Llama)partner;
      int babyStrength = this.random.nextInt(Math.max(getStrength(), otherLlama.getStrength())) + 1;
      if (this.random.nextFloat() < 0.03F)
        babyStrength++; 
      baby.setStrength(babyStrength);
      baby.setVariant(this.random.nextBoolean() ? getVariant() : otherLlama.getVariant());
    } 
    return baby;
  }
  
  protected Llama makeNewLlama() {
    return EntityTypes.LLAMA.create(level(), EntitySpawnReason.BREEDING);
  }
  
  private void spit(LivingEntity target) {
    LlamaSpit spit = new LlamaSpit(level(), this);
    double xd = target.getX() - getX();
    double yd = target.getY(0.3333333333333333D) - spit.getY();
    double zd = target.getZ() - getZ();
    double yo = Math.sqrt(xd * xd + zd * zd) * 0.20000000298023224D;
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      Projectile.spawnProjectileUsingShoot(spit, serverLevel, ItemStack.EMPTY, xd, yd + yo, zd, 1.5F, 10.0F);
    } 
    if (!isSilent())
      level().playSound(null, getX(), getY(), getZ(), SoundEvents.LLAMA_SPIT, getSoundSource(), 1.0F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F); 
    this.didSpit = true;
  }
  
  private void setDidSpit(boolean b) {
    this.didSpit = b;
  }
  
  public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
    int dmg = calculateFallDamage(fallDistance, damageModifier);
    if (dmg <= 0)
      return false; 
    if (fallDistance >= 6.0D) {
      hurt(damageSource, (float)dmg);
      propagateFallToPassengers(fallDistance, damageModifier, damageSource);
    } 
    playBlockFallSound();
    return true;
  }
  
  public void leaveCaravan() {
    if (this.caravanHead != null)
      this.caravanHead.caravanTail = null; 
    this.caravanHead = null;
  }
  
  public void joinCaravan(Llama tail) {
    this.caravanHead = tail;
    this.caravanHead.caravanTail = this;
  }
  
  public boolean hasCaravanTail() {
    return (this.caravanTail != null);
  }
  
  public boolean inCaravan() {
    return (this.caravanHead != null);
  }
  
  public Llama getCaravanHead() {
    return this.caravanHead;
  }
  
  protected double followLeashSpeed() {
    return 2.0D;
  }
  
  public boolean supportQuadLeash() {
    return false;
  }
  
  protected void followMommy(ServerLevel level) {
    if (!inCaravan() && isBaby())
      super.followMommy(level); 
  }
  
  public boolean canEatGrass() {
    return false;
  }
  
  public void performRangedAttack(LivingEntity target, float power) {
    spit(target);
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, 0.75D * (double)getEyeHeight(), (double)getBbWidth() * 0.5D);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
    return getDefaultPassengerAttachmentPoint(this, passenger, dimensions.attachments());
  }
  
  private static class LlamaHurtByTargetGoal extends HurtByTargetGoal {
    public LlamaHurtByTargetGoal(Llama llama) {
      super(llama, new Class<?>[0]);
    }
    
    public boolean canContinueToUse() {
      Mob mob = this.mob;
      if (mob instanceof Llama) {
        Llama llama = (Llama)mob;
        if (llama.didSpit) {
          llama.setDidSpit(false);
          return false;
        } 
      } 
      return super.canContinueToUse();
    }
  }
  
  private static class LlamaAttackWolfGoal extends NearestAttackableTargetGoal<Wolf> {
    public LlamaAttackWolfGoal(Llama llama) {
      super(llama, Wolf.class, 16, false, true, (target, level) -> !((Wolf)target).isTame());
    }
    
    protected double getFollowDistance() {
      return super.getFollowDistance() * 0.25D;
    }
  }
}
