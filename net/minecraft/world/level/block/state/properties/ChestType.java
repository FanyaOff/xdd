package net.minecraft.world.level.block.state.properties;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum ChestType implements StringRepresentable {
  SINGLE("single"),
  LEFT("left"),
  RIGHT("right");
  
  public static final Codec<ChestType> CODEC = StringRepresentable.fromEnum(ChestType::values);
  
  private final String name;
  
  ChestType(String name) {
    this.name = name;
  }
  
  public String getSerializedName() {
    return this.name;
  }
  
  public ChestType getOpposite() {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
      
      case 2:
        break;
    } 
    return 

      
      LEFT;
  }
}
