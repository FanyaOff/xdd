package net.minecraft.client.renderer.fog.environment;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;

public class LavaFogEnvironment extends FogEnvironment {
  private static final int COLOR = -6743808;
  
  public int getBaseColor(ClientLevel level, Camera camera, int renderDistance, float partialTicks) {
    return -6743808;
  }
  
  public void setupFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker) {
    assert false : "Decompilation failed at line #23 -> offsets [0]";
    assert false : "Decompilation failed at line #24 -> offsets [10]";
    assert false : "Decompilation failed at line #25 -> offsets [16]";
    assert false : "Decompilation failed at line #26 -> offsets [28]";
    assert false : "Decompilation failed at line #27 -> offsets [60]";
    assert false : "Decompilation failed at line #28 -> offsets [65]";
    assert false : "Decompilation failed at line #30 -> offsets [74]";
    assert false : "Decompilation failed at line #31 -> offsets [80]";
    assert false : "Decompilation failed at line #33 -> offsets [85]";
    assert false : "Decompilation failed at line #34 -> offsets [93]";
    assert false : "Decompilation failed at line #35 -> offsets [101]";
  }
  
  public boolean isApplicable(FogType fogType, Entity entity) {
    return (fogType == FogType.LAVA);
  }
}
