package net.minecraft.world.level.block.state.properties;

import net.minecraft.util.StringRepresentable;

public enum RedstoneSide implements StringRepresentable {
  UP("up"),
  SIDE("side"),
  NONE("none");
  
  private final String name;
  
  RedstoneSide(String name) {
    this.name = name;
  }
  
  public String toString() {
    return getSerializedName();
  }
  
  public String getSerializedName() {
    return this.name;
  }
  
  public boolean isConnected() {
    return (this != NONE);
  }
}
