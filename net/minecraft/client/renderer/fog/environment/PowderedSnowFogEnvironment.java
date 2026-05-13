package net.minecraft.client.renderer.fog.environment;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;

public class PowderedSnowFogEnvironment extends FogEnvironment {
  private static final int COLOR = -6308916;
  
  public int getBaseColor(ClientLevel level, Camera camera, int renderDistance, float partialTicks) {
    return -6308916;
  }
  
  public void setupFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker) {
    if (camera.entity().isSpectator()) {
      fog.environmentalStart = -8.0F;
      fog.environmentalEnd = renderDistance * 0.5F;
    } else {
      fog.environmentalStart = 0.0F;
      fog.environmentalEnd = 2.0F;
    } 
    fog.skyEnd = fog.environmentalEnd;
    fog.cloudEnd = fog.environmentalEnd;
  }
  
  public boolean isApplicable(FogType fogType, Entity entity) {
    return (fogType == FogType.POWDER_SNOW);
  }
}
