package net.minecraft.world.entity.ai.behavior;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;

public class CrossbowAttack<E extends Mob & CrossbowAttackMob, T extends LivingEntity> extends Behavior<E> {
  private static final int TIMEOUT = 1200;
  
  private int attackDelay;
  
  private enum CrossbowState {
    UNCHARGED, CHARGING, CHARGED, READY_TO_ATTACK;
  }
  
  private CrossbowState crossbowState = CrossbowState.UNCHARGED;
  
  public CrossbowAttack() {
    super((Map<MemoryModuleType<?>, MemoryStatus>)ImmutableMap.of(MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED, MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT), 1200);
  }
  
  protected boolean checkExtraStartConditions(ServerLevel level, E body) {
    LivingEntity attackTarget = getAttackTarget((LivingEntity)body);
    return (body.isHolding(Items.CROSSBOW) && BehaviorUtils.canSee((LivingEntity)body, attackTarget) && BehaviorUtils.isWithinAttackRange((Mob)body, attackTarget, 0));
  }
  
  protected boolean canStillUse(ServerLevel level, E body, long timestamp) {
    return (body.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && checkExtraStartConditions(level, body));
  }
  
  protected void tick(ServerLevel level, E body, long timestamp) {
    LivingEntity target = getAttackTarget((LivingEntity)body);
    lookAtTarget((Mob)body, target);
    crossbowAttack(body, target);
  }
  
  protected void stop(ServerLevel level, E body, long timestamp) {
    if (body.isUsingItem())
      body.stopUsingItem(); 
    if (body.isHolding(Items.CROSSBOW)) {
      ((CrossbowAttackMob)body).setChargingCrossbow(false);
      body.getUseItem().set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
    } 
  }
  
  private void crossbowAttack(E body, LivingEntity target) {
    if (this.crossbowState == CrossbowState.UNCHARGED) {
      body.startUsingItem(ProjectileUtil.getWeaponHoldingHand((LivingEntity)body, Items.CROSSBOW));
      this.crossbowState = CrossbowState.CHARGING;
      ((CrossbowAttackMob)body).setChargingCrossbow(true);
    } else if (this.crossbowState == CrossbowState.CHARGING) {
      if (!body.isUsingItem())
        this.crossbowState = CrossbowState.UNCHARGED; 
      int pullTime = body.getTicksUsingItem();
      ItemStack useItem = body.getUseItem();
      if (pullTime >= CrossbowItem.getChargeDuration(useItem, (LivingEntity)body)) {
        body.releaseUsingItem();
        this.crossbowState = CrossbowState.CHARGED;
        this.attackDelay = 20 + body.getRandom().nextInt(20);
        ((CrossbowAttackMob)body).setChargingCrossbow(false);
      } 
    } else if (this.crossbowState == CrossbowState.CHARGED) {
      this.attackDelay--;
      if (this.attackDelay == 0)
        this.crossbowState = CrossbowState.READY_TO_ATTACK; 
    } else if (this.crossbowState == CrossbowState.READY_TO_ATTACK) {
      ((RangedAttackMob)body).performRangedAttack(target, 1.0F);
      this.crossbowState = CrossbowState.UNCHARGED;
    } 
  }
  
  private void lookAtTarget(Mob body, LivingEntity target) {
    body.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
  }
  
  private static LivingEntity getAttackTarget(LivingEntity body) {
    return body.getBrain().<LivingEntity>getMemory(MemoryModuleType.ATTACK_TARGET).get();
  }
}
