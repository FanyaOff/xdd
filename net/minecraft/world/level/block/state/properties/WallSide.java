package net.minecraft.world.level.block.state.properties;

import net.minecraft.util.StringRepresentable;

public enum WallSide implements StringRepresentable {
  NONE("none"),
  LOW("low"),
  TALL("tall");
  
  private final String name;
  
  WallSide(String name) {
    this.name = name;
  }
  
  public String toString() {
    return getSerializedName();
  }
  
  public String getSerializedName() {
    return this.name;
  }
}
