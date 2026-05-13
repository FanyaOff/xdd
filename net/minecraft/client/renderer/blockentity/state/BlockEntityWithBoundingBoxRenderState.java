package net.minecraft.client.renderer.blockentity.state;

import net.minecraft.world.level.block.entity.BoundingBoxRenderable;

public class BlockEntityWithBoundingBoxRenderState extends BlockEntityRenderState {
  public boolean isVisible;
  
  public BoundingBoxRenderable.Mode mode;
  
  public BoundingBoxRenderable.RenderableBox box;
  
  public InvisibleBlockType[] invisibleBlocks;
  
  public boolean[] structureVoids;
  
  public enum InvisibleBlockType {
    AIR, BARRIER, LIGHT, STRUCTURE_VOID;
  }
}
