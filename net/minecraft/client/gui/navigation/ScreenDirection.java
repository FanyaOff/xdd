package net.minecraft.client.gui.navigation;

import it.unimi.dsi.fastutil.ints.IntComparator;

public enum ScreenDirection {
  UP, DOWN, LEFT, RIGHT;
  
  ScreenDirection() {
    this.coordinateValueComparator = ((k1, k2) -> (k1 == k2) ? 0 : (isBefore(k1, k2) ? -1 : 1));
  }
  
  private final IntComparator coordinateValueComparator;
  
  public ScreenAxis getAxis() {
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
      
      ScreenAxis.HORIZONTAL;
  }
  
  public ScreenDirection getOpposite() {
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
  
  public boolean isPositive() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      case 2:
      
      case 1:
      case 3:
        break;
    } 
    return 
      
      true;
  }
  
  public boolean isAfter(int a, int b) {
    if (isPositive())
      return (a > b); 
    return (b > a);
  }
  
  public boolean isBefore(int a, int b) {
    if (isPositive())
      return (a < b); 
    return (b < a);
  }
  
  public IntComparator coordinateValueComparator() {
    return this.coordinateValueComparator;
  }
}
