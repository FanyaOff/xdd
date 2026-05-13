package com.mojang.blaze3d.vertex;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

public class QuadInstance {
  private int color0 = -1;
  
  private int color1 = -1;
  
  private int color2 = -1;
  
  private int color3 = -1;
  
  private int lightCoords0 = 15728880;
  
  private int lightCoords1 = 15728880;
  
  private int lightCoords2 = 15728880;
  
  private int lightCoords3 = 15728880;
  
  private int overlayCoords = OverlayTexture.NO_OVERLAY;
  
  public int getColor(int vertex) {
    assert false : "Decompilation failed at line #20 -> offsets [0, 68]";
    assert false : "Decompilation failed at line #21 -> offsets [32]";
    assert false : "Decompilation failed at line #22 -> offsets [39]";
    assert false : "Decompilation failed at line #23 -> offsets [46]";
    assert false : "Decompilation failed at line #24 -> offsets [53]";
    assert false : "Decompilation failed at line #25 -> offsets [60]";
  }
  
  public int getLightCoords(int vertex) {
    assert false : "Decompilation failed at line #30 -> offsets [0, 68]";
    assert false : "Decompilation failed at line #31 -> offsets [32]";
    assert false : "Decompilation failed at line #32 -> offsets [39]";
    assert false : "Decompilation failed at line #33 -> offsets [46]";
    assert false : "Decompilation failed at line #34 -> offsets [53]";
    assert false : "Decompilation failed at line #35 -> offsets [60]";
  }
  
  public int getLightCoordsWithEmission(int vertex, int lightEmission) {
    return LightCoordsUtil.lightCoordsWithEmission(getLightCoords(vertex), lightEmission);
  }
  
  public int overlayCoords() {
    return this.overlayCoords;
  }
  
  public void setColor(int vertex, int color) {
    switch (vertex) {
      case 0:
        this.color0 = color;
        break;
      case 1:
        this.color1 = color;
        break;
      case 2:
        this.color2 = color;
        break;
      case 3:
        this.color3 = color;
        break;
      default:
        throw new IndexOutOfBoundsException();
    } 
  }
  
  public void setLightCoords(int vertex, int lightCoords) {
    switch (vertex) {
      case 0:
        this.lightCoords0 = lightCoords;
        break;
      case 1:
        this.lightCoords1 = lightCoords;
        break;
      case 2:
        this.lightCoords2 = lightCoords;
        break;
      case 3:
        this.lightCoords3 = lightCoords;
        break;
      default:
        throw new IndexOutOfBoundsException();
    } 
  }
  
  public void setColor(int color) {
    this.color0 = color;
    this.color1 = color;
    this.color2 = color;
    this.color3 = color;
  }
  
  public void setLightCoords(int lightCoords) {
    this.lightCoords0 = lightCoords;
    this.lightCoords1 = lightCoords;
    this.lightCoords2 = lightCoords;
    this.lightCoords3 = lightCoords;
  }
  
  public void setOverlayCoords(int overlayCoords) {
    this.overlayCoords = overlayCoords;
  }
  
  public void multiplyColor(int color) {
    this.color0 = ARGB.multiply(this.color0, color);
    this.color1 = ARGB.multiply(this.color1, color);
    this.color2 = ARGB.multiply(this.color2, color);
    this.color3 = ARGB.multiply(this.color3, color);
  }
  
  public void scaleColor(float scale) {
    this.color0 = ARGB.scaleRGB(this.color0, scale);
    this.color1 = ARGB.scaleRGB(this.color1, scale);
    this.color2 = ARGB.scaleRGB(this.color2, scale);
    this.color3 = ARGB.scaleRGB(this.color3, scale);
  }
}
