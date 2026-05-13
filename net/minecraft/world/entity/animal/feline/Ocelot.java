package net.minecraft.world.entity.animal.feline;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OcelotAttackGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Ocelot extends Animal {
  public static final double CROUCH_SPEED_MOD = 0.6D;
  
  public static final double WALK_SPEED_MOD = 0.8D;
  
  public static final double SPRINT_SPEED_MOD = 1.33D;
  
  private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(Ocelot.class, EntityDataSerializers.BOOLEAN);
  
  private static final boolean DEFAULT_TRUSTING = false;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.3F, 0.35F)
    .withEyeHeight(0.34375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.3125F, 0.0F));
  
  private OcelotAvoidEntityGoal<Player> ocelotAvoidPlayersGoal;
  
  private OcelotTemptGoal temptGoal;
  
  public Ocelot(EntityType<? extends Ocelot> type, Level level) {
    super((EntityType)type, level);
    reassessTrustingGoals();
  }
  
  private boolean isTrusting() {
    return this.entityData.get(DATA_TRUSTING);
  }
  
  private void setTrusting(boolean trusting) {
    this.entityData.set(DATA_TRUSTING, Boolean.valueOf(trusting));
    reassessTrustingGoals();
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("Trusting", isTrusting());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setTrusting(input.getBooleanOr("Trusting", false));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_TRUSTING, Boolean.valueOf(false));
  }
  
  protected void registerGoals() {
    this.temptGoal = new OcelotTemptGoal(this, 0.6D, i -> i.is(ItemTags.OCELOT_FOOD), true);
    this.goalSelector.addGoal(1, new FloatGoal(this));
    this.goalSelector.addGoal(3, this.temptGoal);
    this.goalSelector.addGoal(7, new LeapAtTargetGoal(this, 0.3F));
    this.goalSelector.addGoal(8, new OcelotAttackGoal(this));
    this.goalSelector.addGoal(9, new BreedGoal(this, 0.8D));
    this.goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8D, 1.0000001E-5F));
    this.goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
    this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Chicken.class, false));
    this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Turtle.class, 10, false, false, Turtle.BABY_ON_LAND_SELECTOR));
  }
  
  public void customServerAiStep(ServerLevel level) {
    if (getMoveControl().hasWanted()) {
      double speed = getMoveControl().getSpeedModifier();
      if (speed == 0.6D) {
        setPose(Pose.CROUCHING);
        setSprinting(false);
      } else if (speed == 1.33D) {
        setPose(Pose.STANDING);
        setSprinting(true);
      } else {
        setPose(Pose.STANDING);
        setSprinting(false);
      } 
    } else {
      setPose(Pose.STANDING);
      setSprinting(false);
    } 
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return (!isTrusting() && this.tickCount > 2400);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 10.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.OCELOT_AMBIENT;
  }
  
  public int getAmbientSoundInterval() {
    return 900;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.OCELOT_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.OCELOT_DEATH;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if ((this.temptGoal == null || this.temptGoal.isRunning()) && !isTrusting() && isFood(itemStack) && player.distanceToSqr(this) < 9.0D) {
      usePlayerItem(player, hand, itemStack);
      if (!level().isClientSide())
        if (this.random.nextInt(3) == 0) {
          setTrusting(true);
          spawnTrustingParticles(true);
          level().broadcastEntityEvent(this, (byte)41);
        } else {
          spawnTrustingParticles(false);
          level().broadcastEntityEvent(this, (byte)40);
        }  
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 41) {
      spawnTrustingParticles(true);
    } else if (id == 40) {
      spawnTrustingParticles(false);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  private void spawnTrustingParticles(boolean success) {
    ParticleOptions particle = ParticleTypes.HEART;
    if (!success)
      particle = ParticleTypes.SMOKE; 
    for (int i = 0; i < 7; i++) {
      double xa = this.random.nextGaussian() * 0.02D;
      double ya = this.random.nextGaussian() * 0.02D;
      double za = this.random.nextGaussian() * 0.02D;
      level().addParticle(particle, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), xa, ya, za);
    } 
  }
  
  protected void reassessTrustingGoals() {
    if (this.ocelotAvoidPlayersGoal == null)
      this.ocelotAvoidPlayersGoal = new OcelotAvoidEntityGoal<>(this, Player.class, 16.0F, 0.8D, 1.33D); 
    this.goalSelector.removeGoal(this.ocelotAvoidPlayersGoal);
    if (!isTrusting())
      this.goalSelector.addGoal(4, this.ocelotAvoidPlayersGoal); 
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public Ocelot getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.OCELOT.create(level, EntitySpawnReason.BREEDING);
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.OCELOT_FOOD);
  }
  
  public static boolean checkOcelotSpawnRules(EntityType<Ocelot> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (random.nextInt(3) != 0);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    if (level.isUnobstructed(this) && !level.containsAnyLiquid(getBoundingBox())) {
      BlockPos pos = blockPosition();
      if (pos.getY() < level.getSeaLevel())
        return false; 
      BlockState state = level.getBlockState(pos.below());
      if (state.is(Blocks.GRASS_BLOCK) || state.is(BlockTags.LEAVES))
        return true; 
    } 
    return false;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(1.0F); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.5F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  public boolean isSteppingCarefully() {
    return (isCrouching() || super.isSteppingCarefully());
  }
  
  private static class OcelotAvoidEntityGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
    private final Ocelot ocelot;
    
    public OcelotAvoidEntityGoal(Ocelot ocelot, Class<T> avoidClass, float maxDist, double walkSpeedModifier, double sprintSpeedModifier) {
      super(ocelot, avoidClass, maxDist, walkSpeedModifier, sprintSpeedModifier, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
      this.ocelot = ocelot;
    }
    
    public boolean canUse() {
      return (!this.ocelot.isTrusting() && super.canUse());
    }
    
    public boolean canContinueToUse() {
      return (!this.ocelot.isTrusting() && super.canContinueToUse());
    }
  }
  
  private static class OcelotTemptGoal extends TemptGoal {
    private final Ocelot ocelot;
    
    public OcelotTemptGoal(Ocelot ocelot, double speedModifier, Predicate<ItemStack> items, boolean canScare) {
      super(ocelot, speedModifier, items, canScare);
      this.ocelot = ocelot;
    }
    
    protected boolean canScare() {
      return (super.canScare() && !this.ocelot.isTrusting());
    }
  }
}
