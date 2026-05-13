package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.LevelReader;

public abstract class MoveToBlockGoal extends Goal {
  private static final int GIVE_UP_TICKS = 1200;
  
  private static final int STAY_TICKS = 1200;
  
  private static final int INTERVAL_TICKS = 200;
  
  protected final PathfinderMob mob;
  
  public final double speedModifier;
  
  protected int nextStartTick;
  
  protected int tryTicks;
  
  private int maxStayTicks;
  
  protected BlockPos blockPos = BlockPos.ZERO;
  
  private boolean reachedTarget;
  
  private final int searchRange;
  
  private final int verticalSearchRange;
  
  protected int verticalSearchStart;
  
  public MoveToBlockGoal(PathfinderMob mob, double speedModifier, int searchRange) {
    this(mob, speedModifier, searchRange, 1);
  }
  
  public MoveToBlockGoal(PathfinderMob mob, double speedModifier, int searchRange, int verticalSearchRange) {
    this.mob = mob;
    this.speedModifier = speedModifier;
    this.searchRange = searchRange;
    this.verticalSearchStart = 0;
    this.verticalSearchRange = verticalSearchRange;
    setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
  }
  
  public boolean canUse() {
    if (this.nextStartTick > 0) {
      this.nextStartTick--;
      return false;
    } 
    this.nextStartTick = nextStartTick(this.mob);
    return findNearestBlock();
  }
  
  protected int nextStartTick(PathfinderMob mob) {
    return reducedTickDelay(200 + mob.getRandom().nextInt(200));
  }
  
  public boolean canContinueToUse() {
    return (this.tryTicks >= -this.maxStayTicks && this.tryTicks <= 1200 && isValidTarget(this.mob.level(), this.blockPos));
  }
  
  public void start() {
    moveMobToBlock();
    this.tryTicks = 0;
    this.maxStayTicks = this.mob.getRandom().nextInt(this.mob.getRandom().nextInt(1200) + 1200) + 1200;
  }
  
  protected void moveMobToBlock() {
    this.mob.getNavigation().moveTo((double)this.blockPos.getX() + 0.5D, (double)(this.blockPos.getY() + 1), (double)this.blockPos.getZ() + 0.5D, this.speedModifier);
  }
  
  public double acceptedDistance() {
    return 1.0D;
  }
  
  protected BlockPos getMoveToTarget() {
    return this.blockPos.above();
  }
  
  public boolean requiresUpdateEveryTick() {
    return true;
  }
  
  public void tick() {
    BlockPos moveToTarget = getMoveToTarget();
    if (!moveToTarget.closerToCenterThan(this.mob.position(), acceptedDistance())) {
      this.reachedTarget = false;
      this.tryTicks++;
      if (shouldRecalculatePath())
        this.mob.getNavigation().moveTo((double)moveToTarget.getX() + 0.5D, (double)moveToTarget.getY(), (double)moveToTarget.getZ() + 0.5D, this.speedModifier); 
    } else {
      this.reachedTarget = true;
      this.tryTicks--;
    } 
  }
  
  public boolean shouldRecalculatePath() {
    return (this.tryTicks % 40 == 0);
  }
  
  protected boolean isReachedTarget() {
    return this.reachedTarget;
  }
  
  protected boolean findNearestBlock() {
    int horizontalSearch = this.searchRange;
    int verticalSearch = this.verticalSearchRange;
    BlockPos mobPos = this.mob.blockPosition();
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int y = this.verticalSearchStart; y <= verticalSearch; y = (y > 0) ? -y : (1 - y)) {
      for (int r = 0; r < horizontalSearch; r++) {
        for (int x = 0; x <= r; x = (x > 0) ? -x : (1 - x)) {
          int z = (x < r && x > -r) ? r : 0;
          for (; z <= r; z = (z > 0) ? -z : (1 - z)) {
            pos.setWithOffset(mobPos, x, y - 1, z);
            if (this.mob.isWithinHome(pos) && isValidTarget(this.mob.level(), pos)) {
              this.blockPos = pos;
              return true;
            } 
          } 
        } 
      } 
    } 
    return false;
  }
  
  protected abstract boolean isValidTarget(LevelReader paramLevelReader, BlockPos paramBlockPos);
}
