package net.minecraft.world.level.levelgen.structure.placement;

import com.mojang.serialization.Codec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

public enum RandomSpreadType implements StringRepresentable {
  LINEAR("linear"),
  TRIANGULAR("triangular");
  
  public static final Codec<RandomSpreadType> CODEC = StringRepresentable.fromEnum(RandomSpreadType::values);
  
  private final String id;
  
  RandomSpreadType(String id) {
    this.id = id;
  }
  
  public String getSerializedName() {
    return this.id;
  }
  
  public int evaluate(RandomSource random, int limit) {
    switch (ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    return (
      
      random.nextInt(limit) + random.nextInt(limit)) / 2;
  }
}
