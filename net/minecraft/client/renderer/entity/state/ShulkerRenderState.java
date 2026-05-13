package net.minecraft.client.renderer.entity.state;

import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

public class ShulkerRenderState extends LivingEntityRenderState {
  public Vec3 renderOffset = Vec3.ZERO;
  
  public DyeColor color;
  
  public float peekAmount;
  
  public float yHeadRot;
  
  public float yBodyRot;
  
  public Direction attachFace = Direction.DOWN;
}
