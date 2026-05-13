package net.minecraft.world.entity.monster.creaking;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.DoNothing;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTargetSometimes;
import net.minecraft.world.entity.ai.behavior.SetWalkTargetFromAttackTargetIfTargetOutOfReach;
import net.minecraft.world.entity.ai.behavior.SetWalkTargetFromLookTarget;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.behavior.Swim;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;

public class CreakingAi {
  private static ActivityData<Creaking> initCoreActivity() {
    return ActivityData.create(Activity.CORE, 0, ImmutableList.of(new Swim<>(0.8F) {
            protected boolean checkExtraStartConditions(ServerLevel level, Creaking body) {
              return (body.canMove() && super.checkExtraStartConditions(level, body));
            }
          },  new LookAtTargetSink(45, 90), new MoveToTargetSink()));
  }
  
  private static ActivityData<Creaking> initIdleActivity() {
    return ActivityData.create(Activity.IDLE, 10, ImmutableList.of(
          StartAttacking.create((level, mob) -> mob.isActive(), (level, mob) -> mob.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER)), 
          SetEntityLookTargetSometimes.create(8.0F, UniformInt.of(30, 60)), new RunOne(
            (List<Pair<? extends BehaviorControl<? super LivingEntity>, Integer>>)ImmutableList.of(
              Pair.of(RandomStroll.stroll(0.3F), Integer.valueOf(2)), 
              Pair.of(SetWalkTargetFromLookTarget.create(0.3F, 3), Integer.valueOf(2)), 
              Pair.of(new DoNothing(30, 60), Integer.valueOf(1))))));
  }
  
  private static ActivityData<Creaking> initFightActivity(Creaking body) {
    return ActivityData.create(Activity.FIGHT, 10, ImmutableList.of(
          SetWalkTargetFromAttackTargetIfTargetOutOfReach.create(1.0F), 
          MeleeAttack.create(Creaking::canMove, 40), 
          StopAttackingIfTargetInvalid.create((level, target) -> !isAttackTargetStillReachable(body, target))), 
        (Set<Pair<MemoryModuleType<?>, MemoryStatus>>)ImmutableSet.of(Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)));
  }
  
  private static boolean isAttackTargetStillReachable(Creaking creaking, LivingEntity target) {
    Optional<List<Player>> visibleAttackablePlayers = creaking.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYERS);
    return visibleAttackablePlayers.map(players -> {
          if (target instanceof Player) {
            Player player = (Player)target;
            if (players.contains(player))
              return true; 
          } 
          return false;
        }).orElse(Boolean.valueOf(false));
  }
  
  protected static List<ActivityData<Creaking>> getActivities(Creaking creaking) {
    return List.of(
        initCoreActivity(), 
        initIdleActivity(), 
        initFightActivity(creaking));
  }
  
  public static void updateActivity(Creaking creaking) {
    if (!creaking.canMove()) {
      creaking.getBrain().useDefaultActivity();
    } else {
      creaking.getBrain().setActiveActivityToFirstValid((List<Activity>)ImmutableList.of(Activity.FIGHT, Activity.IDLE));
    } 
  }
}
