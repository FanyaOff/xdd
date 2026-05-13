package net.minecraft.world.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

public abstract class PathfinderMob extends Mob {
  protected static final float DEFAULT_WALK_TARGET_VALUE = 0.0F;
  
  protected PathfinderMob(EntityType<? extends PathfinderMob> type, Level level) {
    super((EntityType)type, level);
  }
  
  public float getWalkTargetValue(BlockPos pos) {
    return getWalkTargetValue(pos, level());
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    return 0.0F;
  }
  
  public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason spawnReason) {
    return (getWalkTargetValue(blockPosition(), level) >= 0.0F);
  }
  
  public boolean isPathFinding() {
    return !getNavigation().isDone();
  }
  
  public boolean isPanicking() {
    if (!this.brain.isBrainDead() && this.brain.hasMemoryValue(MemoryModuleType.IS_PANICKING))
      return this.brain.<Boolean>getMemory(MemoryModuleType.IS_PANICKING).isPresent(); 
    for (WrappedGoal wrappedGoal : this.goalSelector.getAvailableGoals()) {
      if (wrappedGoal.isRunning() && wrappedGoal.getGoal() instanceof net.minecraft.world.entity.ai.goal.PanicGoal)
        return true; 
    } 
    return false;
  }
  
  protected boolean shouldStayCloseToLeashHolder() {
    return true;
  }
  
  public void closeRangeLeashBehaviour(Entity leashHolder) {
    super.closeRangeLeashBehaviour(leashHolder);
    if (shouldStayCloseToLeashHolder() && !isPanicking()) {
      this.goalSelector.enableControlFlag(Goal.Flag.MOVE);
      float wantedDistance = 2.0F;
      float distanceTo = distanceTo(leashHolder);
      Vec3 delta = new Vec3(leashHolder.getX() - getX(), leashHolder.getY() - getY(), leashHolder.getZ() - getZ()).normalize().scale((double)Math.max(distanceTo - 2.0F, 0.0F));
      getNavigation().moveTo(getX() + delta.x, getY() + delta.y, getZ() + delta.z, followLeashSpeed());
    } 
  }
  
  public void whenLeashedTo(Entity leashHolder) {
    setHomeTo(leashHolder.blockPosition(), (int)leashElasticDistance() - 1);
    super.whenLeashedTo(leashHolder);
  }
  
  protected double followLeashSpeed() {
    return 1.0D;
  }
}
