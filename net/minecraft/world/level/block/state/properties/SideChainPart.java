package net.minecraft.world.level.block.state.properties;

import net.minecraft.util.StringRepresentable;

public enum SideChainPart implements StringRepresentable {
  UNCONNECTED("unconnected"),
  RIGHT("right"),
  CENTER("center"),
  LEFT("left");
  
  private final String name;
  
  SideChainPart(String name) {
    this.name = name;
  }
  
  public String toString() {
    return getSerializedName();
  }
  
  public String getSerializedName() {
    return this.name;
  }
  
  public boolean isConnected() {
    return (this != UNCONNECTED);
  }
  
  public boolean isConnectionTowards(SideChainPart endPart) {
    return (this == CENTER || this == endPart);
  }
  
  public boolean isChainEnd() {
    return (this != CENTER);
  }
  
  public SideChainPart whenConnectedToTheRight() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      case 3:
      
      case 1:
      case 2:
        break;
    } 
    return 
      
      CENTER;
  }
  
  public SideChainPart whenConnectedToTheLeft() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      case 1:
      
      case 2:
      case 3:
        break;
    } 
    return 
      
      CENTER;
  }
  
  public SideChainPart whenDisconnectedFromTheRight() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      case 3:
      
      case 1:
      case 2:
        break;
    } 
    return 
      
      RIGHT;
  }
  
  public SideChainPart whenDisconnectedFromTheLeft() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      case 1:
      
      case 2:
      case 3:
        break;
    } 
    return 
      
      LEFT;
  }
}
