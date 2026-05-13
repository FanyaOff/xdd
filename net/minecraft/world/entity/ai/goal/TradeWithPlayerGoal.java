package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

public class TradeWithPlayerGoal extends Goal {
  private final AbstractVillager mob;
  
  public TradeWithPlayerGoal(AbstractVillager mob) {
    this.mob = mob;
    setFlags(EnumSet.of(Goal.Flag.JUMP, Goal.Flag.MOVE));
  }
  
  public boolean canUse() {
    if (!this.mob.isAlive())
      return false; 
    if (this.mob.isInWater())
      return false; 
    if (!this.mob.onGround())
      return false; 
    if (this.mob.hurtMarked)
      return false; 
    Player trader = this.mob.getTradingPlayer();
    if (trader == null)
      return false; 
    if (this.mob.distanceToSqr(trader) > 16.0D)
      return false; 
    return true;
  }
  
  public void start() {
    this.mob.getNavigation().stop();
  }
  
  public void stop() {
    this.mob.setTradingPlayer(null);
  }
}
