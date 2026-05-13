package net.minecraft.world.entity.animal.rabbit;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.ClimbOnTopOfPowderSnowGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarrotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Rabbit extends Animal {
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.24F, 0.4F).withEyeHeight(0.39F);
  
  public static final double STROLL_SPEED_MOD = 0.6D;
  
  public static final double BREED_SPEED_MOD = 0.8D;
  
  public static final double FOLLOW_SPEED_MOD = 1.0D;
  
  public static final double FLEE_SPEED_MOD = 2.2D;
  
  public static final double ATTACK_SPEED_MOD = 1.4D;
  
  private static final double BABY_JUMP_HEIGHT = 0.5D;
  
  private static final double ADULT_JUMP_HEIGHT = 1.5D;
  
  private static final int JUMP_DELAY_TICKS = 10;
  
  private static final int PANIC_JUMP_DELAY_TICKS = 3;
  
  private static final int JUMP_DURATION_IN_TICKS = 15;
  
  private static final EntityDataAccessor<Integer> DATA_TYPE_ID = SynchedEntityData.defineId(Rabbit.class, EntityDataSerializers.INT);
  
  private static final int DEFAULT_MORE_CARROT_TICKS = 0;
  
  public final AnimationState hopAnimationState = new AnimationState();
  
  public final AnimationState idleHeadTiltAnimationState = new AnimationState();
  
  private static final int IDLE_MINIMAL_DURATION_TICKS = 180;
  
  private int idleAnimationTimeout = this.random.nextInt(40) + 180;
  
  public enum Variant implements StringRepresentable {
    BROWN(0, "brown"),
    WHITE(1, "white"),
    BLACK(2, "black"),
    WHITE_SPLOTCHED(3, "white_splotched"),
    GOLD(4, "gold"),
    SALT(5, "salt"),
    EVIL(99, "evil");
    
    public static final Variant DEFAULT = BROWN;
    
    private static final IntFunction<Variant> BY_ID = ByIdMap.sparse(Variant::id, values(), DEFAULT);
    
    public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
    
    @Deprecated
    public static final Codec<Variant> LEGACY_CODEC = Codec.INT.xmap(BY_ID::apply, Variant::id);
    
    static {
      Objects.requireNonNull(BY_ID);
    }
    
    public static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Variant::id);
    
    private final int id;
    
    private final String name;
    
    Variant(int id, String name) {
      this.id = id;
      this.name = name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public int id() {
      return this.id;
    }
    
    public static Variant byId(int id) {
      return BY_ID.apply(id);
    }
  }
  
  private static final Identifier KILLER_BUNNY = Identifier.withDefaultNamespace("killer_bunny");
  
  private static final int DEFAULT_ATTACK_POWER = 3;
  
  private static final int EVIL_ATTACK_POWER_INCREMENT = 5;
  
  private static final Identifier EVIL_ATTACK_POWER_MODIFIER = Identifier.withDefaultNamespace("evil");
  
  private static final int EVIL_ARMOR_VALUE = 8;
  
  private static final int MORE_CARROTS_DELAY = 40;
  
  private int jumpTicks;
  
  private int jumpDuration;
  
  private boolean wasOnGround;
  
  private int jumpDelayTicks;
  
  private int moreCarrotTicks = 0;
  
  public Rabbit(EntityType<? extends Rabbit> type, Level level) {
    super((EntityType)type, level);
    this.jumpControl = new RabbitJumpControl(this);
    this.moveControl = new RabbitMoveControl(this);
    setSpeedModifier(0.0D);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new FloatGoal(this));
    this.goalSelector.addGoal(1, new ClimbOnTopOfPowderSnowGoal(this, level()));
    this.goalSelector.addGoal(1, new RabbitPanicGoal(this, 2.2D));
    this.goalSelector.addGoal(2, new BreedGoal(this, 0.8D));
    this.goalSelector.addGoal(3, new TemptGoal(this, 1.0D, i -> i.is(ItemTags.RABBIT_FOOD), false));
    this.goalSelector.addGoal(4, new RabbitAvoidEntityGoal<>(this, Player.class, 8.0F, 2.2D, 2.2D));
    this.goalSelector.addGoal(4, new RabbitAvoidEntityGoal<>(this, Wolf.class, 10.0F, 2.2D, 2.2D));
    this.goalSelector.addGoal(4, new RabbitAvoidEntityGoal<>(this, Monster.class, 4.0F, 2.2D, 2.2D));
    this.goalSelector.addGoal(5, new RaidGardenGoal(this));
    this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
    this.goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
  }
  
  protected EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected float getJumpPower() {
    float baseJumpPower = 0.3F;
    if (this.moveControl.getSpeedModifier() <= 0.6D)
      baseJumpPower = 0.2F; 
    Path path = this.navigation.getPath();
    if (path != null && !path.isDone()) {
      Vec3 currentPos = path.getNextEntityPos(this);
      if (currentPos.y > getY() + 0.5D)
        baseJumpPower = 0.5F; 
    } 
    if (this.horizontalCollision || (this.jumping && this.moveControl.getWantedY() > getY() + 0.5D))
      baseJumpPower = 0.5F; 
    return getJumpPower(baseJumpPower / 0.42F);
  }
  
  public void jumpFromGround() {
    super.jumpFromGround();
    double speedModifier = this.moveControl.getSpeedModifier();
    if (speedModifier > 0.0D) {
      double current = getDeltaMovement().horizontalDistanceSqr();
      if (current < 0.01D)
        moveRelative(0.1F, new Vec3(0.0D, isBaby() ? 0.5D : 1.5D, 1.0D)); 
    } 
    if (!level().isClientSide())
      level().broadcastEntityEvent(this, (byte)1); 
  }
  
  public float getJumpCompletion(float a) {
    if (this.jumpDuration == 0)
      return 0.0F; 
    return ((float)this.jumpTicks + a) / (float)this.jumpDuration;
  }
  
  public void setSpeedModifier(double speed) {
    getNavigation().setSpeedModifier(speed);
    this.moveControl.setWantedPosition(this.moveControl.getWantedX(), this.moveControl.getWantedY(), this.moveControl.getWantedZ(), speed);
  }
  
  public void setJumping(boolean jump) {
    super.setJumping(jump);
    if (jump)
      playSound(getJumpSound(), getSoundVolume(), ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) * 0.8F); 
  }
  
  public void startJumping() {
    setJumping(true);
    this.jumpDuration = 15;
    this.jumpTicks = 0;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_TYPE_ID, Integer.valueOf(Variant.DEFAULT.id));
  }
  
  public void customServerAiStep(ServerLevel level) {
    if (this.jumpDelayTicks > 0)
      this.jumpDelayTicks--; 
    if (this.moreCarrotTicks > 0) {
      this.moreCarrotTicks -= this.random.nextInt(3);
      if (this.moreCarrotTicks < 0)
        this.moreCarrotTicks = 0; 
    } 
    if (onGround()) {
      if (!this.wasOnGround) {
        setJumping(false);
        checkLandingDelay();
      } 
      if (getVariant() == Variant.EVIL && this.jumpDelayTicks == 0) {
        LivingEntity target = getTarget();
        if (target != null && distanceToSqr(target) < 16.0D) {
          facePoint(target.getX(), target.getZ());
          this.moveControl.setWantedPosition(target.getX(), target.getY(), target.getZ(), this.moveControl.getSpeedModifier());
          startJumping();
          this.wasOnGround = true;
        } 
      } 
      RabbitJumpControl jumpControl = (RabbitJumpControl)this.jumpControl;
      if (!jumpControl.wantJump()) {
        if (this.moveControl.hasWanted() && this.jumpDelayTicks == 0) {
          Path path = this.navigation.getPath();
          Vec3 pos = new Vec3(this.moveControl.getWantedX(), this.moveControl.getWantedY(), this.moveControl.getWantedZ());
          if (path != null && !path.isDone())
            pos = path.getNextEntityPos(this); 
          facePoint(pos.x, pos.z);
          startJumping();
        } 
      } else if (!jumpControl.canJump()) {
        enableJumpControl();
      } 
    } 
    this.wasOnGround = onGround();
  }
  
  public boolean canSpawnSprintParticle() {
    return false;
  }
  
  private void facePoint(double faceX, double faceZ) {
    setYRot((float)(Mth.atan2(faceZ - getZ(), faceX - getX()) * 57.2957763671875D) - 90.0F);
  }
  
  private void enableJumpControl() {
    ((RabbitJumpControl)this.jumpControl).setCanJump(true);
  }
  
  private void disableJumpControl() {
    ((RabbitJumpControl)this.jumpControl).setCanJump(false);
  }
  
  private void setLandingDelay() {
    this.jumpDelayTicks = (this.moveControl.getSpeedModifier() < 2.2D) ? 10 : 3;
  }
  
  private void checkLandingDelay() {
    setLandingDelay();
    disableJumpControl();
  }
  
  public void aiStep() {
    super.aiStep();
    if (this.jumpTicks != this.jumpDuration) {
      this.jumpTicks++;
    } else if (this.jumpDuration != 0) {
      this.jumpTicks = 0;
      this.jumpDuration = 0;
      setJumping(false);
    } 
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 3.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("RabbitType", Variant.LEGACY_CODEC, getVariant());
    output.putInt("MoreCarrotTicks", this.moreCarrotTicks);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setVariant(input.<Variant>read("RabbitType", Variant.LEGACY_CODEC).orElse(Variant.DEFAULT));
    this.moreCarrotTicks = input.getIntOr("MoreCarrotTicks", 0);
  }
  
  protected SoundEvent getJumpSound() {
    return SoundEvents.RABBIT_JUMP;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.RABBIT_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.RABBIT_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.RABBIT_DEATH;
  }
  
  public void playAttackSound() {
    if (getVariant() == Variant.EVIL)
      playSound(SoundEvents.RABBIT_ATTACK, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F); 
  }
  
  public SoundSource getSoundSource() {
    return (getVariant() == Variant.EVIL) ? SoundSource.HOSTILE : SoundSource.NEUTRAL;
  }
  
  public Rabbit getBreedOffspring(ServerLevel level, AgeableMob partner) {
    assert false : "Decompilation failed at line #420 -> offsets [0]";
    assert false : "Decompilation failed at line #421 -> offsets [14]";
    assert false : "Decompilation failed at line #422 -> offsets [18]";
    assert false : "Decompilation failed at line #423 -> offsets [28]";
    assert false : "Decompilation failed at line #424 -> offsets [42]";
    assert false : "Decompilation failed at line #425 -> offsets [67]";
    assert false : "Decompilation failed at line #427 -> offsets [77]";
    assert false : "Decompilation failed at line #430 -> offsets [83]";
    assert false : "Decompilation failed at line #432 -> offsets [89]";
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.RABBIT_FOOD);
  }
  
  public Variant getVariant() {
    return Variant.byId(this.entityData.get(DATA_TYPE_ID).intValue());
  }
  
  private void setVariant(Variant variant) {
    if (variant == Variant.EVIL) {
      getAttribute(Attributes.ARMOR).setBaseValue(8.0D);
      this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.4D, true));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[0]).setAlertOthers(new Class<?>[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Wolf.class, true));
      getAttribute(Attributes.ATTACK_DAMAGE).addOrUpdateTransientModifier(new AttributeModifier(EVIL_ATTACK_POWER_MODIFIER, 5.0D, AttributeModifier.Operation.ADD_VALUE));
      if (!hasCustomName())
        setCustomName(Component.translatable(Util.makeDescriptionId("entity", KILLER_BUNNY))); 
    } else {
      getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(EVIL_ATTACK_POWER_MODIFIER);
    } 
    this.entityData.set(DATA_TYPE_ID, Integer.valueOf(variant.id));
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.RABBIT_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.RABBIT_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.RABBIT_VARIANT) {
      setVariant(Rabbit.<Variant>castComponentValue(DataComponents.RABBIT_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    Variant variant = getRandomRabbitVariant(level, blockPosition());
    if (groupData instanceof RabbitGroupData) {
      variant = ((RabbitGroupData)groupData).variant;
    } else {
      groupData = new RabbitGroupData(variant);
    } 
    setVariant(variant);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  private static Variant getRandomRabbitVariant(LevelAccessor level, BlockPos pos) {
    Holder<Biome> biome = level.getBiome(pos);
    int randomVal = level.getRandom().nextInt(100);
    if (biome.is(BiomeTags.SPAWNS_WHITE_RABBITS))
      return (randomVal < 80) ? Variant.WHITE : Variant.WHITE_SPLOTCHED; 
    if (biome.is(BiomeTags.SPAWNS_GOLD_RABBITS))
      return Variant.GOLD; 
    return (randomVal < 50) ? Variant.BROWN : ((randomVal < 90) ? Variant.SALT : Variant.BLACK);
  }
  
  public static boolean checkRabbitSpawnRules(EntityType<Rabbit> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.RABBITS_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
  
  public static class RabbitGroupData extends AgeableMob.AgeableMobGroupData {
    public final Rabbit.Variant variant;
    
    public RabbitGroupData(Rabbit.Variant variant) {
      super(1.0F);
      this.variant = variant;
    }
  }
  
  private boolean wantsMoreFood() {
    return (this.moreCarrotTicks <= 0);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 1) {
      spawnSprintParticle();
      this.jumpDuration = 15;
      this.jumpTicks = 0;
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.6F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  private void setupAnimationStates() {
    if (shouldPlayIdleAnimation()) {
      this.idleAnimationTimeout = this.random.nextInt(40) + 180;
      this.idleHeadTiltAnimationState.start(this.tickCount);
    } else if (this.jumpTicks > 0) {
      this.hopAnimationState.startIfStopped(this.tickCount);
      this.idleHeadTiltAnimationState.stop();
    } else {
      this.idleAnimationTimeout--;
      this.hopAnimationState.stop();
    } 
  }
  
  private boolean shouldPlayIdleAnimation() {
    return (this.idleAnimationTimeout <= 0 && (getLeashData() == null || (getLeashData()).leashHolder == null) && !isNoAi());
  }
  
  public void setLeashData(Leashable.LeashData leashData) {
    super.setLeashData(leashData);
    this.idleHeadTiltAnimationState.stop();
  }
  
  public void baseTick() {
    super.baseTick();
    if (level().isClientSide())
      setupAnimationStates(); 
  }
  
  public static class RabbitJumpControl extends JumpControl {
    private final Rabbit rabbit;
    
    private boolean canJump;
    
    public RabbitJumpControl(Rabbit rabbit) {
      super(rabbit);
      this.rabbit = rabbit;
    }
    
    public boolean wantJump() {
      return this.jump;
    }
    
    public boolean canJump() {
      return this.canJump;
    }
    
    public void setCanJump(boolean canJump) {
      this.canJump = canJump;
    }
    
    public void tick() {
      if (this.jump) {
        this.rabbit.startJumping();
        this.jump = false;
      } 
    }
  }
  
  private static class RabbitMoveControl<T extends Rabbit> extends MoveControl<T> {
    private double nextJumpSpeed;
    
    public RabbitMoveControl(T rabbit) {
      super(rabbit);
    }
    
    public void tick() {
      if (((Rabbit)this.mob).onGround() && !((Rabbit)this.mob).jumping && !((Rabbit.RabbitJumpControl)((Rabbit)this.mob).jumpControl).wantJump()) {
        ((Rabbit)this.mob).setSpeedModifier(0.0D);
      } else if (hasWanted() || this.operation == MoveControl.Operation.JUMPING) {
        ((Rabbit)this.mob).setSpeedModifier(this.nextJumpSpeed);
      } 
      super.tick();
    }
    
    public void setWantedPosition(double x, double y, double z, double speedModifier) {
      if (((Rabbit)this.mob).isInWater())
        speedModifier = 1.5D; 
      super.setWantedPosition(x, y, z, speedModifier);
      if (speedModifier > 0.0D)
        this.nextJumpSpeed = speedModifier; 
    }
  }
  
  private static class RabbitAvoidEntityGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
    private final Rabbit rabbit;
    
    public RabbitAvoidEntityGoal(Rabbit rabbit, Class<T> avoidClass, float maxDist, double walkSpeedModifier, double sprintSpeedModifier) {
      super(rabbit, avoidClass, maxDist, walkSpeedModifier, sprintSpeedModifier);
      this.rabbit = rabbit;
    }
    
    public boolean canUse() {
      return (this.rabbit.getVariant() != Rabbit.Variant.EVIL && super.canUse());
    }
  }
  
  private static class RaidGardenGoal extends MoveToBlockGoal {
    private final Rabbit rabbit;
    
    private boolean wantsToRaid;
    
    private boolean canRaid;
    
    public RaidGardenGoal(Rabbit rabbit) {
      super(rabbit, 0.699999988079071D, 16);
      this.rabbit = rabbit;
    }
    
    public boolean canUse() {
      if (this.nextStartTick <= 0) {
        if (!getServerLevel(this.rabbit).getGameRules().get(GameRules.MOB_GRIEFING))
          return false; 
        this.canRaid = false;
        this.wantsToRaid = this.rabbit.wantsMoreFood();
      } 
      return super.canUse();
    }
    
    public boolean canContinueToUse() {
      return (this.canRaid && super.canContinueToUse());
    }
    
    public void tick() {
      super.tick();
      this.rabbit.getLookControl().setLookAt((double)this.blockPos.getX() + 0.5D, (double)(this.blockPos.getY() + 1), (double)this.blockPos.getZ() + 0.5D, 10.0F, (float)this.rabbit.getMaxHeadXRot());
      if (isReachedTarget()) {
        Level level = this.rabbit.level();
        BlockPos cropsPos = this.blockPos.above();
        BlockState blockState = level.getBlockState(cropsPos);
        Block block = blockState.getBlock();
        if (this.canRaid && block instanceof CarrotBlock) {
          int carrotAge = (Integer)blockState.getValue(CarrotBlock.AGE);
          if (carrotAge == 0) {
            level.setBlock(cropsPos, Blocks.AIR.defaultBlockState(), 2);
            level.destroyBlock(cropsPos, true, this.rabbit);
          } else {
            level.setBlock(cropsPos, blockState.setValue(CarrotBlock.AGE, Integer.valueOf(carrotAge - 1)), 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, cropsPos, GameEvent.Context.of(this.rabbit));
            level.levelEvent(2001, cropsPos, Block.getId(blockState));
          } 
          this.rabbit.moreCarrotTicks = 40;
        } 
        this.canRaid = false;
        this.nextStartTick = 10;
      } 
    }
    
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.is(BlockTags.SUPPORTS_CROPS) && this.wantsToRaid && !this.canRaid) {
        state = level.getBlockState(pos.above());
        Block block = state.getBlock();
        if (block instanceof CarrotBlock) {
          CarrotBlock carrotBlock = (CarrotBlock)block;
          if (carrotBlock.isMaxAge(state)) {
            this.canRaid = true;
            return true;
          } 
        } 
      } 
      return false;
    }
  }
  
  private static class RabbitPanicGoal extends PanicGoal {
    private final Rabbit rabbit;
    
    public RabbitPanicGoal(Rabbit rabbit, double speedModifier) {
      super(rabbit, speedModifier);
      this.rabbit = rabbit;
    }
    
    public void tick() {
      super.tick();
      this.rabbit.setSpeedModifier(this.speedModifier);
    }
  }
}
