package net.minecraft.world.entity.animal.armadillo;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Collection;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class Armadillo extends Animal {
  public static final float BABY_SCALE = 0.6F;
  
  public static final float MAX_HEAD_ROTATION_EXTENT = 32.5F;
  
  public static final int SCARE_CHECK_INTERVAL = 80;
  
  private static final double SCARE_DISTANCE_HORIZONTAL = 7.0D;
  
  private static final double SCARE_DISTANCE_VERTICAL = 2.0D;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.ARMADILLO.getDimensions()
    .scale(0.6F)
    .withEyeHeight(0.21875F);
  
  private static final Brain.Provider<Armadillo> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY, SensorType.FOOD_TEMPTATIONS, SensorType.NEAREST_ADULT, SensorType.ARMADILLO_SCARE_DETECTED), paramArmadillo -> 






      
      ArmadilloAi.getActivities());
  
  private static final EntityDataAccessor<ArmadilloState> ARMADILLO_STATE = SynchedEntityData.defineId(Armadillo.class, EntityDataSerializers.ARMADILLO_STATE);
  
  private long inStateTicks = 0L;
  
  public final AnimationState rollOutAnimationState = new AnimationState();
  
  public final AnimationState rollUpAnimationState = new AnimationState();
  
  public final AnimationState peekAnimationState = new AnimationState();
  
  private int scuteTime;
  
  private boolean peekReceivedClient = false;
  
  public Armadillo(EntityType<? extends Animal> type, Level level) {
    super(type, level);
    getNavigation().setCanFloat(true);
    this.scuteTime = pickNextScuteDropTime();
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.ARMADILLO.create(level, EntitySpawnReason.BREEDING);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 12.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.14D);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(ARMADILLO_STATE, ArmadilloState.IDLE);
  }
  
  public boolean isScared() {
    return (this.entityData.get(ARMADILLO_STATE) != ArmadilloState.IDLE);
  }
  
  public boolean shouldHideInShell() {
    return getState().shouldHideInShell(this.inStateTicks);
  }
  
  public boolean shouldSwitchToScaredState() {
    return (getState() == ArmadilloState.ROLLING && this.inStateTicks > (long)ArmadilloState.ROLLING.animationDuration());
  }
  
  public ArmadilloState getState() {
    return this.entityData.<ArmadilloState>get(ARMADILLO_STATE);
  }
  
  public void switchToState(ArmadilloState state) {
    this.entityData.set(ARMADILLO_STATE, state);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (ARMADILLO_STATE.equals(accessor))
      this.inStateTicks = 0L; 
    super.onSyncedDataUpdated(accessor);
  }
  
  protected Brain<Armadillo> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Armadillo> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("armadilloBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("armadilloActivityUpdate");
    ArmadilloAi.updateActivity(this);
    profiler.pop();
    if (isAlive() && --this.scuteTime <= 0 && shouldDropLoot(level)) {
      if (dropFromGiftLootTable(level, BuiltInLootTables.ARMADILLO_SHED, this::spawnAtLocation)) {
        playSound(SoundEvents.ARMADILLO_SCUTE_DROP, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
        gameEvent(GameEvent.ENTITY_PLACE);
      } 
      this.scuteTime = pickNextScuteDropTime();
    } 
    super.customServerAiStep(level);
  }
  
  private int pickNextScuteDropTime() {
    return this.random.nextInt(20 * TimeUtil.SECONDS_PER_MINUTE * 5) + 20 * TimeUtil.SECONDS_PER_MINUTE * 5;
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide())
      setupAnimationStates(); 
    if (isScared())
      clampHeadRotationToBody(); 
    this.inStateTicks++;
  }
  
  public float getAgeScale() {
    return isBaby() ? 0.6F : 1.0F;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  private void setupAnimationStates() {
    switch (getState().ordinal()) {
      case 0:
        this.rollOutAnimationState.stop();
        this.rollUpAnimationState.stop();
        this.peekAnimationState.stop();
        break;
      case 3:
        this.rollOutAnimationState.startIfStopped(this.tickCount);
        this.rollUpAnimationState.stop();
        this.peekAnimationState.stop();
        break;
      case 1:
        this.rollOutAnimationState.stop();
        this.rollUpAnimationState.startIfStopped(this.tickCount);
        this.peekAnimationState.stop();
        break;
      case 2:
        this.rollOutAnimationState.stop();
        this.rollUpAnimationState.stop();
        if (this.peekReceivedClient) {
          this.peekAnimationState.stop();
          this.peekReceivedClient = false;
        } 
        if (this.inStateTicks == 0L) {
          this.peekAnimationState.start(this.tickCount);
          this.peekAnimationState.fastForward(ArmadilloState.SCARED.animationDuration(), 1.0F);
        } else {
          this.peekAnimationState.startIfStopped(this.tickCount);
        } 
        break;
    } 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 64 && level().isClientSide()) {
      this.peekReceivedClient = true;
      level().playLocalSound(getX(), getY(), getZ(), SoundEvents.ARMADILLO_PEEK, getSoundSource(), 1.0F, 1.0F, false);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.ARMADILLO_FOOD);
  }
  
  public static boolean checkArmadilloSpawnRules(EntityType<Armadillo> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.ARMADILLO_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
  
  public boolean isScaredBy(LivingEntity livingEntity) {
    if (!getBoundingBox().inflate(7.0D, 2.0D, 7.0D).intersects(livingEntity.getBoundingBox()))
      return false; 
    if (livingEntity.is(EntityTypeTags.UNDEAD))
      return true; 
    if (getLastHurtByMob() == livingEntity)
      return true; 
    if (livingEntity instanceof Player) {
      Player player = (Player)livingEntity;
      if (player.isSpectator())
        return false; 
      return (player.isSprinting() || player.isPassenger());
    } 
    return false;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("state", ArmadilloState.CODEC, getState());
    output.putInt("scute_time", this.scuteTime);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    switchToState(input.<ArmadilloState>read("state", ArmadilloState.CODEC).orElse(ArmadilloState.IDLE));
    input.getInt("scute_time").ifPresent(time -> this.scuteTime = time);
  }
  
  public void rollUp() {
    if (isScared())
      return; 
    stopInPlace();
    resetLove();
    gameEvent(GameEvent.ENTITY_ACTION);
    makeSound(SoundEvents.ARMADILLO_ROLL);
    switchToState(ArmadilloState.ROLLING);
  }
  
  public void rollOut() {
    if (!isScared())
      return; 
    gameEvent(GameEvent.ENTITY_ACTION);
    makeSound(SoundEvents.ARMADILLO_UNROLL_FINISH);
    switchToState(ArmadilloState.IDLE);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isScared())
      damage = (damage - 1.0F) / 2.0F; 
    return super.hurtServer(level, source, damage);
  }
  
  protected void actuallyHurt(ServerLevel level, DamageSource source, float dmg) {
    super.actuallyHurt(level, source, dmg);
    if (isNoAi() || isDeadOrDying())
      return; 
    if (source.getEntity() instanceof LivingEntity) {
      getBrain().setMemoryWithExpiry(MemoryModuleType.DANGER_DETECTED_RECENTLY, Boolean.valueOf(true), 80L);
      if (canStayRolledUp())
        rollUp(); 
    } else if (source.is(DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES)) {
      rollOut();
    } 
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (itemStack.is(Items.BRUSH) && brushOffScute(player, itemStack)) {
      itemStack.hurtAndBreak(16, player, hand.asEquipmentSlot());
      return InteractionResult.SUCCESS;
    } 
    if (isScared())
      return InteractionResult.FAIL; 
    return super.mobInteract(player, hand);
  }
  
  public boolean brushOffScute(Entity interactingEntity, ItemStack tool) {
    if (isBaby())
      return false; 
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      dropFromEntityInteractLootTable(serverLevel, BuiltInLootTables.ARMADILLO_BRUSH, interactingEntity, tool, this::spawnAtLocation);
      playSound(SoundEvents.ARMADILLO_BRUSH);
      gameEvent(GameEvent.ENTITY_INTERACT);
    } 
    return true;
  }
  
  public boolean canStayRolledUp() {
    return (!isPanicking() && !isInLiquid() && !isLeashed() && !isPassenger() && !isVehicle());
  }
  
  public boolean canFallInLove() {
    return (super.canFallInLove() && !isScared());
  }
  
  protected SoundEvent getAmbientSound() {
    if (isScared())
      return null; 
    return SoundEvents.ARMADILLO_AMBIENT;
  }
  
  protected void playEatingSound() {
    makeSound(SoundEvents.ARMADILLO_EAT);
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ARMADILLO_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isScared())
      return SoundEvents.ARMADILLO_HURT_REDUCED; 
    return SoundEvents.ARMADILLO_HURT;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.ARMADILLO_STEP, 0.15F, 1.0F);
  }
  
  public int getMaxHeadYRot() {
    if (isScared())
      return 0; 
    return 32;
  }
  
  protected BodyRotationControl createBodyControl() {
    return new BodyRotationControl(this) {
        public void clientTick() {
          if (!Armadillo.this.isScared())
            super.clientTick(); 
        }
      };
  }
  
  public enum ArmadilloState implements StringRepresentable {
    IDLE("idle", false, 0, 0) {
      public boolean shouldHideInShell(long ticksInState) {
        return false;
      }
    },
    ROLLING("rolling", true, 10, 1) {
      public boolean shouldHideInShell(long ticksInState) {
        return (ticksInState > 5L);
      }
    },
    SCARED("scared", true, 50, 2) {
      public boolean shouldHideInShell(long ticksInState) {
        return true;
      }
    },
    UNROLLING("unrolling", true, 30, 3) {
      public boolean shouldHideInShell(long ticksInState) {
        return (ticksInState < 26L);
      }
    };
    
    private static final Codec<ArmadilloState> CODEC = StringRepresentable.fromEnum(ArmadilloState::values);
    
    private static final IntFunction<ArmadilloState> BY_ID = ByIdMap.continuous(ArmadilloState::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final StreamCodec<ByteBuf, ArmadilloState> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, ArmadilloState::id);
    
    private final String name;
    
    private final boolean isThreatened;
    
    private final int animationDuration;
    
    private final int id;
    
    ArmadilloState(String name, boolean isThreatened, int animationDuration, int id) {
      this.name = name;
      this.isThreatened = isThreatened;
      this.animationDuration = animationDuration;
      this.id = id;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    private int id() {
      return this.id;
    }
    
    public boolean isThreatened() {
      return this.isThreatened;
    }
    
    public int animationDuration() {
      return this.animationDuration;
    }
    
    public abstract boolean shouldHideInShell(long param1Long);
  }
}
