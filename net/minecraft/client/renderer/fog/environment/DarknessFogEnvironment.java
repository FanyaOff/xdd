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

public class DarknessFogEnvironment extends MobEffectFogEnvironment {
  public Holder<MobEffect> getMobEffect() {
    return MobEffects.DARKNESS;
  }
  
  public void setupFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker) {
    Entity entity = camera.entity();
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      MobEffectInstance effect = livingEntity.getEffect(getMobEffect());
      if (effect != null) {
        float distance = Mth.lerp(effect.getBlendFactor(livingEntity, deltaTracker.getGameTimeDeltaPartialTick(false)), renderDistance, 15.0F);
        fog.environmentalStart = distance * 0.75F;
        fog.environmentalEnd = distance;
        fog.skyEnd = distance;
        fog.cloudEnd = distance;
      } 
    } 
  }
  
  public float getModifiedDarkness(LivingEntity entity, float darkness, float partialTickTime) {
    MobEffectInstance instance = entity.getEffect(getMobEffect());
    return (instance != null) ? Math.max(instance.getBlendFactor(entity, partialTickTime), darkness) : darkness;
  }
}
