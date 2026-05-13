package net.minecraft.client.renderer.fog.environment;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class BlindnessFogEnvironment extends MobEffectFogEnvironment {
  public Holder<MobEffect> getMobEffect() {
    return MobEffects.BLINDNESS;
  }
  
  public void setupFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker) {
    Entity entity = camera.entity();
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      MobEffectInstance effect = livingEntity.getEffect(getMobEffect());
      if (effect != null) {
        float distance = effect.isInfiniteDuration() ? 5.0F : Mth.lerp(Math.min(1.0F, (float)effect.getDuration() / 20.0F), renderDistance, 5.0F);
        fog.environmentalStart = distance * 0.25F;
        fog.environmentalEnd = distance;
        fog.skyEnd = distance * 0.8F;
        fog.cloudEnd = distance * 0.8F;
      } 
    } 
  }
  
  public float getModifiedDarkness(LivingEntity entity, float darkness, float partialTickTime) {
    MobEffectInstance instance = entity.getEffect(getMobEffect());
    if (instance != null)
      if (instance.endsWithin(19)) {
        darkness = Math.max((float)instance.getDuration() / 20.0F, darkness);
      } else {
        darkness = 1.0F;
      }  
    return darkness;
  }
}
