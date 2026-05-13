package net.minecraft.world.entity.monster;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class PatrollingMonster extends Monster {
  private static final boolean DEFAULT_PATROL_LEADER = false;
  
  private static final boolean DEFAULT_PATROLLING = false;
  
  private BlockPos patrolTarget;
  
  private boolean patrolLeader = false;
  
  private boolean patrolling = false;
  
  protected PatrollingMonster(EntityType<? extends PatrollingMonster> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(4, new LongDistancePatrolGoal(this, 0.7D, 0.595D));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.storeNullable("patrol_target", BlockPos.CODEC, this.patrolTarget);
    output.putBoolean("PatrolLeader", this.patrolLeader);
    output.putBoolean("Patrolling", this.patrolling);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.patrolTarget = input.<BlockPos>read("patrol_target", BlockPos.CODEC).orElse(null);
    this.patrolLeader = input.getBooleanOr("PatrolLeader", false);
    this.patrolling = input.getBooleanOr("Patrolling", false);
  }
  
  public boolean canBeLeader() {
    return true;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (spawnReason != EntitySpawnReason.PATROL && spawnReason != EntitySpawnReason.EVENT && spawnReason != EntitySpawnReason.STRUCTURE && 
      level.getRandom().nextFloat() < 0.06F && canBeLeader())
      this.patrolLeader = true; 
    if (isPatrolLeader()) {
      setItemSlot(EquipmentSlot.HEAD, Raid.getOminousBannerInstance(registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)));
      setDropChance(EquipmentSlot.HEAD, 2.0F);
    } 
    if (spawnReason == EntitySpawnReason.PATROL)
      this.patrolling = true; 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public static boolean checkPatrollingMonsterSpawnRules(EntityType<? extends PatrollingMonster> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    if (level.getBrightness(LightLayer.BLOCK, pos) > 8)
      return false; 
    return checkAnyLightMonsterSpawnRules((EntityType)type, level, spawnReason, pos, random);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return (!this.patrolling || distSqr > 16384.0D);
  }
  
  public void setPatrolTarget(BlockPos target) {
    this.patrolTarget = target;
    this.patrolling = true;
  }
  
  public BlockPos getPatrolTarget() {
    return this.patrolTarget;
  }
  
  public boolean hasPatrolTarget() {
    return (this.patrolTarget != null);
  }
  
  public void setPatrolLeader(boolean isLeader) {
    this.patrolLeader = isLeader;
    this.patrolling = true;
  }
  
  public boolean isPatrolLeader() {
    return this.patrolLeader;
  }
  
  public boolean canJoinPatrol() {
    return true;
  }
  
  public void findPatrolTarget() {
    this.patrolTarget = blockPosition().offset(-500 + this.random.nextInt(1000), 0, -500 + this.random.nextInt(1000));
    this.patrolling = true;
  }
  
  protected boolean isPatrolling() {
    return this.patrolling;
  }
  
  protected void setPatrolling(boolean value) {
    this.patrolling = value;
  }
  
  public static class LongDistancePatrolGoal<T extends PatrollingMonster> extends Goal {
    private static final int NAVIGATION_FAILED_COOLDOWN = 200;
    
    private final T mob;
    
    private final double speedModifier;
    
    private final double leaderSpeedModifier;
    
    private long cooldownUntil;
    
    public LongDistancePatrolGoal(T mob, double speedModifier, double leaderSpeedModifier) {
      this.mob = mob;
      this.speedModifier = speedModifier;
      this.leaderSpeedModifier = leaderSpeedModifier;
      this.cooldownUntil = -1L;
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      boolean isOnCooldown = (this.mob.level().getGameTime() < this.cooldownUntil);
      return (this.mob.isPatrolling() && this.mob.getTarget() == null && !this.mob.hasControllingPassenger() && this.mob.hasPatrolTarget() && !isOnCooldown);
    }
    
    public void start() {}
    
    public void stop() {}
    
    public void tick() {
      boolean patrolLeader = this.mob.isPatrolLeader();
      PathNavigation navigation = this.mob.getNavigation();
      if (navigation.isDone()) {
        List<PatrollingMonster> companions = findPatrolCompanions();
        if (this.mob.isPatrolling() && companions.isEmpty()) {
          this.mob.setPatrolling(false);
        } else if (!patrolLeader || !this.mob.getPatrolTarget().closerToCenterThan(this.mob.position(), 10.0D)) {
          Vec3 longDistanceTarget = Vec3.atBottomCenterOf(this.mob.getPatrolTarget());
          Vec3 selfVector = this.mob.position();
          Vec3 distance = selfVector.subtract(longDistanceTarget);
          longDistanceTarget = distance.yRot(90.0F).scale(0.4D).add(longDistanceTarget);
          Vec3 moveTarget = longDistanceTarget.subtract(selfVector).normalize().scale(10.0D).add(selfVector);
          BlockPos pathTarget = BlockPos.containing(moveTarget);
          pathTarget = this.mob.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pathTarget);
          if (!navigation.moveTo((double)pathTarget.getX(), (double)pathTarget.getY(), (double)pathTarget.getZ(), patrolLeader ? this.leaderSpeedModifier : this.speedModifier)) {
            moveRandomly();
            this.cooldownUntil = this.mob.level().getGameTime() + 200L;
          } else if (patrolLeader) {
            for (PatrollingMonster companion : companions)
              companion.setPatrolTarget(pathTarget); 
          } 
        } else {
          this.mob.findPatrolTarget();
        } 
      } 
    }
    
    private List<PatrollingMonster> findPatrolCompanions() {
      return this.mob.level().getEntitiesOfClass(PatrollingMonster.class, this.mob.getBoundingBox().inflate(16.0D), mob -> (mob.canJoinPatrol() && !mob.is((Entity)this.mob)));
    }
    
    private boolean moveRandomly() {
      RandomSource random = this.mob.getRandom();
      BlockPos pathTarget = this.mob.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, this.mob.blockPosition().offset(-8 + random.nextInt(16), 0, -8 + random.nextInt(16)));
      return this.mob.getNavigation().moveTo((double)pathTarget.getX(), (double)pathTarget.getY(), (double)pathTarget.getZ(), this.speedModifier);
    }
  }
}
