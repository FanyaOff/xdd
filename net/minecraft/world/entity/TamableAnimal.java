package net.minecraft.world.entity;

import java.util.Optional;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.scores.PlayerTeam;

public abstract class TamableAnimal extends Animal implements OwnableEntity {
  public static final int TELEPORT_WHEN_DISTANCE_IS_SQ = 144;
  
  private static final int MIN_HORIZONTAL_DISTANCE_FROM_TARGET_AFTER_TELEPORTING = 2;
  
  private static final int MAX_HORIZONTAL_DISTANCE_FROM_TARGET_AFTER_TELEPORTING = 3;
  
  private static final int MAX_VERTICAL_DISTANCE_FROM_TARGET_AFTER_TELEPORTING = 1;
  
  private static final boolean DEFAULT_ORDERED_TO_SIT = false;
  
  protected static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(TamableAnimal.class, EntityDataSerializers.BYTE);
  
  protected static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_OWNERUUID_ID = SynchedEntityData.defineId(TamableAnimal.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
  
  private boolean orderedToSit = false;
  
  protected TamableAnimal(EntityType<? extends TamableAnimal> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_FLAGS_ID, Byte.valueOf((byte)0));
    entityData.define(DATA_OWNERUUID_ID, Optional.empty());
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    EntityReference<LivingEntity> owner = getOwnerReference();
    EntityReference.store(owner, output, "Owner");
    output.putBoolean("Sitting", this.orderedToSit);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    EntityReference<LivingEntity> owner = EntityReference.readWithOldOwnerConversion(input, "Owner", level());
    if (owner != null) {
      try {
        this.entityData.set(DATA_OWNERUUID_ID, Optional.of(owner));
        setTame(true, false);
      } catch (Throwable ignored) {
        setTame(false, true);
      } 
    } else {
      this.entityData.set(DATA_OWNERUUID_ID, Optional.empty());
      setTame(false, true);
    } 
    this.orderedToSit = input.getBooleanOr("Sitting", false);
    setInSittingPose(this.orderedToSit);
  }
  
  public boolean canBeLeashed() {
    return true;
  }
  
