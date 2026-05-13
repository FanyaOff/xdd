package com.mojang.blaze3d;

public enum PrimitiveTopology {
  LINES(2, 2, false),
  DEBUG_LINES(2, 2, false),
  DEBUG_LINE_STRIP(2, 1, true),
  POINTS(1, 1, false),
  TRIANGLES(3, 3, false),
  TRIANGLE_STRIP(3, 1, true),
  TRIANGLE_FAN(3, 1, true),
  QUADS(4, 4, false);
  
  public final int primitiveLength;
  
  public final int primitiveStride;
  
  public final boolean connectedPrimitives;
  
  PrimitiveTopology(int primitiveLength, int primitiveStride, boolean connectedPrimitives) {
    this.primitiveLength = primitiveLength;
    this.primitiveStride = primitiveStride;
    this.connectedPrimitives = connectedPrimitives;
  }
  
  public int indexCount(int vertexCount) {
    switch (ordinal()) {
      case 1:
      case 2:
      case 3:
      case 4:
      case 5:
      case 6:
      
      case 0:
      case 7:
      
      default:
        break;
    } 
    int indexCount = 0;
    return indexCount;
  }
}
