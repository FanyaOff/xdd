package net.minecraft.world.attribute.modifier;

import com.mojang.serialization.Codec;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.LerpFunction;

public enum BooleanModifier implements AttributeModifier<Boolean, Boolean> {
  AND, NAND, OR, NOR, XOR, XNOR;
  
  public Boolean apply(Boolean subject, Boolean argument) {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
      
      case 2:
      
      case 3:
      
      case 4:
      
      case 5:
        break;
    } 
    return 




      
      (argument == subject);
  }
  
  public Codec<Boolean> argumentCodec(EnvironmentAttribute<Boolean> type) {
    return (Codec<Boolean>)Codec.BOOL;
  }
  
  public LerpFunction<Boolean> argumentKeyframeLerp(EnvironmentAttribute<Boolean> type) {
    return LerpFunction.ofConstant();
  }
}
