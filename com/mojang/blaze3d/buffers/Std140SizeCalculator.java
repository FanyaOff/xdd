package com.mojang.blaze3d.buffers;

import net.minecraft.util.Mth;

public class Std140SizeCalculator {
  private int size;
  
  public int get() {
    return this.size;
  }
  
  public Std140SizeCalculator align(int alignment) {
    this.size = Mth.roundToward(this.size, alignment);
    return this;
  }
  
  public Std140SizeCalculator putFloat() {
    align(4);
    this.size += 4;
    return this;
  }
  
  public Std140SizeCalculator putInt() {
    align(4);
    this.size += 4;
    return this;
  }
  
  public Std140SizeCalculator putVec2() {
    align(8);
    this.size += 8;
    return this;
  }
  
  public Std140SizeCalculator putIVec2() {
    align(8);
    this.size += 8;
    return this;
  }
  
  public Std140SizeCalculator putVec3() {
    align(16);
    this.size += 16;
    return this;
  }
  
  public Std140SizeCalculator putIVec3() {
    align(16);
    this.size += 16;
    return this;
  }
  
  public Std140SizeCalculator putVec4() {
    align(16);
    this.size += 16;
    return this;
  }
  
  public Std140SizeCalculator putIVec4() {
    align(16);
    this.size += 16;
    return this;
  }
  
  public Std140SizeCalculator putMat4f() {
    align(16);
    this.size += 64;
    return this;
  }
}
