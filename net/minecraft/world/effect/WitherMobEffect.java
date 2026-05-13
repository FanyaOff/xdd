package net.minecraft.world.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public class WitherMobEffect extends MobEffect {
  public static final int DAMAGE_INTERVAL = 40;
  
  protected WitherMobEffect(MobEffectCategory category, int color) {
    super(category, color);
  }
  
  public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
    mob.hurtServer(level, mob.damageSources().wither(), 1.0F);
    return true;
  }
  
  public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
    int interval = 40 >> amplification;
    if (interval > 0)
      return (tickCount % interval == 0); 
    return true;
  }
}
