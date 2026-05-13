package net.minecraft.world.entity.ai.behavior;

import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

public class SpearRetreat extends Behavior<PathfinderMob> {
  public static final int MIN_COOLDOWN_DISTANCE = 9;
  
  public static final int MAX_COOLDOWN_DISTANCE = 11;
  
  public static final int MAX_FLEEING_TIME = 100;
  
  private final double speedModifierWhenRepositioning;
  
  public SpearRetreat(double speedModifierWhenRepositioning) {
    super(Map.of(MemoryModuleType.SPEAR_STATUS, MemoryStatus.VALUE_PRESENT), 100);
    this.speedModifierWhenRepositioning = speedModifierWhenRepositioning;
  }
  
  private LivingEntity getTarget(PathfinderMob mob) {
    return mob.getBrain().<LivingEntity>getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
  }
  
  private boolean ableToAttack(PathfinderMob mob) {
    return (getTarget(mob) != null && mob.getMainHandItem().has(DataComponents.KINETIC_WEAPON));
  }
  
  protected boolean checkExtraStartConditions(ServerLevel level, PathfinderMob body) {
    if (!ableToAttack(body) || body.isUsingItem())
      return false; 
    if (body.getBrain().<SpearAttack.SpearStatus>getMemory(MemoryModuleType.SPEAR_STATUS).orElse(SpearAttack.SpearStatus.APPROACH) != SpearAttack.SpearStatus.RETREAT)
      return false; 
    LivingEntity target = getTarget(body);
    double targetDistSqr = body.distanceToSqr(target.getX(), target.getY(), target.getZ());
    int mountDistance = body.isPassenger() ? 2 : 0;
    double distance = Math.sqrt(targetDistSqr);
    Vec3 awayPos = LandRandomPos.getPosAway(body, Math.max(0.0D, (double)(9 + mountDistance) - distance), Math.max(1.0D, (double)(11 + mountDistance) - distance), 7, target.position());
    if (awayPos == null)
      return false; 
    body.getBrain().setMemory(MemoryModuleType.SPEAR_FLEEING_POSITION, awayPos);
    return true;
  }
  
  protected void start(ServerLevel level, PathfinderMob body, long timestamp) {
    body.setAggressive(true);
    body.getBrain().setMemory(MemoryModuleType.SPEAR_FLEEING_TIME, Integer.valueOf(0));
    super.start(level, body, timestamp);
  }
  
  protected boolean canStillUse(ServerLevel level, PathfinderMob body, long timestamp) {
    return (body.getBrain().<Integer>getMemory(MemoryModuleType.SPEAR_FLEEING_TIME).orElse(Integer.valueOf(100)) < 100 && 
      body.getBrain().<Vec3>getMemory(MemoryModuleType.SPEAR_FLEEING_POSITION).isPresent() && 
      !body.getNavigation().isDone() && 
      ableToAttack(body));
  }
  
  protected void tick(ServerLevel level, PathfinderMob mob, long timestamp) {
    LivingEntity target = getTarget(mob);
    Entity mount = mob.getRootVehicle();
    Mob vehicleMob = (Mob)mount;
    float speedModifier = (mount instanceof Mob) ? vehicleMob.chargeSpeedModifier() : 1.0F;
    mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
    mob.getBrain().setMemory(MemoryModuleType.SPEAR_FLEEING_TIME, Integer.valueOf(mob.getBrain().<Integer>getMemory(MemoryModuleType.SPEAR_FLEEING_TIME).orElse(Integer.valueOf(0)) + 1));
    mob.getBrain().<Vec3>getMemory(MemoryModuleType.SPEAR_FLEEING_POSITION).ifPresent(fleePos -> 
        mob.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z, (double)speedModifier * this.speedModifierWhenRepositioning));
  }
  
  protected void stop(ServerLevel level, PathfinderMob body, long timestamp) {
    body.getNavigation().stop();
    body.setAggressive(false);
    body.stopUsingItem();
    body.getBrain().eraseMemory(MemoryModuleType.SPEAR_FLEEING_TIME);
    body.getBrain().eraseMemory(MemoryModuleType.SPEAR_FLEEING_POSITION);
    body.getBrain().eraseMemory(MemoryModuleType.SPEAR_STATUS);
  }
}
