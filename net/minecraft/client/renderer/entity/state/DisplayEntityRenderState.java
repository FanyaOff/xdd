package net.minecraft.client.renderer.entity.state;

import net.minecraft.world.entity.Display;

public abstract class DisplayEntityRenderState extends EntityRenderState {
  public Display.RenderState renderState;
  
  public float interpolationProgress;
  
  public float entityYRot;
  
  public float entityXRot;
  
  public float cameraYRot;
  
  public float cameraXRot;
  
  public abstract boolean hasSubState();
}
