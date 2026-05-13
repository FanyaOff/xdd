package net.minecraft.client.renderer.blockentity.state;

import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;

public class ShulkerBoxRenderState extends BlockEntityRenderState {
  public Direction direction = Direction.NORTH;
  
  public DyeColor color;
  
  public float progress;
}
