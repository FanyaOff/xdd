package net.minecraft.core;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Iterators;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public enum Direction implements StringRepresentable {
  DOWN(0, 1, -1, "down", AxisDirection.NEGATIVE, Axis.Y, new Vec3i(0, -1, 0)),
  UP(1, 0, -1, "up", AxisDirection.POSITIVE, Axis.Y, new Vec3i(0, 1, 0)),
  NORTH(2, 3, 2, "north", AxisDirection.NEGATIVE, Axis.Z, new Vec3i(0, 0, -1)),
  SOUTH(3, 2, 0, "south", AxisDirection.POSITIVE, Axis.Z, new Vec3i(0, 0, 1)),
  WEST(4, 5, 1, "west", AxisDirection.NEGATIVE, Axis.X, new Vec3i(-1, 0, 0)),
  EAST(5, 4, 3, "east", AxisDirection.POSITIVE, Axis.X, new Vec3i(1, 0, 0));
  
  public static final StringRepresentable.EnumCodec<Direction> CODEC = StringRepresentable.fromEnum(Direction::values);
  
  public static final Codec<Direction> VERTICAL_CODEC = CODEC.validate(Direction::verifyVertical);
  
  public static final IntFunction<Direction> BY_ID = ByIdMap.continuous(Direction::get3DDataValue, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
  
  public static final StreamCodec<ByteBuf, Direction> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Direction::get3DDataValue);
  
  @Deprecated
  public static final Codec<Direction> LEGACY_ID_CODEC = Codec.BYTE.xmap(Direction::from3DDataValue, d -> (byte)d.get3DDataValue());
  
  @Deprecated
  public static final Codec<Direction> LEGACY_ID_CODEC_2D = Codec.BYTE.xmap(Direction::from2DDataValue, d -> (byte)d.get2DDataValue());
  
  private static final ImmutableList<Axis> YXZ_AXIS_ORDER = ImmutableList.of(Axis.Y, Axis.X, Axis.Z);
  
  private static final ImmutableList<Axis> YZX_AXIS_ORDER = ImmutableList.of(Axis.Y, Axis.Z, Axis.X);
  
  private static final Direction[] VALUES = values();
  
  private static final Direction[] BY_3D_DATA = (Direction[])Arrays.<Direction>stream(VALUES).sorted(Comparator.comparingInt(d -> d.data3d)).toArray(x$0 -> new Direction[x$0]);
  
  private static final Direction[] BY_2D_DATA = (Direction[])Arrays.<Direction>stream(VALUES).filter(d -> d.getAxis().isHorizontal()).sorted(Comparator.comparingInt(d -> d.data2d)).toArray(x$0 -> new Direction[x$0]);
  
  private final int data3d;
  
  private final int oppositeIndex;
  
  private final int data2d;
  
  private final String name;
  
  private final Axis axis;
  
  private final AxisDirection axisDirection;
  
  private final Vec3i normal;
  
  private final Vec3 normalVec3;
  
  private final Vector3fc normalVec3f;
  
  Direction(int data3d, int oppositeIndex, int data2d, String name, AxisDirection axisDirection, Axis axis, Vec3i normal) {
    this.data3d = data3d;
    this.data2d = data2d;
    this.oppositeIndex = oppositeIndex;
    this.name = name;
    this.axis = axis;
    this.axisDirection = axisDirection;
    this.normal = normal;
    this.normalVec3 = Vec3.atLowerCornerOf(normal);
    this.normalVec3f = new Vector3f((float)normal.getX(), (float)normal.getY(), (float)normal.getZ());
  }
  
  public static Direction[] orderedByNearest(Entity entity) {
    float pitch = entity.getViewXRot(1.0F) * 0.017453292F;
    float yaw = -entity.getViewYRot(1.0F) * 0.017453292F;
    float pitchSin = Mth.sin((double)pitch);
    float pitchCos = Mth.cos((double)pitch);
    float yawSin = Mth.sin((double)yaw);
    float yawCos = Mth.cos((double)yaw);
    boolean xPos = (yawSin > 0.0F);
    boolean yPos = (pitchSin < 0.0F);
    boolean zPos = (yawCos > 0.0F);
    float xYaw = xPos ? yawSin : -yawSin;
    float yMag = yPos ? -pitchSin : pitchSin;
    float zYaw = zPos ? yawCos : -yawCos;
    float xMag = xYaw * pitchCos;
    float zMag = zYaw * pitchCos;
    Direction axisX = xPos ? EAST : WEST;
    Direction axisY = yPos ? UP : DOWN;
    Direction axisZ = zPos ? SOUTH : NORTH;
    if (xYaw > zYaw) {
      if (yMag > xMag)
        return makeDirectionArray(axisY, axisX, axisZ); 
      if (zMag > yMag)
        return makeDirectionArray(axisX, axisZ, axisY); 
      return makeDirectionArray(axisX, axisY, axisZ);
    } 
    if (yMag > zMag)
      return makeDirectionArray(axisY, axisZ, axisX); 
    if (xMag > yMag)
      return makeDirectionArray(axisZ, axisX, axisY); 
    return makeDirectionArray(axisZ, axisY, axisX);
  }
  
  private static Direction[] makeDirectionArray(Direction axis1, Direction axis2, Direction axis3) {
    return new Direction[] { axis1, axis2, axis3, axis3.getOpposite(), axis2.getOpposite(), axis1.getOpposite() };
  }
  
  public static Direction rotate(Matrix4fc matrix, Direction facing) {
    Vector3f vec = matrix.transformDirection(facing.normalVec3f, new Vector3f());
    return getApproximateNearest(vec.x(), vec.y(), vec.z());
  }
  
  public static Collection<Direction> allShuffled(RandomSource random) {
    return Util.shuffledCopy(values(), random);
  }
  
  public static Stream<Direction> stream() {
    return Stream.of(VALUES);
  }
  
  public static float getYRot(Direction direction) {
    assert false : "Decompilation failed at line #145 -> offsets [0, 72]";
    assert false : "Decompilation failed at line #146 -> offsets [36]";
    assert false : "Decompilation failed at line #147 -> offsets [41]";
    assert false : "Decompilation failed at line #148 -> offsets [45]";
    assert false : "Decompilation failed at line #149 -> offsets [50]";
    assert false : "Decompilation failed at line #150 -> offsets [55]";
  }
  
  public Quaternionf getRotation() {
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




      
      new Quaternionf().rotationXYZ(1.5707964F, 0.0F, -1.5707964F);
  }
  
  public int get3DDataValue() {
    return this.data3d;
  }
  
  public int get2DDataValue() {
    return this.data2d;
  }
  
  public AxisDirection getAxisDirection() {
    return this.axisDirection;
  }
  
  public static Direction getFacingAxis(Entity entity, Axis axis) {
    switch (axis.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
        return EAST.isFacingAngle(entity.getViewYRot(1.0F)) ? EAST : WEST;
      case 2:
        return SOUTH.isFacingAngle(entity.getViewYRot(1.0F)) ? SOUTH : NORTH;
      case 1:
        if (entity.getViewXRot(1.0F) < 0.0F)
          return UP; 
        break;
    } 
    return DOWN;
  }
  
  public Direction getOpposite() {
    return from3DDataValue(this.oppositeIndex);
  }
  
  public Direction getClockWise(Axis axis) {
    switch (axis.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
        return (this == WEST || this == EAST) ? this : getClockWiseX();
      case 1:
        return (this == UP || this == DOWN) ? this : getClockWise();
      case 2:
        if (this == NORTH || this == SOUTH)
          return this; 
        break;
    } 
    return getClockWiseZ();
  }
  
  public Direction getCounterClockWise(Axis axis) {
    switch (axis.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
        return (this == WEST || this == EAST) ? this : getCounterClockWiseX();
      case 1:
        return (this == UP || this == DOWN) ? this : getCounterClockWise();
      case 2:
        if (this == NORTH || this == SOUTH)
          return this; 
        break;
    } 
    return getCounterClockWiseZ();
  }
  
  public Direction getClockWise() {
    assert false : "Decompilation failed at line #207 -> offsets [0, 77]";
    assert false : "Decompilation failed at line #208 -> offsets [36]";
    assert false : "Decompilation failed at line #209 -> offsets [42]";
    assert false : "Decompilation failed at line #210 -> offsets [48]";
    assert false : "Decompilation failed at line #211 -> offsets [54]";
    assert false : "Decompilation failed at line #212 -> offsets [60]";
  }
  
  private Direction getClockWiseX() {
    assert false : "Decompilation failed at line #217 -> offsets [0, 77]";
    assert false : "Decompilation failed at line #218 -> offsets [36]";
    assert false : "Decompilation failed at line #219 -> offsets [42]";
    assert false : "Decompilation failed at line #220 -> offsets [48]";
    assert false : "Decompilation failed at line #221 -> offsets [54]";
    assert false : "Decompilation failed at line #222 -> offsets [60]";
  }
  
  private Direction getCounterClockWiseX() {
    assert false : "Decompilation failed at line #227 -> offsets [0, 77]";
    assert false : "Decompilation failed at line #228 -> offsets [36]";
    assert false : "Decompilation failed at line #229 -> offsets [42]";
    assert false : "Decompilation failed at line #230 -> offsets [48]";
    assert false : "Decompilation failed at line #231 -> offsets [54]";
    assert false : "Decompilation failed at line #232 -> offsets [60]";
  }
  
  private Direction getClockWiseZ() {
    assert false : "Decompilation failed at line #237 -> offsets [0, 85]";
    assert false : "Decompilation failed at line #238 -> offsets [44]";
    assert false : "Decompilation failed at line #239 -> offsets [50]";
    assert false : "Decompilation failed at line #240 -> offsets [56]";
    assert false : "Decompilation failed at line #241 -> offsets [62]";
    assert false : "Decompilation failed at line #242 -> offsets [68]";
  }
  
  private Direction getCounterClockWiseZ() {
    assert false : "Decompilation failed at line #247 -> offsets [0, 85]";
    assert false : "Decompilation failed at line #248 -> offsets [44]";
    assert false : "Decompilation failed at line #249 -> offsets [50]";
    assert false : "Decompilation failed at line #250 -> offsets [56]";
    assert false : "Decompilation failed at line #251 -> offsets [62]";
    assert false : "Decompilation failed at line #252 -> offsets [68]";
  }
  
  public Direction getCounterClockWise() {
    assert false : "Decompilation failed at line #257 -> offsets [0, 77]";
    assert false : "Decompilation failed at line #258 -> offsets [36]";
    assert false : "Decompilation failed at line #259 -> offsets [42]";
    assert false : "Decompilation failed at line #260 -> offsets [48]";
    assert false : "Decompilation failed at line #261 -> offsets [54]";
    assert false : "Decompilation failed at line #262 -> offsets [60]";
  }
  
  public int getStepX() {
    return this.normal.getX();
  }
  
  public int getStepY() {
    return this.normal.getY();
  }
  
  public int getStepZ() {
    return this.normal.getZ();
  }
  
  public Vector3f step() {
    return new Vector3f(this.normalVec3f);
  }
  
  public String getName() {
    return this.name;
  }
  
  public Axis getAxis() {
    return this.axis;
  }
  
  public static Direction byName(String name) {
    return CODEC.byName(name);
  }
  
  public static Direction from3DDataValue(int data) {
    return BY_3D_DATA[Mth.abs(data % BY_3D_DATA.length)];
  }
  
  public static Direction from2DDataValue(int data) {
    return BY_2D_DATA[Mth.abs(data % BY_2D_DATA.length)];
  }
  
  public static Direction fromYRot(double yRot) {
    return from2DDataValue(Mth.floor(yRot / 90.0D + 0.5D) & 0x3);
  }
  
  public static Direction fromAxisAndDirection(Axis axis, AxisDirection direction) {
    switch (axis.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
        return (direction == AxisDirection.POSITIVE) ? EAST : WEST;
      case 1:
        return (direction == AxisDirection.POSITIVE) ? UP : DOWN;
      case 2:
        if (direction == AxisDirection.POSITIVE)
          return SOUTH; 
        break;
    } 
    return NORTH;
  }
  
  public float toYRot() {
    return (float)((this.data2d & 0x3) * 90);
  }
  
  public static Direction getRandom(RandomSource random) {
    return Util.<Direction>getRandom(VALUES, random);
  }
  
  public static Direction getApproximateNearest(double dx, double dy, double dz) {
    return getApproximateNearest((float)dx, (float)dy, (float)dz);
  }
  
  public static Direction getApproximateNearest(float dx, float dy, float dz) {
    Direction result = NORTH;
    float highestDot = Float.MIN_VALUE;
    for (Direction direction : VALUES) {
      float dot = dx * (float)direction.normal.getX() + dy * (float)direction.normal.getY() + dz * (float)direction.normal.getZ();
      if (dot > highestDot) {
        highestDot = dot;
        result = direction;
      } 
    } 
    return result;
  }
  
  public static Direction getApproximateNearest(Vec3 vec) {
    return getApproximateNearest(vec.x, vec.y, vec.z);
  }
  
  @Contract("_,_,_,!null->!null;_,_,_,_->_")
  public static Direction getNearest(int x, int y, int z, Direction orElse) {
    int absX = Math.abs(x);
    int absY = Math.abs(y);
    int absZ = Math.abs(z);
    if (absX > absZ && absX > absY)
      return (x < 0) ? WEST : EAST; 
    if (absZ > absX && absZ > absY)
      return (z < 0) ? NORTH : SOUTH; 
    if (absY > absX && absY > absZ)
      return (y < 0) ? DOWN : UP; 
    return orElse;
  }
  
  @Contract("_,!null->!null;_,_->_")
  public static Direction getNearest(Vec3i vec, Direction orElse) {
    return getNearest(vec.getX(), vec.getY(), vec.getZ(), orElse);
  }
  
  public String toString() {
    return this.name;
  }
  
  public String getSerializedName() {
    return this.name;
  }
  
  private static DataResult<Direction> verifyVertical(Direction v) {
    return v.getAxis().isVertical() ? DataResult.success(v) : DataResult.error(() -> "Expected a vertical direction");
  }
  
  public static Direction get(AxisDirection axisDirection, Axis axis) {
    for (Direction direction : VALUES) {
      if (direction.getAxisDirection() == axisDirection && direction.getAxis() == axis)
        return direction; 
    } 
    throw new IllegalArgumentException("No such direction: " + String.valueOf(axisDirection) + " " + String.valueOf(axis));
  }
  
  public static ImmutableList<Axis> axisStepOrder(Vec3 movement) {
    if (Math.abs(movement.x) < Math.abs(movement.z))
      return YZX_AXIS_ORDER; 
    return YXZ_AXIS_ORDER;
  }
  
  public enum Axis implements Predicate<Direction>, StringRepresentable {
    X("x") {
      public int choose(int x, int y, int z) {
        return x;
      }
      
      public boolean choose(boolean x, boolean y, boolean z) {
        return x;
      }
      
      public double choose(double x, double y, double z) {
        return x;
      }
      
      public Direction getPositive() {
        return Direction.EAST;
      }
      
      public Direction getNegative() {
        return Direction.WEST;
      }
    },
    Y("y") {
      public int choose(int x, int y, int z) {
        return y;
      }
      
      public double choose(double x, double y, double z) {
        return y;
      }
      
      public boolean choose(boolean x, boolean y, boolean z) {
        return y;
      }
      
      public Direction getPositive() {
        return Direction.UP;
      }
      
      public Direction getNegative() {
        return Direction.DOWN;
      }
    },
    Z("z") {
      public int choose(int x, int y, int z) {
        return z;
      }
      
      public double choose(double x, double y, double z) {
        return z;
      }
      
      public boolean choose(boolean x, boolean y, boolean z) {
        return z;
      }
      
      public Direction getPositive() {
        return Direction.SOUTH;
      }
      
      public Direction getNegative() {
        return Direction.NORTH;
      }
    };
    
    public static final Axis[] VALUES = values();
    
    public static final StringRepresentable.EnumCodec<Axis> CODEC = StringRepresentable.fromEnum(Axis::values);
    
    private final String name;
    
    Axis(String name) {
      this.name = name;
    }
    
    public static Axis byName(String name) {
      return CODEC.byName(name);
    }
    
    public String getName() {
      return this.name;
    }
    
    public boolean isVertical() {
      return (this == Y);
    }
    
    public boolean isHorizontal() {
      return (this == X || this == Z);
    }
    
    public Direction[] getDirections() {
      return new Direction[] { getPositive(), getNegative() };
    }
    
    public String toString() {
      return this.name;
    }
    
    public static Axis getRandom(RandomSource random) {
      return Util.<Axis>getRandom(VALUES, random);
    }
    
    public boolean test(Direction input) {
      return (input != null && input.getAxis() == this);
    }
    
    public Direction.Plane getPlane() {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        case 2:
        
        case 1:
          break;
      } 
      return 
        
        Direction.Plane.VERTICAL;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public abstract Direction getPositive();
    
    public abstract Direction getNegative();
    
    public abstract int choose(int param1Int1, int param1Int2, int param1Int3);
    
    public abstract double choose(double param1Double1, double param1Double2, double param1Double3);
    
    public abstract boolean choose(boolean param1Boolean1, boolean param1Boolean2, boolean param1Boolean3);
  }
  
  public enum AxisDirection {
    POSITIVE(1, "Towards positive"),
    NEGATIVE(-1, "Towards negative");
    
    private final int step;
    
    private final String name;
    
    AxisDirection(int step, String name) {
      this.step = step;
      this.name = name;
    }
    
    public int getStep() {
      return this.step;
    }
    
    public String getName() {
      return this.name;
    }
    
    public String toString() {
      return this.name;
    }
    
    public AxisDirection opposite() {
      return (this == POSITIVE) ? NEGATIVE : POSITIVE;
    }
  }
  
  public Vec3i getUnitVec3i() {
    return this.normal;
  }
  
  public Vec3 getUnitVec3() {
    return this.normalVec3;
  }
  
  public Vector3fc getUnitVec3f() {
    return this.normalVec3f;
  }
  
  public boolean isFacingAngle(float yAngle) {
    float radians = yAngle * 0.017453292F;
    float dx = -Mth.sin((double)radians);
    float dz = Mth.cos((double)radians);
    return ((float)this.normal.getX() * dx + (float)this.normal.getZ() * dz > 0.0F);
  }
  
  public enum Plane implements Predicate<Direction>, Iterable<Direction> {
    HORIZONTAL(new Direction[] { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST }, new Direction.Axis[] { Direction.Axis.X, Direction.Axis.Z }),
    VERTICAL(new Direction[] { Direction.UP, Direction.DOWN }, new Direction.Axis[] { Direction.Axis.Y });
    
    private final Direction[] faces;
    
    private final Direction.Axis[] axis;
    
    Plane(Direction[] faces, Direction.Axis[] axis) {
      this.faces = faces;
      this.axis = axis;
    }
    
    public Direction getRandomDirection(RandomSource random) {
      return Util.<Direction>getRandom(this.faces, random);
    }
    
    public Direction.Axis getRandomAxis(RandomSource random) {
      return Util.<Direction.Axis>getRandom(this.axis, random);
    }
    
    public boolean test(Direction input) {
      return (input != null && input.getAxis().getPlane() == this);
    }
    
    public Iterator<Direction> iterator() {
      return (Iterator<Direction>)Iterators.forArray(this.faces);
    }
    
    public Stream<Direction> stream() {
      return Arrays.stream(this.faces);
    }
    
    public List<Direction> shuffledCopy(RandomSource random) {
      return Util.shuffledCopy(this.faces, random);
    }
    
    public int length() {
      return this.faces.length;
    }
  }
}
