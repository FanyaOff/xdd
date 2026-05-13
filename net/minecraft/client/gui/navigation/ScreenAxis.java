package net.minecraft.client.gui.navigation;

public enum ScreenAxis {
  HORIZONTAL, VERTICAL;
  
  public ScreenAxis orthogonal() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    return 
      
      HORIZONTAL;
  }
  
  public ScreenDirection getPositive() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    return 
      
      ScreenDirection.DOWN;
  }
  
  public ScreenDirection getNegative() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    return 
      
      ScreenDirection.UP;
  }
  
  public ScreenDirection getDirection(boolean positive) {
    return positive ? getPositive() : getNegative();
  }
}
