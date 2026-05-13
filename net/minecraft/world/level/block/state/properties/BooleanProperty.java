package net.minecraft.world.level.block.state.properties;

import java.util.List;
import java.util.Optional;

public final class BooleanProperty extends Property<Boolean> {
  private static final List<Boolean> VALUES = List.of(Boolean.valueOf(true), Boolean.valueOf(false));
  
  private static final int TRUE_INDEX = 0;
  
  private static final int FALSE_INDEX = 1;
  
  private BooleanProperty(String name) {
    super(name, Boolean.class);
  }
  
  public List<Boolean> getPossibleValues() {
    return VALUES;
  }
  
  public static BooleanProperty create(String name) {
    return new BooleanProperty(name);
  }
  
  public Optional<Boolean> getValue(String name) {
    switch (name) {
      case "true":
      
      case "false":
      
      default:
        break;
    } 
    return 

      
      Optional.empty();
  }
  
  public String getName(Boolean value) {
    return value.toString();
  }
  
  public int getInternalIndex(Boolean value) {
    return value ? 0 : 1;
  }
}
