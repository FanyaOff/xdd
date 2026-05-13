package net.minecraft.world.entity.raid;

import com.google.common.collect.Lists;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PathfindToRaidGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class Raider extends PatrollingMonster {
  protected static final EntityDataAccessor<Boolean> IS_CELEBRATING = SynchedEntityData.defineId(Raider.class, EntityDataSerializers.BOOLEAN);
  
  private static final Predicate<ItemEntity> ALLOWED_ITEMS = e -> (!e.hasPickUpDelay() && 
    e.isAlive() && 
    ItemStack.matches(e.getItem(), Raid.getOminousBannerInstance(e.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN))));
  
  private static final int DEFAULT_WAVE = 0;
  
  private static final boolean DEFAULT_CAN_JOIN_RAID = false;
  
  protected Raid raid;
  
  private int wave = 0;
  
  private boolean canJoinRaid = false;
  
  private int ticksOutsideRaid;
  
  protected Raider(EntityType<? extends Raider> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(1, new ObtainRaidLeaderBannerGoal(this));
    this.goalSelector.addGoal(3, new PathfindToRaidGoal(this));
    this.goalSelector.addGoal(4, new RaiderMoveThroughVillageGoal(this, 1.0499999523162842D, 1));
    this.goalSelector.addGoal(5, new RaiderCelebration(this));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(IS_CELEBRATING, Boolean.valueOf(false));
  }
  
  public boolean canJoinRaid() {
    return this.canJoinRaid;
  }
  
  public void setCanJoinRaid(boolean canJoinRaid) {
    this.canJoinRaid = canJoinRaid;
  }
  
  public void aiStep() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive()) {
        Raid currentRaid = getCurrentRaid();
        if (canJoinRaid())
          if (currentRaid == null) {
            if (level().getGameTime() % 20L == 0L) {
              Raid nearbyRaid = serverLevel.getRaidAt(blockPosition());
              if (nearbyRaid != null && Raids.canJoinRaid(this))
                nearbyRaid.joinRaid(serverLevel, nearbyRaid.getGroupsSpawned(), this, null, true); 
            } 
          } else {
            LivingEntity target = getTarget();
            if (target != null && (target.is(EntityTypes.PLAYER) || target.is(EntityTypes.IRON_GOLEM)))
              this.noActionTime = 0; 
          }  
      } 
    } 
    super.aiStep();
  }
  
  protected void updateNoActionTime() {
    this.noActionTime += 2;
  }
  
  public void die(DamageSource source) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      Entity killer = source.getEntity();
      Raid raidWhenKilled = getCurrentRaid();
      if (raidWhenKilled != null) {
        if (isPatrolLeader())
          raidWhenKilled.removeLeader(getWave()); 
        if (killer != null && killer.is(EntityTypes.PLAYER))
          raidWhenKilled.addHeroOfTheVillage(killer); 
        raidWhenKilled.removeFromRaid(serverLevel, this, false);
      } 
    } 
    super.die(source);
  }
  
  public boolean canJoinPatrol() {
    return !hasActiveRaid();
  }
  
  public void setCurrentRaid(Raid raid) {
    this.raid = raid;
  }
  
  public Raid getCurrentRaid() {
    return this.raid;
  }
  
  public boolean isCaptain() {
    ItemStack banner = getItemBySlot(EquipmentSlot.HEAD);
    boolean hasCaptainBanner = (!banner.isEmpty() && ItemStack.matches(banner, Raid.getOminousBannerInstance(registryAccess().lookupOrThrow(Registries.BANNER_PATTERN))));
    boolean patrolLeader = isPatrolLeader();
    return (hasCaptainBanner && patrolLeader);
  }
  
  public boolean hasRaid() {
    ServerLevel serverLevel;
    Level level = level();
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return false;
    } 
    return (getCurrentRaid() != null || serverLevel.getRaidAt(blockPosition()) != null);
  }
  
  public boolean hasActiveRaid() {
    return (getCurrentRaid() != null && getCurrentRaid().isActive());
  }
  
  public void setWave(int wave) {
    this.wave = wave;
  }
  
  public int getWave() {
    return this.wave;
  }
  
  public boolean isCelebrating() {
    return this.entityData.get(IS_CELEBRATING);
  }
  
  public void setCelebrating(boolean celebrating) {
    this.entityData.set(IS_CELEBRATING, Boolean.valueOf(celebrating));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Wave", this.wave);
    output.putBoolean("CanJoinRaid", this.canJoinRaid);
    if (this.raid != null) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        serverLevel.getRaids().getId(this.raid).ifPresent(id -> output.putInt("RaidId", id));
      } 
    } 
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.wave = input.getIntOr("Wave", 0);
    this.canJoinRaid = input.getBooleanOr("CanJoinRaid", false);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      input.getInt("RaidId").ifPresent(raidId -> {
            this.raid = serverLevel.getRaids().get(raidId.intValue());
            if (this.raid != null) {
              this.raid.addWaveMob(serverLevel, this.wave, this, false);
              if (isPatrolLeader())
                this.raid.setLeader(this.wave, this); 
            } 
          });
    } 
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    ItemStack itemStack = entity.getItem();
    boolean hasRaidLeader = (hasActiveRaid() && getCurrentRaid().getLeader(getWave()) != null);
    if (hasActiveRaid() && !hasRaidLeader && ItemStack.matches(itemStack, Raid.getOminousBannerInstance(registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)))) {
      EquipmentSlot slot = EquipmentSlot.HEAD;
      ItemStack current = getItemBySlot(slot);
      double dropChance = (double)getDropChances().byEquipment(slot);
      if (!current.isEmpty() && (double)Math.max(this.random.nextFloat() - 0.1F, 0.0F) < dropChance)
        spawnAtLocation(level, current); 
      onItemPickup(entity);
      setItemSlot(slot, itemStack);
      take(entity, itemStack.getCount());
      entity.discard();
      getCurrentRaid().setLeader(getWave(), this);
      setPatrolLeader(true);
    } else {
      super.pickUpItem(level, entity);
    } 
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    if (getCurrentRaid() == null)
      return super.removeWhenFarAway(distSqr); 
    return false;
  }
  
  public boolean requiresCustomPersistence() {
    return (super.requiresCustomPersistence() || getCurrentRaid() != null);
  }
  
  public int getTicksOutsideRaid() {
    return this.ticksOutsideRaid;
  }
  
  public void setTicksOutsideRaid(int ticksOutsideRaid) {
    this.ticksOutsideRaid = ticksOutsideRaid;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (hasActiveRaid())
      getCurrentRaid().updateBossbar(); 
    return super.hurtServer(level, source, damage);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    setCanJoinRaid((!is(EntityTypes.WITCH) || spawnReason != EntitySpawnReason.NATURAL));
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public abstract void applyRaidBuffs(ServerLevel paramServerLevel, int paramInt, boolean paramBoolean);
  
  public abstract SoundEvent getCelebrateSound();
  
  public class ObtainRaidLeaderBannerGoal<T extends Raider> extends Goal {
    private final T mob;
    
    private Int2LongOpenHashMap unreachableBannerCache = new Int2LongOpenHashMap();
    
    private Path pathToBanner;
    
    private ItemEntity pursuedBannerItemEntity;
    
    public ObtainRaidLeaderBannerGoal(T mob) {
      this.mob = mob;
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      if (cannotPickUpBanner())
        return false; 
      Int2LongOpenHashMap tempCache = new Int2LongOpenHashMap();
      double followRange = Raider.this.getAttributeValue(Attributes.FOLLOW_RANGE);
      List<ItemEntity> items = this.mob.level().getEntitiesOfClass(ItemEntity.class, this.mob.getBoundingBox().inflate(followRange, 8.0D, followRange), Raider.ALLOWED_ITEMS);
      for (ItemEntity banner : items) {
        long unreachableUntilTime = this.unreachableBannerCache.getOrDefault(banner.getId(), Long.MIN_VALUE);
        if (Raider.this.level().getGameTime() < unreachableUntilTime) {
          tempCache.put(banner.getId(), unreachableUntilTime);
          continue;
        } 
        Path path = this.mob.getNavigation().createPath(banner, 1);
        if (path != null && path.canReach()) {
          this.pathToBanner = path;
          this.pursuedBannerItemEntity = banner;
          return true;
        } 
        tempCache.put(banner.getId(), Raider.this.level().getGameTime() + 600L);
      } 
      this.unreachableBannerCache = tempCache;
      return false;
    }
    
    public boolean canContinueToUse() {
      if (this.pursuedBannerItemEntity == null || this.pathToBanner == null)
        return false; 
      if (this.pursuedBannerItemEntity.isRemoved())
        return false; 
      if (this.pathToBanner.isDone())
        return false; 
      if (cannotPickUpBanner())
        return false; 
      return true;
    }
    
    private boolean cannotPickUpBanner() {
      if (!this.mob.hasActiveRaid())
        return true; 
      if (this.mob.getCurrentRaid().isOver())
        return true; 
      if (!this.mob.canBeLeader())
        return true; 
      if (ItemStack.matches(this.mob.getItemBySlot(EquipmentSlot.HEAD), Raid.getOminousBannerInstance(this.mob.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN))))
        return true; 
      Raider leader = Raider.this.raid.getLeader(this.mob.getWave());
      if (leader != null && leader.isAlive())
        return true; 
      return false;
    }
    
    public void start() {
      this.mob.getNavigation().moveTo(this.pathToBanner, 1.149999976158142D);
    }
    
    public void stop() {
      this.pathToBanner = null;
      this.pursuedBannerItemEntity = null;
    }
    
    public void tick() {
      if (this.pursuedBannerItemEntity != null && this.pursuedBannerItemEntity.closerThan((Entity)this.mob, 1.414D))
        this.mob.pickUpItem(getServerLevel(Raider.this.level()), this.pursuedBannerItemEntity); 
    }
  }
  
  public class RaiderCelebration extends Goal {
    private final Raider mob;
    
    public RaiderCelebration(Raider mob) {
      this.mob = mob;
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      Raid currentRaid = this.mob.getCurrentRaid();
      return (this.mob.isAlive() && this.mob.getTarget() == null && currentRaid != null && currentRaid.isLoss());
    }
    
    public void start() {
      this.mob.setCelebrating(true);
      super.start();
    }
    
    public void stop() {
      this.mob.setCelebrating(false);
      super.stop();
    }
    
    public void tick() {
      if (!this.mob.isSilent() && this.mob.random.nextInt(adjustedTickDelay(100)) == 0)
        Raider.this.makeSound(Raider.this.getCelebrateSound()); 
      if (!this.mob.isPassenger() && this.mob.random.nextInt(adjustedTickDelay(50)) == 0)
        this.mob.getJumpControl().jump(); 
      super.tick();
    }
  }
  
  protected static class HoldGroundAttackGoal extends Goal {
    private final Raider mob;
    
    private final float hostileRadiusSqr;
    
    public final TargetingConditions shoutTargeting = TargetingConditions.forNonCombat().range(8.0D).ignoreLineOfSight().ignoreInvisibilityTesting();
    
    public HoldGroundAttackGoal(AbstractIllager mob, float hostileRadius) {
      this.mob = mob;
      this.hostileRadiusSqr = hostileRadius * hostileRadius;
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      LivingEntity lastHurtByMob = this.mob.getLastHurtByMob();
      return (this.mob.getCurrentRaid() == null && this.mob.isPatrolling() && this.mob.getTarget() != null && !this.mob.isAggressive() && (lastHurtByMob == null || !lastHurtByMob.is(EntityTypes.PLAYER)));
    }
    
    public void start() {
      super.start();
      this.mob.getNavigation().stop();
      List<Raider> nearbyEntities = getServerLevel(this.mob).getNearbyEntities(Raider.class, this.shoutTargeting, this.mob, this.mob.getBoundingBox().inflate(8.0D, 8.0D, 8.0D));
      for (Raider entity : nearbyEntities)
        entity.setTarget(this.mob.getTarget()); 
    }
    
    public void stop() {
      super.stop();
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
        List<Raider> nearbyEntities = getServerLevel(this.mob).getNearbyEntities(Raider.class, this.shoutTargeting, this.mob, this.mob.getBoundingBox().inflate(8.0D, 8.0D, 8.0D));
        for (Raider entity : nearbyEntities) {
          entity.setTarget(target);
          entity.setAggressive(true);
        } 
        this.mob.setAggressive(true);
      } 
    }
    
    public boolean requiresUpdateEveryTick() {
      return true;
    }
    
    public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target == null)
        return; 
      if (this.mob.distanceToSqr(target) > (double)this.hostileRadiusSqr) {
        this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.mob.random.nextInt(50) == 0)
          this.mob.playAmbientSound(); 
      } else {
        this.mob.setAggressive(true);
      } 
      super.tick();
    }
  }
  
  private static class RaiderMoveThroughVillageGoal extends Goal {
    private final Raider raider;
    
    private final double speedModifier;
    
    private BlockPos poiPos;
    
    private final List<BlockPos> visited = Lists.newArrayList();
    
    private final int distanceToPoi;
    
    private boolean stuck;
    
    public RaiderMoveThroughVillageGoal(Raider mob, double speedModifier, int distanceToPoi) {
      this.raider = mob;
      this.speedModifier = speedModifier;
      this.distanceToPoi = distanceToPoi;
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      updateVisited();
      return (isValidRaid() && hasSuitablePoi() && this.raider.getTarget() == null);
    }
    
    private boolean isValidRaid() {
      return (this.raider.hasActiveRaid() && !this.raider.getCurrentRaid().isOver());
    }
    
    private boolean hasSuitablePoi() {
      ServerLevel level = (ServerLevel)this.raider.level();
      BlockPos pos = this.raider.blockPosition();
      Optional<BlockPos> homePos = level.getPoiManager().getRandom(p -> p.is(PoiTypes.HOME), this::hasNotVisited, PoiManager.Occupancy.ANY, pos, 48, this.raider.random);
      if (homePos.isEmpty())
        return false; 
      this.poiPos = homePos.get().immutable();
      return true;
    }
    
    public boolean canContinueToUse() {
      if (this.raider.getNavigation().isDone())
        return false; 
      return (this.raider.getTarget() == null && !this.poiPos.closerToCenterThan(this.raider.position(), (double)(this.raider.getBbWidth() + (float)this.distanceToPoi)) && !this.stuck);
    }
    
    public void stop() {
      if (this.poiPos.closerToCenterThan(this.raider.position(), (double)this.distanceToPoi))
        this.visited.add(this.poiPos); 
    }
    
    public void start() {
      super.start();
      this.raider.setNoActionTime(0);
      this.raider.getNavigation().moveTo((double)this.poiPos.getX(), (double)this.poiPos.getY(), (double)this.poiPos.getZ(), this.speedModifier);
      this.stuck = false;
    }
    
    public void tick() {
      if (this.raider.getNavigation().isDone()) {
        Vec3 poiVec = Vec3.atBottomCenterOf(this.poiPos);
        Vec3 nextPos = DefaultRandomPos.getPosTowards(this.raider, 16, 7, poiVec, 0.3141592741012573D);
        if (nextPos == null)
          nextPos = DefaultRandomPos.getPosTowards(this.raider, 8, 7, poiVec, 1.5707963705062866D); 
        if (nextPos == null) {
          this.stuck = true;
          return;
        } 
        this.raider.getNavigation().moveTo(nextPos.x, nextPos.y, nextPos.z, this.speedModifier);
      } 
    }
    
    private boolean hasNotVisited(BlockPos poi) {
      for (BlockPos visitedPoi : this.visited) {
        if (Objects.equals(poi, visitedPoi))
          return false; 
      } 
      return true;
    }
    
    private void updateVisited() {
      if (this.visited.size() > 2)
        this.visited.remove(0); 
    }
  }
}