  protected void spawnTamingParticles(boolean success) {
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
  
  public void handleEntityEvent(byte id) {
    if (id == 7) {
      spawnTamingParticles(true);
    } else if (id == 6) {
      spawnTamingParticles(false);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public boolean isTame() {
    return ((this.entityData.get(DATA_FLAGS_ID) & 0x4) != 0);
  }
  
  public void setTame(boolean isTame, boolean includeSideEffects) {
    byte current = this.entityData.get(DATA_FLAGS_ID);
    if (isTame) {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(current | 0x4)));
    } else {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(current & 0xFFFFFFFB)));
    } 
    if (includeSideEffects)
      applyTamingSideEffects(); 
  }
  
  protected void applyTamingSideEffects() {}
  
  protected void feed(Player player, InteractionHand hand, ItemStack itemStack, float healingFactor, float defaultHeal) {
    FoodProperties foodProperties = itemStack.<FoodProperties>get(DataComponents.FOOD);
    usePlayerItem(player, hand, itemStack);
    heal((foodProperties != null) ? (healingFactor * (float)foodProperties.nutrition()) : defaultHeal);
    playEatingSound();
  }
  
  public boolean isInSittingPose() {
    return ((this.entityData.get(DATA_FLAGS_ID) & 0x1) != 0);
  }
  
  public void setInSittingPose(boolean value) {
    byte current = this.entityData.get(DATA_FLAGS_ID);
    if (value) {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(current | 0x1)));
    } else {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(current & 0xFFFFFFFE)));
    } 
  }
  
  public EntityReference<LivingEntity> getOwnerReference() {
    return this.entityData.<Optional<EntityReference<LivingEntity>>>get(DATA_OWNERUUID_ID).orElse(null);
  }
  
  public void setOwner(LivingEntity owner) {
    this.entityData.set(DATA_OWNERUUID_ID, Optional.<LivingEntity>ofNullable(owner).map(EntityReference::of));
  }
  
  public void setOwnerReference(EntityReference<LivingEntity> owner) {
    this.entityData.set(DATA_OWNERUUID_ID, Optional.ofNullable(owner));
  }
  
  public void tame(Player player) {
    setTame(true, true);
    setOwner(player);
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      CriteriaTriggers.TAME_ANIMAL.trigger(serverPlayer, this);
    } 
  }
  
  public boolean canAttack(LivingEntity target) {
    if (isOwnedBy(target))
      return false; 
    return super.canAttack(target);
  }
  
  public boolean isOwnedBy(LivingEntity entity) {
    return (entity == getOwner());
  }
  
  public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
    return true;
  }
  
  public PlayerTeam getTeam() {
    PlayerTeam ownTeam = super.getTeam();
    if (ownTeam != null)
      return ownTeam; 
    if (isTame()) {
      LivingEntity owner = getRootOwner();
      if (owner != null)
        return owner.getTeam(); 
    } 
    return null;
  }
  
  protected boolean considersEntityAsAlly(Entity other) {
    if (isTame()) {
      LivingEntity owner = getRootOwner();
      if (other == owner)
        return true; 
      if (owner != null)
        return owner.considersEntityAsAlly(other); 
    } 
    return super.considersEntityAsAlly(other);
  }
  
  public void die(DamageSource source) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (serverLevel.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES)) {
        LivingEntity livingEntity = getOwner();
        if (livingEntity instanceof ServerPlayer) {
          ServerPlayer serverPlayer = (ServerPlayer)livingEntity;
          serverPlayer.sendSystemMessage(getCombatTracker().getDeathMessage());
        } 
      } 
    } 
    super.die(source);
  }
  
  public boolean isOrderedToSit() {
    return this.orderedToSit;
  }
  
  public void setOrderedToSit(boolean orderedToSit) {
    this.orderedToSit = orderedToSit;
  }
  
  public void tryToTeleportToOwner() {
    LivingEntity owner = getOwner();
    if (owner != null)
      teleportToAroundBlockPos(owner.blockPosition()); 
  }
  
  public boolean shouldTryTeleportToOwner() {
    LivingEntity owner = getOwner();
    return (owner != null && distanceToSqr(getOwner()) >= 144.0D);
  }
  
  private void teleportToAroundBlockPos(BlockPos targetPos) {
    for (int attempt = 0; attempt < 10; attempt++) {
      int xd = this.random.nextIntBetweenInclusive(-3, 3);
      int zd = this.random.nextIntBetweenInclusive(-3, 3);
      if (Math.abs(xd) >= 2 || Math.abs(zd) >= 2) {
        int yd = this.random.nextIntBetweenInclusive(-1, 1);
        if (maybeTeleportTo(targetPos.getX() + xd, targetPos.getY() + yd, targetPos.getZ() + zd))
          return; 
      } 
    } 
  }
  
  private boolean maybeTeleportTo(int x, int y, int z) {
    if (!canTeleportTo(new BlockPos(x, y, z)))
      return false; 
    snapTo((double)x + 0.5D, (double)y, (double)z + 0.5D, getYRot(), getXRot());
    this.navigation.stop();
    return true;
  }
  
  private boolean canTeleportTo(BlockPos pos) {
    PathType pathType = WalkNodeEvaluator.getPathTypeStatic(this, pos);
    if (pathType != PathType.WALKABLE)
      return false; 
    BlockState blockStateBelow = level().getBlockState(pos.below());
    if (!canFlyToOwner() && blockStateBelow.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)
      return false; 
    BlockPos delta = pos.subtract(blockPosition());
    return level().noCollision(this, getBoundingBox().move(delta));
  }
  
  public final boolean unableToMoveToOwner() {
    return (isOrderedToSit() || isPassenger() || mayBeLeashed() || (getOwner() != null && getOwner().isSpectator()));
  }
  
  protected boolean canFlyToOwner() {
    return false;
  }
  
  public class TamableAnimalPanicGoal extends PanicGoal {
    public TamableAnimalPanicGoal(double speedModifier, TagKey<DamageType> panicCausingDamageTypes) {
      super(TamableAnimal.this, speedModifier, panicCausingDamageTypes);
    }
    
    public TamableAnimalPanicGoal(double speedModifier) {
      super(TamableAnimal.this, speedModifier);
    }
    
    public void tick() {
      if (!TamableAnimal.this.unableToMoveToOwner() && TamableAnimal.this.shouldTryTeleportToOwner())
        TamableAnimal.this.tryToTeleportToOwner(); 
      super.tick();
    }
  }
}
