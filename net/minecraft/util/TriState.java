package net.minecraft.util;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import java.util.function.Function;

public enum TriState implements StringRepresentable {
  TRUE("true"),
  FALSE("false"),
  DEFAULT("default");
  
  public static final Codec<TriState> CODEC = Codec.either((Codec)Codec.BOOL, 
      
      StringRepresentable.fromEnum(TriState::values))
    .xmap(either -> 
      either.map(TriState::from, Function.identity()), triState -> {
        switch (triState.ordinal()) {
          default:
            throw new MatchException(null, null);
          case 2:
          
          case 0:
          
          case 1:
            break;
        } 
        return 

          
          Either.left(Boolean.valueOf(false));
      });
  
  private final String name;
  
  TriState(String name) {
    this.name = name;
  }
  
  public static TriState from(boolean value) {
    return value ? TRUE : FALSE;
  }
  
  public boolean toBoolean(boolean defaultValue) {
    switch (ordinal()) {
      case 0:
      
      case 1:
      
      default:
        break;
    } 
    return 

      
      defaultValue;
  }
  
  public String getSerializedName() {
    return this.name;
  }
}
