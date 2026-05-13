package net.minecraft.world.entity.ai.goal.target;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class DefendVillageTargetGoal extends TargetGoal {
  private final IronGolem golem;
  
  private LivingEntity potentialTarget;
  
  private final TargetingConditions attackTargeting = TargetingConditions.forCombat().range(64.0D);
  
  public DefendVillageTargetGoal(IronGolem golem) {
    super(golem, false, true);
    this.golem = golem;
    setFlags(EnumSet.of(Goal.Flag.TARGET));
  }
  
  public boolean canUse() {
    AABB grow = this.golem.getBoundingBox().inflate(10.0D, 8.0D, 10.0D);
    ServerLevel level = getServerLevel(this.golem);
    List<? extends LivingEntity> villagers = level.getNearbyEntities(Villager.class, this.attackTargeting, this.golem, grow);
    List<Player> players = level.getNearbyPlayers(this.attackTargeting, this.golem, grow);
    for (LivingEntity livingEntity1 : villagers) {
      Villager villager = (Villager)livingEntity1;
      for (Player player : players) {
        int reputation = villager.getPlayerReputation(player);
        if (reputation <= -100)
          this.potentialTarget = player; 
      } 
    } 
    if (this.potentialTarget == null)
      return false; 
    LivingEntity livingEntity = this.potentialTarget;
    if (livingEntity instanceof Player) {
      Player player = (Player)livingEntity;
      if (player.isSpectator() || player.isCreative())
        return false; 
    } 
    return true;
  }
  
  public void start() {
    this.golem.setTarget(this.potentialTarget);
    super.start();
  }
}
