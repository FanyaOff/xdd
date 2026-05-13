package net.minecraft.client.renderer.state.gui.pip;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.ScreenArea;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public interface PictureInPictureRenderState extends ScreenArea {
  public static final Matrix3x2fc IDENTITY_POSE = new Matrix3x2f();
  
  int x0();
  
  int x1();
  
  int y0();
  
  int y1();
  
  float scale();
  
  default Matrix3x2fc pose() {
    return IDENTITY_POSE;
  }
  
  ScreenRectangle scissorArea();
  
  static ScreenRectangle getBounds(int x0, int y0, int x1, int y1, ScreenRectangle scissorArea) {
    ScreenRectangle bounds = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
    return (scissorArea != null) ? scissorArea.intersection(bounds) : bounds;
  }
}
