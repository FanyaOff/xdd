package net.minecraft.client.renderer.state.gui;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public final class GuiItemRenderState implements ScreenArea {
  private final Matrix3x2f pose;
  
  private final TrackingItemStackRenderState itemStackRenderState;
  
  private final int x;
  
  private final int y;
  
  private final ScreenRectangle scissorArea;
  
  private final ScreenRectangle oversizedItemBounds;
  
  private final ScreenRectangle bounds;
  
  public GuiItemRenderState(Matrix3x2f pose, TrackingItemStackRenderState itemStackRenderState, int x, int y, ScreenRectangle scissorArea) {
    this.pose = pose;
    this.itemStackRenderState = itemStackRenderState;
    this.x = x;
    this.y = y;
    this.scissorArea = scissorArea;
    this.oversizedItemBounds = itemStackRenderState().isOversizedInGui() ? calculateOversizedItemBounds() : null;
    this.bounds = calculateBounds((this.oversizedItemBounds != null) ? this.oversizedItemBounds : new ScreenRectangle(this.x, this.y, 16, 16));
  }
  
  private ScreenRectangle calculateOversizedItemBounds() {
    AABB aabb = this.itemStackRenderState.getModelBoundingBox();
    int actualXSize = Mth.ceil(aabb.getXsize() * 16.0D);
    int actualYSize = Mth.ceil(aabb.getYsize() * 16.0D);
    if (actualXSize > 16 || actualYSize > 16) {
      float xOffset = (float)(aabb.minX * 16.0D);
      float yOffset = (float)(aabb.maxY * 16.0D);
      int flooredXOffset = Mth.floor(xOffset);
      int flooredYOffset = Mth.floor(yOffset);
      int actualX = this.x + flooredXOffset + 8;
      int actualY = this.y - flooredYOffset + 8;
      return new ScreenRectangle(actualX, actualY, actualXSize, actualYSize);
    } 
    return null;
  }
  
  private ScreenRectangle calculateBounds(ScreenRectangle itemBounds) {
    ScreenRectangle bounds = itemBounds.transformMaxBounds((Matrix3x2fc)this.pose);
    return (this.scissorArea != null) ? this.scissorArea.intersection(bounds) : bounds;
  }
  
  public Matrix3x2f pose() {
    return this.pose;
  }
  
  public TrackingItemStackRenderState itemStackRenderState() {
    return this.itemStackRenderState;
  }
  
  public int x() {
    return this.x;
  }
  
  public int y() {
    return this.y;
  }
  
  public ScreenRectangle scissorArea() {
    return this.scissorArea;
  }
  
  public ScreenRectangle oversizedItemBounds() {
    return this.oversizedItemBounds;
  }
  
  public ScreenRectangle bounds() {
    return this.bounds;
  }
}
