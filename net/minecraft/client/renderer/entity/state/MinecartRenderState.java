package net.minecraft.client.renderer.entity.state;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.world.phys.Vec3;

public class MinecartRenderState extends EntityRenderState {
  public float xRot;
  
  public float yRot;
  
  public long offsetSeed;
  
  public int hurtDir;
  
  public float hurtTime;
  
  public float damageTime;
  
  public int displayOffset;
  
  public BlockModelRenderState displayBlockModel = new BlockModelRenderState();
  
  public boolean isNewRender;
  
  public Vec3 renderPos;
  
  public Vec3 posOnRail;
  
  public Vec3 frontPos;
  
  public Vec3 backPos;
}
