package net.minecraft.world.entity.animal;

import com.google.common.collect.UnmodifiableIterator;
import java.util.Optional;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class Animal extends AgeableMob {
  protected static final int PARENT_AGE_AFTER_BREEDING = 6000;
  
  private static final int DEFAULT_IN_LOVE_TIME = 0;
  
  private int inLove = 0;
  
  private EntityReference<ServerPlayer> loveCause;
  
  protected Animal(EntityType<? extends Animal> type, Level level) {
    super((EntityType)type, level);
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16.0F);
    setPathfindingMalus(PathType.FIRE, -1.0F);
  }
  
  public static AttributeSupplier.Builder createAnimalAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.TEMPT_RANGE, 10.0D);
  }
  
  protected void customServerAiStep(ServerLevel level) {
    if (getAge() != 0)
      this.inLove = 0; 
    super.customServerAiStep(level);
  }
  
  public void aiStep() {
    super.aiStep();
    if (getAge() != 0)
      this.inLove = 0; 
    if (this.inLove > 0) {
      this.inLove--;
      if (this.inLove % 10 == 0) {
        double xa = this.random.nextGaussian() * 0.02D;
        double ya = this.random.nextGaussian() * 0.02D;
        double za = this.random.nextGaussian() * 0.02D;
        level().addParticle(ParticleTypes.HEART, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), xa, ya, za);
      } 
    } 
  }
  
  protected void actuallyHurt(ServerLevel level, DamageSource source, float dmg) {
    resetLove();
    super.actuallyHurt(level, source, dmg);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    if (level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK))
      return 10.0F; 
    return level.getPathfindingCostFromLightLevels(pos);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("InLove", this.inLove);
    EntityReference.store(this.loveCause, output, "LoveCause");
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.inLove = input.getIntOr("InLove", 0);
    this.loveCause = EntityReference.read(input, "LoveCause");
  }
  
  public static boolean checkAnimalSpawnRules(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    boolean brightEnoughToSpawn = (EntitySpawnReason.ignoresLightRequirements(spawnReason) || isBrightEnoughToSpawn(level, pos));
    return (level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) && brightEnoughToSpawn);
  }
  
  protected static boolean isBrightEnoughToSpawn(BlockAndLightGetter level, BlockPos pos) {
    return (level.getRawBrightness(pos, 0) > 8);
  }
  
  public int getAmbientSoundInterval() {
    return 120;
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return false;
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    return 1 + this.random.nextInt(3);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (isFood(itemStack)) {
      int age = getAge();
      if (player instanceof ServerPlayer) {
        ServerPlayer serverPlayer = (ServerPlayer)player;
        if (age == 0 && canFallInLove()) {
          usePlayerItem(player, hand, itemStack);
          setInLove(serverPlayer);
          playEatingSound();
          return InteractionResult.SUCCESS_SERVER;
        } 
      } 
      if (canAgeUp()) {
        usePlayerItem(player, hand, itemStack);
        ageUp(getSpeedUpSecondsWhenFeeding(-age), true);
        playEatingSound();
        return InteractionResult.SUCCESS;
      } 
      if (level().isClientSide())
        return InteractionResult.CONSUME; 
    } 
    return super.mobInteract(player, hand);
  }
  
  protected void playEatingSound() {}
  
  public boolean canFallInLove() {
    return (this.inLove <= 0);
  }
  
  public void setInLove(Player player) {
    this.inLove = 600;
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      this.loveCause = EntityReference.of(serverPlayer);
    } 
    level().broadcastEntityEvent(this, (byte)18);
  }
  
  public void setInLoveTime(int time) {
    this.inLove = time;
  }
  
  public int getInLoveTime() {
    return this.inLove;
  }
  
  public ServerPlayer getLoveCause() {
    return EntityReference.<ServerPlayer>get(this.loveCause, level(), ServerPlayer.class);
  }
  
  public boolean isInLove() {
    return (this.inLove > 0);
  }
  
  public void resetLove() {
    this.inLove = 0;
  }
  
  public boolean canMate(Animal partner) {
    if (partner == this)
      return false; 
    if (partner.getClass() != getClass())
      return false; 
    return (isInLove() && partner.isInLove());
  }
  
  public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
    AgeableMob offspring = getBreedOffspring(level, partner);
    if (offspring == null)
      return; 
    offspring.setBaby(true);
    offspring.snapTo(getX(), getY(), getZ(), 0.0F, 0.0F);
    finalizeSpawnChildFromBreeding(level, partner, offspring);
    level.addFreshEntityWithPassengers(offspring);
  }
  
  public void finalizeSpawnChildFromBreeding(ServerLevel level, Animal partner, AgeableMob offspring) {
    Optional.<ServerPlayer>ofNullable(getLoveCause())
      .or(() -> Optional.ofNullable(partner.getLoveCause()))
      .ifPresent(cause -> {
          cause.awardStat(Stats.ANIMALS_BRED);
          CriteriaTriggers.BRED_ANIMALS.trigger(cause, this, partner, offspring);
        });
    setAge(6000);
    partner.setAge(6000);
    resetLove();
    partner.resetLove();
    level.broadcastEntityEvent(this, (byte)18);
    if (level.getGameRules().get(GameRules.MOB_DROPS))
      level.addFreshEntity(new ExperienceOrb(level, getX(), getY(), getZ(), getRandom().nextInt(7) + 1)); 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 18) {
      for (int i = 0; i < 7; i++) {
        double xa = this.random.nextGaussian() * 0.02D;
        double ya = this.random.nextGaussian() * 0.02D;
        double za = this.random.nextGaussian() * 0.02D;
        level().addParticle(ParticleTypes.HEART, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), xa, ya, za);
      } 
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    Direction forward = getMotionDirection();
    if (forward.getAxis() == Direction.Axis.Y)
      return super.getDismountLocationForPassenger(passenger); 
    int[][] offsets = DismountHelper.offsetsForDirection(forward);
    BlockPos vehicleBlockPos = blockPosition();
    BlockPos.MutableBlockPos targetBlockPos = new BlockPos.MutableBlockPos();
    for (UnmodifiableIterator<Pose> unmodifiableIterator = passenger.getDismountPoses().iterator(); unmodifiableIterator.hasNext(); ) {
      Pose dismountPose = unmodifiableIterator.next();
      AABB poseCollisionBox = passenger.getLocalBoundsForPose(dismountPose);
      for (int[] offsetXZ : offsets) {
        targetBlockPos.set(vehicleBlockPos.getX() + offsetXZ[0], vehicleBlockPos.getY(), vehicleBlockPos.getZ() + offsetXZ[1]);
        double blockFloorHeight = level().getBlockFloorHeight(targetBlockPos);
        if (DismountHelper.isBlockFloorValid(blockFloorHeight)) {
          Vec3 location = Vec3.upFromBottomCenterOf(targetBlockPos, blockFloorHeight);
          if (DismountHelper.canDismountTo(level(), passenger, poseCollisionBox.move(location))) {
            passenger.setPose(dismountPose);
            return location;
          } 
        } 
      } 
    } 
    return super.getDismountLocationForPassenger(passenger);
  }
  
  public abstract boolean isFood(ItemStack paramItemStack);
}
