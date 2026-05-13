package net.minecraft.world.entity.ai.goal.target;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;

public class HurtByTargetGoal extends TargetGoal {
  private static final TargetingConditions HURT_BY_TARGETING = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
  
  private static final int ALERT_RANGE_Y = 10;
  
  private boolean alertSameType;
  
  private int timestamp;
  
  private final Class<?>[] toIgnoreDamage;
  
  private Class<?>[] toIgnoreAlert;
  
  public HurtByTargetGoal(PathfinderMob mob, Class<?>... ignoreDamageFromTheseTypes) {
    super(mob, true);
    this.toIgnoreDamage = ignoreDamageFromTheseTypes;
    setFlags(EnumSet.of(Goal.Flag.TARGET));
  }
  
  public boolean canUse() {
    int timestamp = this.mob.getLastHurtByMobTimestamp();
    LivingEntity lastHurtByMob = this.mob.getLastHurtByMob();
    if (timestamp == this.timestamp || lastHurtByMob == null)
      return false; 
    if (lastHurtByMob.is(EntityTypes.PLAYER) && getServerLevel(this.mob).getGameRules().get(GameRules.UNIVERSAL_ANGER))
      return false; 
    for (Class<?> ignoreClass : this.toIgnoreDamage) {
      if (ignoreClass.isAssignableFrom(lastHurtByMob.getClass()))
        return false; 
    } 
    return canAttack(lastHurtByMob, HURT_BY_TARGETING);
  }
  
  public HurtByTargetGoal setAlertOthers(Class<?>... exceptTheseTypes) {
    this.alertSameType = true;
    this.toIgnoreAlert = exceptTheseTypes;
    return this;
  }
  
  public void start() {
    this.mob.setTarget(this.mob.getLastHurtByMob());
    this.targetMob = this.mob.getTarget();
    this.timestamp = this.mob.getLastHurtByMobTimestamp();
    this.unseenMemoryTicks = 300;
    if (this.alertSameType)
      alertOthers(); 
    super.start();
  }
  
  protected void alertOthers() {
    double within = getFollowDistance();
    AABB searchAabb = AABB.unitCubeFromLowerCorner(this.mob.position()).inflate(within, 10.0D, within);
    List<? extends Mob> nearby = (List)this.mob.level().getEntitiesOfClass((Class)this.mob.getClass(), searchAabb, EntitySelector.NO_SPECTATORS);
    for (Mob other : nearby) {
      if (this.mob == other)
        continue; 
      if (other.getTarget() != null)
        continue; 
      Mob mob1 = this.mob;
      if (mob1 instanceof TamableAnimal) {
        TamableAnimal tamableAnimal = (TamableAnimal)mob1;
        if (tamableAnimal.getOwner() != ((TamableAnimal)other).getOwner())
          continue; 
      } 
      if (other.isAlliedTo(this.mob.getLastHurtByMob()))
        continue; 
      if (this.toIgnoreAlert != null) {
        boolean ignore = false;
        for (Class<?> ignoreClass : this.toIgnoreAlert) {
          if (other.getClass() == ignoreClass) {
            ignore = true;
            break;
          } 
        } 
        if (ignore)
          continue; 
      } 
      alertOther(other, this.mob.getLastHurtByMob());
    } 
  }
  
  protected void alertOther(Mob other, LivingEntity hurtByMob) {
    other.setTarget(hurtByMob);
  }
}
