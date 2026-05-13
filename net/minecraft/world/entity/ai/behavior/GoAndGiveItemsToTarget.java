package net.minecraft.world.entity.ai.behavior;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class GoAndGiveItemsToTarget<E extends LivingEntity & InventoryCarrier> extends Behavior<E> {
  private static final int CLOSE_ENOUGH_DISTANCE_TO_TARGET = 3;
  
  private static final int ITEM_PICKUP_COOLDOWN_AFTER_THROWING = 60;
  
  private final Vec3 throwVelocity;
  
  private final Function<LivingEntity, Optional<PositionTracker>> targetPositionGetter;
  
  private final float speedModifier;
  
  private final ItemThrower<E> itemThrower;
  
  public GoAndGiveItemsToTarget(Function<LivingEntity, Optional<PositionTracker>> targetPositionGetter, float speedModifier, int timeoutDuration, ItemThrower<E> itemThrower) {
    super(Map.of(MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED, MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED, MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS, MemoryStatus.REGISTERED), timeoutDuration);
    this.targetPositionGetter = targetPositionGetter;
    this.speedModifier = speedModifier;
    this.itemThrower = itemThrower;
    this.throwVelocity = new Vec3(0.20000000298023224D, 0.30000001192092896D, 0.20000000298023224D);
  }
  
  protected boolean checkExtraStartConditions(ServerLevel level, E body) {
    return canThrowItemToTarget(body);
  }
  
  protected boolean canStillUse(ServerLevel level, E body, long timestamp) {
    return canThrowItemToTarget(body);
  }
  
  protected void start(ServerLevel level, E body, long timestamp) {
    this.targetPositionGetter.apply((LivingEntity)body).ifPresent(positionTracker -> 
        BehaviorUtils.setWalkAndLookTargetMemories(body, positionTracker, this.speedModifier, 3));
  }
  
  protected void tick(ServerLevel level, E body, long timestamp) {
    Optional<PositionTracker> targetPosition = this.targetPositionGetter.apply((LivingEntity)body);
    if (targetPosition.isEmpty())
      return; 
    PositionTracker depositTarget = targetPosition.get();
    Vec3 depositPosition = depositTarget.currentPosition();
    double distanceToTarget = depositPosition.distanceTo(body.getEyePosition());
    if (distanceToTarget < 3.0D) {
      ItemStack item = ((InventoryCarrier)body).getInventory().removeItem(0, 1);
      if (!item.isEmpty()) {
        BehaviorUtils.throwItem((LivingEntity)body, item, depositPosition.add(0.0D, 1.0D, 0.0D), this.throwVelocity, 0.2F);
        this.itemThrower.onItemThrown(level, body, item, depositTarget.currentBlockPosition());
        body.getBrain().setMemory(MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS, Integer.valueOf(60));
      } 
    } 
  }
  
  private boolean canThrowItemToTarget(E body) {
    if (((InventoryCarrier)body).getInventory().isEmpty())
      return false; 
    Optional<PositionTracker> positionTracker = this.targetPositionGetter.apply((LivingEntity)body);
    return positionTracker.isPresent();
  }
  
  @FunctionalInterface
  public static interface ItemThrower<E> {
    void onItemThrown(ServerLevel param1ServerLevel, E param1E, ItemStack param1ItemStack, BlockPos param1BlockPos);
  }
}
