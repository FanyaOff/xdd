package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.phys.Vec3;

public class LlamaFollowCaravanGoal extends Goal {
  public final Llama llama;
  
  private double speedModifier;
  
  private static final int CARAVAN_LIMIT = 8;
  
  private int distCheckCounter;
  
  public LlamaFollowCaravanGoal(Llama llama, double speedModifier) {
    this.llama = llama;
    this.speedModifier = speedModifier;
    setFlags(EnumSet.of(Goal.Flag.MOVE));
  }
  
  public boolean canUse() {
    if (this.llama.isLeashed() || this.llama.inCaravan())
      return false; 
    List<Entity> llamas = this.llama.level().getEntities(this.llama, this.llama.getBoundingBox().inflate(9.0D, 4.0D, 9.0D), e -> 
        (e.is(EntityTypes.LLAMA) || e.is(EntityTypes.TRADER_LLAMA)));
    Llama closest = null;
    double closestDistSquare = Double.MAX_VALUE;
    for (Entity entity : llamas) {
      Llama candidate = (Llama)entity;
      if (!candidate.inCaravan() || candidate.hasCaravanTail())
        continue; 
      double distSquare = this.llama.distanceToSqr(candidate);
      if (distSquare > closestDistSquare)
        continue; 
      closestDistSquare = distSquare;
      closest = candidate;
    } 
    if (closest == null)
      for (Entity entity : llamas) {
        Llama candidate = (Llama)entity;
        if (!candidate.isLeashed())
          continue; 
        if (candidate.hasCaravanTail())
          continue; 
        double distSquare = this.llama.distanceToSqr(candidate);
        if (distSquare > closestDistSquare)
          continue; 
        closestDistSquare = distSquare;
        closest = candidate;
      }  
    if (closest == null)
      return false; 
    if (closestDistSquare < 4.0D)
      return false; 
    if (!closest.isLeashed() && !firstIsLeashed(closest, 1))
      return false; 
    this.llama.joinCaravan(closest);
    return true;
  }
  
  public boolean canContinueToUse() {
    if (!this.llama.inCaravan() || !this.llama.getCaravanHead().isAlive() || !firstIsLeashed(this.llama, 0))
      return false; 
    double distSqr = this.llama.distanceToSqr(this.llama.getCaravanHead());
    if (distSqr > 676.0D) {
      if (this.speedModifier <= 3.0D) {
        this.speedModifier *= 1.2D;
        this.distCheckCounter = reducedTickDelay(40);
        return true;
      } 
      if (this.distCheckCounter == 0)
        return false; 
    } 
    if (this.distCheckCounter > 0)
      this.distCheckCounter--; 
    return true;
  }
  
  public void stop() {
    this.llama.leaveCaravan();
    this.speedModifier = 2.1D;
  }
  
  public void tick() {
    if (!this.llama.inCaravan())
      return; 
    if (this.llama.getLeashHolder() instanceof net.minecraft.world.entity.decoration.LeashFenceKnotEntity)
      return; 
    Llama follows = this.llama.getCaravanHead();
    double distanceTo = (double)this.llama.distanceTo(follows);
    float wantedDistance = 2.0F;
    Vec3 delta = new Vec3(follows.getX() - this.llama.getX(), follows.getY() - this.llama.getY(), follows.getZ() - this.llama.getZ()).normalize().scale(Math.max(distanceTo - 2.0D, 0.0D));
    this.llama.getNavigation().moveTo(this.llama.getX() + delta.x, this.llama.getY() + delta.y, this.llama.getZ() + delta.z, this.speedModifier);
  }
  
  private boolean firstIsLeashed(Llama currentMob, int counter) {
    if (counter > 8)
      return false; 
    if (currentMob.inCaravan()) {
      if (currentMob.getCaravanHead().isLeashed())
        return true; 
      return firstIsLeashed(currentMob.getCaravanHead(), ++counter);
    } 
    return false;
  }
}
