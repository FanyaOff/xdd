package net.minecraft.client.renderer.fog.environment;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;

public class WaterFogEnvironment extends FogEnvironment {
  public void setupFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker) {
    float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(false);
    fog.environmentalStart = camera.attributeProbe().getValue(EnvironmentAttributes.WATER_FOG_START_DISTANCE, partialTicks);
    fog.environmentalEnd = camera.attributeProbe().getValue(EnvironmentAttributes.WATER_FOG_END_DISTANCE, partialTicks);
    Entity entity = camera.entity();
    if (entity instanceof LocalPlayer) {
      LocalPlayer player = (LocalPlayer)entity;
      fog.environmentalEnd *= Math.max(0.25F, player.getWaterVision());
    } 
    fog.skyEnd = fog.environmentalEnd;
    fog.cloudEnd = fog.environmentalEnd;
  }
  
  public boolean isApplicable(FogType fogType, Entity entity) {
    return (fogType == FogType.WATER);
  }
  
  public int getBaseColor(ClientLevel level, Camera camera, int renderDistance, float partialTicks) {
    return camera.attributeProbe().getValue(EnvironmentAttributes.WATER_FOG_COLOR, partialTicks);
  }
}
