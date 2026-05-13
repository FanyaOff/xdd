package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BegGoal extends Goal {
  private final Wolf wolf;
  
  private Player player;
  
  private final ServerLevel level;
  
  private final float lookDistance;
  
  private int lookTime;
  
  private final TargetingConditions begTargeting;
  
  public BegGoal(Wolf wolf, float lookDistance) {
    this.wolf = wolf;
    this.level = getServerLevel(wolf);
    this.lookDistance = lookDistance;
    this.begTargeting = TargetingConditions.forNonCombat().range((double)lookDistance);
    setFlags(EnumSet.of(Goal.Flag.LOOK));
  }
  
  public boolean canUse() {
    this.player = this.level.getNearestPlayer(this.begTargeting, this.wolf);
    if (this.player == null)
      return false; 
    return playerHoldingInteresting(this.player);
  }
  
  public boolean canContinueToUse() {
    if (!this.player.isAlive())
      return false; 
    if (this.wolf.distanceToSqr(this.player) > (double)(this.lookDistance * this.lookDistance))
      return false; 
    return (this.lookTime > 0 && playerHoldingInteresting(this.player));
  }
  
  public void start() {
    this.wolf.setIsInterested(true);
    this.lookTime = adjustedTickDelay(40 + this.wolf.getRandom().nextInt(40));
  }
  
  public void stop() {
    this.wolf.setIsInterested(false);
    this.player = null;
  }
  
  public void tick() {
    this.wolf.getLookControl().setLookAt(this.player.getX(), this.player.getEyeY(), this.player.getZ(), 10.0F, (float)this.wolf.getMaxHeadXRot());
    this.lookTime--;
  }
  
  private boolean playerHoldingInteresting(Player player) {
    for (InteractionHand hand : InteractionHand.values()) {
      ItemStack itemStack = player.getItemInHand(hand);
      if (itemStack.is(Items.BONE) || this.wolf.isFood(itemStack))
        return true; 
    } 
    return false;
  }
}
