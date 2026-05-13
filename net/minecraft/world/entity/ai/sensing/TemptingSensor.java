package net.minecraft.world.entity.ai.sensing;

import com.google.common.collect.ImmutableSet;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class TemptingSensor extends Sensor<PathfinderMob> {
  private static final TargetingConditions TEMPT_TARGETING = TargetingConditions.forNonCombat().ignoreLineOfSight();
  
  private final BiPredicate<PathfinderMob, ItemStack> temptations;
  
  public TemptingSensor(Predicate<ItemStack> tt) {
    this((BiPredicate<PathfinderMob, ItemStack>)((m, i) -> tt.test(i)));
  }
  
  public static TemptingSensor forAnimal() {
    return new TemptingSensor((BiPredicate<PathfinderMob, ItemStack>)((m, i) -> {
          if (m instanceof Animal) {
            Animal animal = (Animal)m;
            return animal.isFood(i);
          } 
          return false;
        }));
  }
  
  private TemptingSensor(BiPredicate<PathfinderMob, ItemStack> temptations) {
    this.temptations = temptations;
  }
  
  protected void doTick(ServerLevel level, PathfinderMob body) {
    Brain<?> brain = body.getBrain();
    TargetingConditions targeting = TEMPT_TARGETING.copy().range((double)(float)body.getAttributeValue(Attributes.TEMPT_RANGE));
    Objects.requireNonNull(body);
    List<Player> players = (List<Player>)level.players().stream().filter(EntitySelector.NO_SPECTATORS).filter(player -> targeting.test(level, body, player)).filter(p -> playerHoldingTemptation(body, p)).filter(player -> !body.hasPassenger(player)).sorted(Comparator.comparingDouble(body::distanceToSqr))
      .collect(Collectors.toList());
    if (!players.isEmpty()) {
      Player player = players.get(0);
      brain.setMemory(MemoryModuleType.TEMPTING_PLAYER, player);
    } else {
      brain.eraseMemory(MemoryModuleType.TEMPTING_PLAYER);
    } 
  }
  
  private boolean playerHoldingTemptation(PathfinderMob mob, Player player) {
    return (isTemptation(mob, player.getMainHandItem()) || isTemptation(mob, player.getOffhandItem()));
  }
  
  private boolean isTemptation(PathfinderMob mob, ItemStack itemStack) {
    return this.temptations.test(mob, itemStack);
  }
  
  public Set<MemoryModuleType<?>> requires() {
    return (Set<MemoryModuleType<?>>)ImmutableSet.of(MemoryModuleType.TEMPTING_PLAYER);
  }
}
