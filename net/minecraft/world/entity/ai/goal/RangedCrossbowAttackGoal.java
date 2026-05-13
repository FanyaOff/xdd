package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;

public class RangedCrossbowAttackGoal<T extends Monster & RangedAttackMob & CrossbowAttackMob> extends Goal {
  public static final UniformInt PATHFINDING_DELAY_RANGE = TimeUtil.rangeOfSeconds(1, 2);
  
  private final T mob;
  
  private enum CrossbowState {
    UNCHARGED, CHARGING, CHARGED, READY_TO_ATTACK;
  }
  
  private CrossbowState crossbowState = CrossbowState.UNCHARGED;
  
  private final double speedModifier;
  
  private final float attackRadiusSqr;
  
  private int seeTime;
  
  private int attackDelay;
  
  private int updatePathDelay;
  
  public RangedCrossbowAttackGoal(T mob, double speedModifier, float attackRadius) {
    this.mob = mob;
    this.speedModifier = speedModifier;
    this.attackRadiusSqr = attackRadius * attackRadius;
    setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
  }
  
  public boolean canUse() {
    return (isValidTarget() && isHoldingCrossbow());
  }
  
  private boolean isHoldingCrossbow() {
    return this.mob.isHolding(Items.CROSSBOW);
  }
  
  public boolean canContinueToUse() {
    return (isValidTarget() && (canUse() || !this.mob.getNavigation().isDone()) && isHoldingCrossbow());
  }
  
  private boolean isValidTarget() {
    return (this.mob.getTarget() != null && this.mob.getTarget().isAlive());
  }
  
  public void stop() {
    super.stop();
    this.mob.setAggressive(false);
    this.mob.setTarget(null);
    this.seeTime = 0;
    if (this.mob.isUsingItem()) {
      this.mob.stopUsingItem();
      ((CrossbowAttackMob)this.mob).setChargingCrossbow(false);
      this.mob.getUseItem().set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
    } 
  }
  
  public boolean requiresUpdateEveryTick() {
    return true;
  }
  
  public void tick() {
    LivingEntity target = this.mob.getTarget();
    if (target == null)
      return; 
    boolean hasLineOfSight = this.mob.getSensing().hasLineOfSight(target);
    boolean hadLineOfSight = (this.seeTime > 0);
    if (hasLineOfSight != hadLineOfSight)
      this.seeTime = 0; 
    if (hasLineOfSight) {
      this.seeTime++;
    } else {
      this.seeTime--;
    } 
    double distanceToSqr = this.mob.distanceToSqr(target);
    boolean needsToMove = ((distanceToSqr > (double)this.attackRadiusSqr || this.seeTime < 5) && this.attackDelay == 0);
    if (needsToMove) {
      this.updatePathDelay--;
      if (this.updatePathDelay <= 0) {
        this.mob.getNavigation().moveTo(target, canRun() ? this.speedModifier : (this.speedModifier * 0.5D));
        this.updatePathDelay = PATHFINDING_DELAY_RANGE.sample(this.mob.getRandom());
      } 
    } else {
      this.updatePathDelay = 0;
      this.mob.getNavigation().stop();
    } 
    this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
    if (this.crossbowState == CrossbowState.UNCHARGED) {
      if (!needsToMove) {
        this.mob.startUsingItem(ProjectileUtil.getWeaponHoldingHand((LivingEntity)this.mob, Items.CROSSBOW));
        this.crossbowState = CrossbowState.CHARGING;
        ((CrossbowAttackMob)this.mob).setChargingCrossbow(true);
      } 
    } else if (this.crossbowState == CrossbowState.CHARGING) {
      if (!this.mob.isUsingItem())
        this.crossbowState = CrossbowState.UNCHARGED; 
      int pullTime = this.mob.getTicksUsingItem();
      ItemStack useItem = this.mob.getUseItem();
      if (pullTime >= CrossbowItem.getChargeDuration(useItem, (LivingEntity)this.mob)) {
        this.mob.releaseUsingItem();
        this.crossbowState = CrossbowState.CHARGED;
        this.attackDelay = 20 + this.mob.getRandom().nextInt(20);
        ((CrossbowAttackMob)this.mob).setChargingCrossbow(false);
      } 
    } else if (this.crossbowState == CrossbowState.CHARGED) {
      this.attackDelay--;
      if (this.attackDelay == 0)
        this.crossbowState = CrossbowState.READY_TO_ATTACK; 
    } else if (this.crossbowState == CrossbowState.READY_TO_ATTACK && 
      hasLineOfSight) {
      ((RangedAttackMob)this.mob).performRangedAttack(target, 1.0F);
      this.crossbowState = CrossbowState.UNCHARGED;
    } 
  }
  
  private boolean canRun() {
    return (this.crossbowState == CrossbowState.UNCHARGED);
  }
}
