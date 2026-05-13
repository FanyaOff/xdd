package net.minecraft.world.entity.animal.golem;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveBackToVillageGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsTargetGoal;
import net.minecraft.world.entity.ai.goal.OfferFlowerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.DefendVillageTargetGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class IronGolem extends AbstractGolem implements NeutralMob {
  protected static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(IronGolem.class, EntityDataSerializers.BYTE);
  
  private static final int IRON_INGOT_HEAL_AMOUNT = 25;
  
  private static final boolean DEFAULT_PLAYER_CREATED = false;
  
  private int attackAnimationTick;
  
  private int offerFlowerTick;
  
  private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
  
  private long persistentAngerEndTime;
  
  private EntityReference<LivingEntity> persistentAngerTarget;
  
  public IronGolem(EntityType<? extends IronGolem> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
    this.goalSelector.addGoal(2, new MoveTowardsTargetGoal(this, 0.9D, 32.0F));
    this.goalSelector.addGoal(2, new MoveBackToVillageGoal(this, 0.6D, false));
    this.goalSelector.addGoal(4, new GolemRandomStrollInVillageGoal(this, 0.6D));
    this.goalSelector.addGoal(5, new OfferFlowerGoal(this));
    this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new DefendVillageTargetGoal(this));
    this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class<?>[0]));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, false, false, (target, paramServerLevel) -> (target instanceof net.minecraft.world.entity.monster.Enemy && !(target instanceof net.minecraft.world.entity.monster.Creeper))));
    this.targetSelector.addGoal(4, new ResetUniversalAngerTargetGoal(this, false));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_FLAGS_ID, Byte.valueOf((byte)0));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 100.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.25D)
      .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
      .add(Attributes.ATTACK_DAMAGE, 15.0D)
      .add(Attributes.STEP_HEIGHT, 1.0D);
  }
  
  protected int decreaseAirSupply(int currentSupply) {
    return currentSupply;
  }
  
  protected void doPush(Entity entity) {
    if (entity instanceof net.minecraft.world.entity.monster.Enemy && !(entity instanceof net.minecraft.world.entity.monster.Creeper) && 
      getRandom().nextInt(20) == 0)
      setTarget((LivingEntity)entity); 
    super.doPush(entity);
  }
  
  public void aiStep() {
    super.aiStep();
    if (this.attackAnimationTick > 0)
      this.attackAnimationTick--; 
    if (this.offerFlowerTick > 0)
      this.offerFlowerTick--; 
    if (!level().isClientSide())
      updatePersistentAnger((ServerLevel)level(), true); 
  }
  
  public boolean canSpawnSprintParticle() {
    return (getDeltaMovement().horizontalDistanceSqr() > 2.500000277905201E-7D && this.random.nextInt(5) == 0);
  }
  
  public boolean canAttack(LivingEntity target) {
    if (isPlayerCreated() && target.is(EntityTypes.PLAYER))
      return false; 
    if (target.is(EntityTypes.CREEPER))
      return false; 
    return super.canAttack(target);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("PlayerCreated", isPlayerCreated());
    addPersistentAngerSaveData(output);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setPlayerCreated(input.getBooleanOr("PlayerCreated", false));
    readPersistentAngerSaveData(level(), input);
  }
  
  public void startPersistentAngerTimer() {
    setTimeToRemainAngry((long)PERSISTENT_ANGER_TIME.sample(this.random));
  }
  
  public void setPersistentAngerEndTime(long endTime) {
    this.persistentAngerEndTime = endTime;
  }
  
  public long getPersistentAngerEndTime() {
    return this.persistentAngerEndTime;
  }
  
  public void setPersistentAngerTarget(EntityReference<LivingEntity> persistentAngerTarget) {
    this.persistentAngerTarget = persistentAngerTarget;
  }
  
  public EntityReference<LivingEntity> getPersistentAngerTarget() {
    return this.persistentAngerTarget;
  }
  
  private float getAttackDamage() {
    return (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    this.attackAnimationTick = 10;
    level.broadcastEntityEvent(this, (byte)4);
    float attackDamage = getAttackDamage();
    float damage = ((int)attackDamage > 0) ? (attackDamage / 2.0F + (float)this.random.nextInt((int)attackDamage)) : attackDamage;
    DamageSource damageSource = damageSources().mobAttack(this);
    boolean hurt = target.hurtServer(level, damageSource, damage);
    if (hurt) {
      LivingEntity livingEntity = (LivingEntity)target;
      double knockbackResistance = (target instanceof LivingEntity) ? livingEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0.0D;
      double scale = Math.max(0.0D, 1.0D - knockbackResistance);
      target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.4000000059604645D * scale, 0.0D));
      EnchantmentHelper.doPostAttackEffects(level, target, damageSource);
    } 
    playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
    return hurt;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    Crackiness.Level previousCrackiness = getCrackiness();
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (wasHurt && getCrackiness() != previousCrackiness)
      playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 1.0F); 
    return wasHurt;
  }
  
  public Crackiness.Level getCrackiness() {
    return Crackiness.GOLEM.byFraction(getHealth() / getMaxHealth());
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 4) {
      this.attackAnimationTick = 10;
      playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
    } else if (id == 11) {
      this.offerFlowerTick = 400;
    } else if (id == 34) {
      this.offerFlowerTick = 0;
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public int getAttackAnimationTick() {
    return this.attackAnimationTick;
  }
  
  public void offerFlower(boolean offer) {
    if (offer) {
      this.offerFlowerTick = 400;
      level().broadcastEntityEvent(this, (byte)11);
    } else {
      this.offerFlowerTick = 0;
      level().broadcastEntityEvent(this, (byte)34);
    } 
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.IRON_GOLEM_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.IRON_GOLEM_DEATH;
  }
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.is(Items.IRON_INGOT))
      return InteractionResult.PASS; 
    float healthBefore = getHealth();
    heal(25.0F);
    if (getHealth() == healthBefore)
      return InteractionResult.PASS; 
    float pitch = 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F;
    playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, pitch);
    itemStack.consume(1, player);
    return InteractionResult.SUCCESS;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 1.0F);
  }
  
  public int getOfferFlowerTick() {
    return this.offerFlowerTick;
  }
  
  public boolean isPlayerCreated() {
    return ((this.entityData.get(DATA_FLAGS_ID) & 0x1) != 0);
  }
  
  public void setPlayerCreated(boolean value) {
    byte current = this.entityData.get(DATA_FLAGS_ID);
    if (value) {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(current | 0x1)));
    } else {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(current & 0xFFFFFFFE)));
    } 
  }
  
  public void die(DamageSource source) {
    super.die(source);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    BlockPos pos = blockPosition();
    BlockPos belowPos = pos.below();
    BlockState below = level.getBlockState(belowPos);
    if (below.entityCanStandOn(level, belowPos, this)) {
      for (int i = 1; i < 3; i++) {
        BlockPos abovePos = pos.above(i);
        BlockState above = level.getBlockState(abovePos);
        if (!NaturalSpawner.isValidEmptySpawnBlock(level, abovePos, above, above.getFluidState(), EntityTypes.IRON_GOLEM))
          return false; 
      } 
      return (NaturalSpawner.isValidEmptySpawnBlock(level, pos, level.getBlockState(pos), Fluids.EMPTY.defaultFluidState(), EntityTypes.IRON_GOLEM) && 
        level.isUnobstructed(this));
    } 
    return false;
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.875F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
}
