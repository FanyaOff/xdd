package net.minecraft.client.renderer.fog.environment;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;

public abstract class MobEffectFogEnvironment extends FogEnvironment {
  public abstract Holder<MobEffect> getMobEffect();
  
  public boolean providesColor() {
    return false;
  }
  
  public boolean modifiesDarkness() {
    return true;
  }
  
  public boolean isApplicable(FogType fogType, Entity entity) {
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      if (livingEntity.hasEffect(getMobEffect()))
        return true; 
    } 
    return false;
  }
}
