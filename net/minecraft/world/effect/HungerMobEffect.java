package net.minecraft.world.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

class HungerMobEffect extends MobEffect {
  protected HungerMobEffect(MobEffectCategory category, int color) {
    super(category, color);
  }
  
  public boolean applyEffectTick(ServerLevel serverLevel, LivingEntity mob, int amplification) {
    if (mob instanceof Player) {
      Player player = (Player)mob;
      player.causeFoodExhaustion(0.005F * (float)(amplification + 1));
    } 
    return true;
  }
  
  public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
    return true;
  }
}
