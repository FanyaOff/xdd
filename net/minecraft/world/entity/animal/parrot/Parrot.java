package net.minecraft.world.entity.animal.parrot;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowMobGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LandOnOwnersShoulderGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Parrot extends ShoulderRidingEntity {
  private static final EntityDataAccessor<Integer> DATA_VARIANT_ID = SynchedEntityData.defineId(Parrot.class, EntityDataSerializers.INT);
  
  private static final Predicate<Mob> NOT_PARROT_PREDICATE = new Predicate<>() {
      public boolean test(Mob input) {
        return (input != null && Parrot.MOB_SOUND_MAP.containsKey(input.getType()));
      }
    };
  
  private static final Map<EntityType<?>, SoundEvent> MOB_SOUND_MAP = Util.<Map<EntityType<?>, SoundEvent>>make(Maps.newHashMap(), map -> {
        map.put(EntityTypes.BLAZE, SoundEvents.PARROT_IMITATE_BLAZE);
        map.put(EntityTypes.BOGGED, SoundEvents.PARROT_IMITATE_BOGGED);
        map.put(EntityTypes.BREEZE, SoundEvents.PARROT_IMITATE_BREEZE);
        map.put(EntityTypes.CAMEL_HUSK, SoundEvents.PARROT_IMITATE_CAMEL_HUSK);
        map.put(EntityTypes.CAVE_SPIDER, SoundEvents.PARROT_IMITATE_SPIDER);
        map.put(EntityTypes.CREAKING, SoundEvents.PARROT_IMITATE_CREAKING);
        map.put(EntityTypes.CREEPER, SoundEvents.PARROT_IMITATE_CREEPER);
        map.put(EntityTypes.DROWNED, SoundEvents.PARROT_IMITATE_DROWNED);
        map.put(EntityTypes.ELDER_GUARDIAN, SoundEvents.PARROT_IMITATE_ELDER_GUARDIAN);
        map.put(EntityTypes.ENDER_DRAGON, SoundEvents.PARROT_IMITATE_ENDER_DRAGON);
        map.put(EntityTypes.ENDERMITE, SoundEvents.PARROT_IMITATE_ENDERMITE);
        map.put(EntityTypes.EVOKER, SoundEvents.PARROT_IMITATE_EVOKER);
        map.put(EntityTypes.GHAST, SoundEvents.PARROT_IMITATE_GHAST);
        map.put(EntityTypes.HAPPY_GHAST, SoundEvents.EMPTY);
        map.put(EntityTypes.GUARDIAN, SoundEvents.PARROT_IMITATE_GUARDIAN);
        map.put(EntityTypes.HOGLIN, SoundEvents.PARROT_IMITATE_HOGLIN);
        map.put(EntityTypes.HUSK, SoundEvents.PARROT_IMITATE_HUSK);
        map.put(EntityTypes.ILLUSIONER, SoundEvents.PARROT_IMITATE_ILLUSIONER);
        map.put(EntityTypes.MAGMA_CUBE, SoundEvents.PARROT_IMITATE_MAGMA_CUBE);
        map.put(EntityTypes.PARCHED, SoundEvents.PARROT_IMITATE_PARCHED);
        map.put(EntityTypes.PHANTOM, SoundEvents.PARROT_IMITATE_PHANTOM);
        map.put(EntityTypes.PIGLIN, SoundEvents.PARROT_IMITATE_PIGLIN);
        map.put(EntityTypes.PIGLIN_BRUTE, SoundEvents.PARROT_IMITATE_PIGLIN_BRUTE);
        map.put(EntityTypes.PILLAGER, SoundEvents.PARROT_IMITATE_PILLAGER);
        map.put(EntityTypes.RAVAGER, SoundEvents.PARROT_IMITATE_RAVAGER);
        map.put(EntityTypes.SHULKER, SoundEvents.PARROT_IMITATE_SHULKER);
        map.put(EntityTypes.SILVERFISH, SoundEvents.PARROT_IMITATE_SILVERFISH);
        map.put(EntityTypes.SKELETON, SoundEvents.PARROT_IMITATE_SKELETON);
        map.put(EntityTypes.SLIME, SoundEvents.PARROT_IMITATE_SLIME);
        map.put(EntityTypes.SPIDER, SoundEvents.PARROT_IMITATE_SPIDER);
        map.put(EntityTypes.STRAY, SoundEvents.PARROT_IMITATE_STRAY);
        map.put(EntityTypes.VEX, SoundEvents.PARROT_IMITATE_VEX);
        map.put(EntityTypes.VINDICATOR, SoundEvents.PARROT_IMITATE_VINDICATOR);
        map.put(EntityTypes.WARDEN, SoundEvents.PARROT_IMITATE_WARDEN);
        map.put(EntityTypes.WITCH, SoundEvents.PARROT_IMITATE_WITCH);
        map.put(EntityTypes.WITHER, SoundEvents.PARROT_IMITATE_WITHER);
        map.put(EntityTypes.WITHER_SKELETON, SoundEvents.PARROT_IMITATE_WITHER_SKELETON);
        map.put(EntityTypes.ZOGLIN, SoundEvents.PARROT_IMITATE_ZOGLIN);
        map.put(EntityTypes.ZOMBIE, SoundEvents.PARROT_IMITATE_ZOMBIE);
        map.put(EntityTypes.ZOMBIE_HORSE, SoundEvents.PARROT_IMITATE_ZOMBIE_HORSE);
        map.put(EntityTypes.ZOMBIE_NAUTILUS, SoundEvents.PARROT_IMITATE_ZOMBIE_NAUTILUS);
        map.put(EntityTypes.ZOMBIE_VILLAGER, SoundEvents.PARROT_IMITATE_ZOMBIE_VILLAGER);
      });
  
  public float flap;
  
  public float flapSpeed;
  
  public float oFlapSpeed;
  
  public float oFlap;
  
  private float flapping = 1.0F;
  
  private float nextFlap = 1.0F;
  
  private boolean partyParrot;
  
  private BlockPos jukebox;
  
  public enum Variant implements StringRepresentable {
    RED_BLUE(0, "red_blue"),
    BLUE(1, "blue"),
    GREEN(2, "green"),
    YELLOW_BLUE(3, "yellow_blue"),
    GRAY(4, "gray");
    
    public static final Variant DEFAULT = RED_BLUE;
    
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
  
  public Parrot(EntityType<? extends Parrot> type, Level level) {
    super((EntityType)type, level);
    this.moveControl = new FlyingMoveControl(this, 10, false);
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, -1.0F);
    setPathfindingMalus(PathType.FIRE, -1.0F);
    setPathfindingMalus(PathType.COCOA, -1.0F);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    setVariant(Util.<Variant>getRandom(Variant.values(), level.getRandom()));
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(false); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected boolean canBeABaby() {
    return false;
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(0, new TamableAnimal.TamableAnimalPanicGoal(this, 1.25D));
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
    this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.0D, 5.0F, 1.0F));
    this.goalSelector.addGoal(2, new ParrotWanderGoal(this, 1.0D));
    this.goalSelector.addGoal(3, new LandOnOwnersShoulderGoal(this));
    this.goalSelector.addGoal(3, new FollowMobGoal(this, 1.0D, 3.0F, 7.0F));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 6.0D)
      .add(Attributes.FLYING_SPEED, 0.4000000059604645D)
      .add(Attributes.MOVEMENT_SPEED, 0.20000000298023224D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D);
  }
  
  protected PathNavigation createNavigation(Level level) {
    FlyingPathNavigation flyingPathNavigation = new FlyingPathNavigation(this, level);
    flyingPathNavigation.setCanOpenDoors(false);
    flyingPathNavigation.setCanFloat(true);
    return flyingPathNavigation;
  }
  
  public void aiStep() {
    if (this.jukebox == null || !this.jukebox.closerToCenterThan(position(), 3.46D) || !level().getBlockState(this.jukebox).is(Blocks.JUKEBOX)) {
      this.partyParrot = false;
      this.jukebox = null;
    } 
    if (level().getRandom().nextInt(400) == 0)
      imitateNearbyMobs(level(), this); 
    super.aiStep();
    calculateFlapping();
  }
  
  public void setRecordPlayingNearby(BlockPos jukebox, boolean isPlaying) {
    this.jukebox = jukebox;
    this.partyParrot = isPlaying;
  }
  
  public boolean isPartyParrot() {
    return this.partyParrot;
  }
  
  private void calculateFlapping() {
    this.oFlap = this.flap;
    this.oFlapSpeed = this.flapSpeed;
    this.flapSpeed += (float)((onGround() || isPassenger()) ? -1 : 4) * 0.3F;
    this.flapSpeed = Mth.clamp(this.flapSpeed, 0.0F, 1.0F);
    if (!onGround() && this.flapping < 1.0F)
      this.flapping = 1.0F; 
    this.flapping *= 0.9F;
    Vec3 movement = getDeltaMovement();
    if (!onGround() && movement.y < 0.0D)
      setDeltaMovement(movement.multiply(1.0D, 0.6D, 1.0D)); 
    this.flap += this.flapping * 2.0F;
  }
  
  public static boolean imitateNearbyMobs(Level level, Entity entity) {
    RandomSource random = level.getRandom();
    if (!entity.isAlive() || entity.isSilent() || random.nextInt(2) != 0)
      return false; 
    List<Mob> mobs = level.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(20.0D), NOT_PARROT_PREDICATE);
    if (!mobs.isEmpty()) {
      Mob mob = mobs.get(random.nextInt(mobs.size()));
      if (!mob.isSilent()) {
        SoundEvent soundEvent = getImitatedSound(mob.getType());
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), soundEvent, entity.getSoundSource(), 0.7F, getPitch(random));
        return true;
      } 
    } 
    return false;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (!isTame() && itemStack.is(ItemTags.PARROT_FOOD)) {
      usePlayerItem(player, hand, itemStack);
      if (!isSilent())
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PARROT_EAT, getSoundSource(), 1.0F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F); 
      if (!level().isClientSide())
        if (this.random.nextInt(10) == 0) {
          tame(player);
          level().broadcastEntityEvent(this, (byte)7);
        } else {
          level().broadcastEntityEvent(this, (byte)6);
        }  
      return InteractionResult.SUCCESS;
    } 
    if (itemStack.is(ItemTags.PARROT_POISONOUS_FOOD)) {
      usePlayerItem(player, hand, itemStack);
      addEffect(new MobEffectInstance(MobEffects.POISON, 900));
      if (player.isCreative() || !isInvulnerable())
        hurt(damageSources().playerAttack(player), Float.MAX_VALUE); 
      return InteractionResult.SUCCESS;
    } 
    if (!isFlying() && isTame() && isOwnedBy(player)) {
      if (!level().isClientSide())
        setOrderedToSit(!isOrderedToSit()); 
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  public boolean isFood(ItemStack itemStack) {
    return false;
  }
  
  public static boolean checkParrotSpawnRules(EntityType<Parrot> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.PARROTS_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}
  
  public boolean canMate(Animal partner) {
    return false;
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }
  
  public SoundEvent getAmbientSound() {
    return getAmbient(level(), level().getRandom());
  }
  
  public static SoundEvent getAmbient(Level level, RandomSource random) {
    if (level.getDifficulty() != Difficulty.PEACEFUL && random.nextInt(1000) == 0) {
      List<EntityType<?>> keys = Lists.newArrayList(MOB_SOUND_MAP.keySet());
      return getImitatedSound(keys.get(random.nextInt(keys.size())));
    } 
    return SoundEvents.PARROT_AMBIENT;
  }
  
  private static SoundEvent getImitatedSound(EntityType<?> id) {
    return MOB_SOUND_MAP.getOrDefault(id, SoundEvents.PARROT_AMBIENT);
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.PARROT_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.PARROT_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.PARROT_STEP, 0.15F, 1.0F);
  }
  
  protected boolean isFlapping() {
    return (this.flyDist > this.nextFlap);
  }
  
  protected void onFlap() {
    playSound(SoundEvents.PARROT_FLY, 0.15F, 1.0F);
    this.nextFlap = this.flyDist + this.flapSpeed / 2.0F;
  }
  
  public float getVoicePitch() {
    return getPitch(this.random);
  }
  
  public static float getPitch(RandomSource random) {
    return (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.NEUTRAL;
  }
  
  public boolean isPushable() {
    return true;
  }
  
  protected void doPush(Entity entity) {
    if (entity instanceof Player)
      return; 
    super.doPush(entity);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableTo(level, source))
      return false; 
    setOrderedToSit(false);
    return super.hurtServer(level, source, damage);
  }
  
  public Variant getVariant() {
    return Variant.byId(this.entityData.get(DATA_VARIANT_ID).intValue());
  }
  
  private void setVariant(Variant variant) {
    this.entityData.set(DATA_VARIANT_ID, Integer.valueOf(variant.id));
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.PARROT_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.PARROT_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.PARROT_VARIANT) {
      setVariant(Parrot.<Variant>castComponentValue(DataComponents.PARROT_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_VARIANT_ID, Integer.valueOf(Variant.DEFAULT.id));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Variant", Variant.LEGACY_CODEC, getVariant());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setVariant(input.<Variant>read("Variant", Variant.LEGACY_CODEC).orElse(Variant.DEFAULT));
  }
  
  public boolean isFlying() {
    return !onGround();
  }
  
  protected boolean omnidirectionalAirMover() {
    return true;
  }
  
  protected boolean canFlyToOwner() {
    return true;
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.5F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  private static class ParrotWanderGoal extends WaterAvoidingRandomFlyingGoal {
    public ParrotWanderGoal(PathfinderMob mob, double speedModifier) {
      super(mob, speedModifier);
    }
    
    protected Vec3 getPosition() {
      Vec3 pos = null;
      if (this.mob.isInWater())
        pos = LandRandomPos.getPos(this.mob, 15, 15); 
      if (this.mob.getRandom().nextFloat() >= this.probability)
        pos = getTreePos(); 
      return (pos == null) ? super.getPosition() : pos;
    }
    
    private Vec3 getTreePos() {
      BlockPos mobPos = this.mob.blockPosition();
      BlockPos.MutableBlockPos abovePos = new BlockPos.MutableBlockPos();
      BlockPos.MutableBlockPos belowPos = new BlockPos.MutableBlockPos();
      Iterable<BlockPos> between = BlockPos.betweenClosed(
          Mth.floor(this.mob.getX() - 3.0D), 
          Mth.floor(this.mob.getY() - 6.0D), 
          Mth.floor(this.mob.getZ() - 3.0D), 
          Mth.floor(this.mob.getX() + 3.0D), 
          Mth.floor(this.mob.getY() + 6.0D), 
          Mth.floor(this.mob.getZ() + 3.0D));
      for (BlockPos pos : between) {
        if (mobPos.equals(pos))
          continue; 
        BlockState state = this.mob.level().getBlockState(belowPos.setWithOffset(pos, Direction.DOWN));
        boolean canSitOn = (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock || state.is(BlockTags.LOGS));
        if (canSitOn && this.mob.level().isEmptyBlock(pos) && this.mob.level().isEmptyBlock(abovePos.setWithOffset(pos, Direction.UP)))
          return Vec3.atBottomCenterOf(pos); 
      } 
      return null;
    }
  }
}
