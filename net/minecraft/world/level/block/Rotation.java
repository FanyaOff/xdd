package net.minecraft.world.level.block;

import com.mojang.math.OctahedralGroup;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;

public enum Rotation implements StringRepresentable {
  NONE(0, "none", OctahedralGroup.IDENTITY),
  CLOCKWISE_90(1, "clockwise_90", OctahedralGroup.ROT_90_Y_NEG),
  CLOCKWISE_180(2, "180", OctahedralGroup.ROT_180_FACE_XZ),
  COUNTERCLOCKWISE_90(3, "counterclockwise_90", OctahedralGroup.ROT_90_Y_POS);
  
  public static final IntFunction<Rotation> BY_ID = ByIdMap.continuous(Rotation::getIndex, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
  
  public static final Codec<Rotation> CODEC = StringRepresentable.fromEnum(Rotation::values);
  
  public static final StreamCodec<ByteBuf, Rotation> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Rotation::getIndex);
  
  @Deprecated
  public static final Codec<Rotation> LEGACY_CODEC = ExtraCodecs.legacyEnum(Rotation::valueOf);
  
  private final int index;
  
  private final String id;
  
  private final OctahedralGroup rotation;
  
  Rotation(int index, String id, OctahedralGroup rotation) {
    this.index = index;
    this.id = id;
    this.rotation = rotation;
  }
  
  public Rotation getRotated(Rotation rot) {
    switch (rot.ordinal()) {
      case 2:
        switch (ordinal()) {
          default:
            throw new MatchException(null, null);
          case 0:
          
          case 1:
          
          case 2:
          
          case 3:
            break;
        } 
      case 3:
        switch (ordinal()) {
          default:
            throw new MatchException(null, null);
          case 0:
          
          case 1:
          
          case 2:
          
          case 3:
            break;
        } 
      case 1:
        switch (ordinal()) {
          default:
            throw new MatchException(null, null);
          case 0:
          
          case 1:
          
          case 2:
          
          case 3:
            break;
        } 
      default:
        break;
    } 
    return this;
  }
  
  public OctahedralGroup rotation() {
    return this.rotation;
  }
  
  public Direction rotate(Direction direction) {
    if (direction.getAxis() == Direction.Axis.Y)
      return direction; 
    switch (ordinal()) {
      case 2:
      
      case 3:
      
      case 1:
      
      default:
        break;
    } 
    return 


      
      direction;
  }
  
  public int rotate(int rotation, int steps) {
    switch (ordinal()) {
      case 2:
      
      case 3:
      
      case 1:
      
      default:
        break;
    } 
    return 


      
      rotation;
  }
  
  public static Rotation getRandom(RandomSource random) {
    return Util.<Rotation>getRandom(values(), random);
  }
  
  public static List<Rotation> getShuffled(RandomSource random) {
    return Util.shuffledCopy(values(), random);
  }
  
  public String getSerializedName() {
    return this.id;
  }
  
  private int getIndex() {
    return this.index;
  }
}
