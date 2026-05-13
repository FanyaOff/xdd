package net.minecraft.core;

import com.google.common.base.MoreObjects;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.stream.IntStream;
import javax.annotation.concurrent.Immutable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Vector3i;

@Immutable
public class Vec3i implements Comparable<Vec3i> {
  public static final Codec<Vec3i> CODEC = Codec.INT_STREAM.comapFlatMap(input -> 
      Util.fixedSize(input, 3).map(ints -> new Vec3i(ints[0], ints[1], ints[2])), pos -> 
      IntStream.of(pos.getX(), pos.getY(), pos.getZ()));
  
  public static final StreamCodec<ByteBuf, Vec3i> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Vec3i::getX, ByteBufCodecs.VAR_INT, Vec3i::getY, ByteBufCodecs.VAR_INT, Vec3i::getZ, Vec3i::new);
  
  public static Codec<Vec3i> offsetCodec(int maxOffsetPerAxis) {
    return CODEC.validate(value -> {
          if (Math.abs(value.getX()) < maxOffsetPerAxis && Math.abs(value.getY()) < maxOffsetPerAxis && Math.abs(value.getZ()) < maxOffsetPerAxis)
            return DataResult.success(value); 
          return DataResult.error(() -> "Position out of range, expected at most " + maxOffsetPerAxis + ": " + String.valueOf(value));
        });
  }
  
  public static final Vec3i ZERO = new Vec3i(0, 0, 0);
  
  private int x;
  
  private int y;
  
  private int z;
  
  public Vec3i(int x, int y, int z) {
    this.x = x;
    this.y = y;
    this.z = z;
  }
  
  public boolean equals(Object o) {
    Vec3i vec3i;
    if (this == o)
      return true; 
    if (o instanceof Vec3i) {
      vec3i = (Vec3i)o;
    } else {
      return false;
    } 
    return (getX() == vec3i.getX() && getY() == vec3i.getY() && getZ() == vec3i.getZ());
  }
  
  public int hashCode() {
    return (getY() + getZ() * 31) * 31 + getX();
  }
  
  public int compareTo(Vec3i pos) {
    if (getY() == pos.getY()) {
      if (getZ() == pos.getZ())
        return getX() - pos.getX(); 
      return getZ() - pos.getZ();
    } 
    return getY() - pos.getY();
  }
  
  public int getX() {
    return this.x;
  }
  
  public int getY() {
    return this.y;
  }
  
  public int getZ() {
    return this.z;
  }
  
  protected Vec3i setX(int x) {
    this.x = x;
    return this;
  }
  
  protected Vec3i setY(int y) {
    this.y = y;
    return this;
  }
  
  protected Vec3i setZ(int z) {
    this.z = z;
    return this;
  }
  
  public Vec3i offset(int x, int y, int z) {
    if (x == 0 && y == 0 && z == 0)
      return this; 
    return new Vec3i(getX() + x, getY() + y, getZ() + z);
  }
  
  public Vec3i offset(Vec3i vec) {
    return offset(vec.getX(), vec.getY(), vec.getZ());
  }
  
  public Vec3i subtract(Vec3i vec) {
    return offset(-vec.getX(), -vec.getY(), -vec.getZ());
  }
  
  public Vec3i multiply(int scale) {
    if (scale == 1)
      return this; 
    if (scale == 0)
      return ZERO; 
    return new Vec3i(getX() * scale, getY() * scale, getZ() * scale);
  }
  
  public Vec3i multiply(int xScale, int yScale, int zScale) {
    return new Vec3i(getX() * xScale, getY() * yScale, getZ() * zScale);
  }
  
  public Vec3i above() {
    return above(1);
  }
  
  public Vec3i above(int steps) {
    return relative(Direction.UP, steps);
  }
  
  public Vec3i below() {
    return below(1);
  }
  
  public Vec3i below(int steps) {
    return relative(Direction.DOWN, steps);
  }
  
  public Vec3i north() {
    return north(1);
  }
  
  public Vec3i north(int steps) {
    return relative(Direction.NORTH, steps);
  }
  
  public Vec3i south() {
    return south(1);
  }
  
  public Vec3i south(int steps) {
    return relative(Direction.SOUTH, steps);
  }
  
  public Vec3i west() {
    return west(1);
  }
  
  public Vec3i west(int steps) {
    return relative(Direction.WEST, steps);
  }
  
  public Vec3i east() {
    return east(1);
  }
  
  public Vec3i east(int steps) {
    return relative(Direction.EAST, steps);
  }
  
  public Vec3i relative(Direction direction) {
    return relative(direction, 1);
  }
  
  public Vec3i relative(Direction direction, int steps) {
    if (steps == 0)
      return this; 
    return new Vec3i(getX() + direction.getStepX() * steps, getY() + direction.getStepY() * steps, getZ() + direction.getStepZ() * steps);
  }
  
  public Vec3i relative(Direction.Axis axis, int steps) {
    if (steps == 0)
      return this; 
    int xStep = (axis == Direction.Axis.X) ? steps : 0;
    int yStep = (axis == Direction.Axis.Y) ? steps : 0;
    int zStep = (axis == Direction.Axis.Z) ? steps : 0;
    return new Vec3i(getX() + xStep, getY() + yStep, getZ() + zStep);
  }
  
  public Vec3i cross(Vec3i upVector) {
    return new Vec3i(getY() * upVector.getZ() - getZ() * upVector.getY(), getZ() * upVector.getX() - getX() * upVector.getZ(), getX() * upVector.getY() - getY() * upVector.getX());
  }
  
  public boolean closerThan(Vec3i pos, double distance) {
    return (distSqr(pos) < Mth.square(distance));
  }
  
  public boolean closerToCenterThan(Position pos, double distance) {
    return (distToCenterSqr(pos) < Mth.square(distance));
  }
  
  public double distSqr(Vec3i pos) {
    return distToLowCornerSqr((double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
  }
  
  public double distToCenterSqr(Position pos) {
    return distToCenterSqr(pos.x(), pos.y(), pos.z());
  }
  
  public double distToCenterSqr(double x, double y, double z) {
    double dx = (double)getX() + 0.5D - x;
    double dy = (double)getY() + 0.5D - y;
    double dz = (double)getZ() + 0.5D - z;
    return dx * dx + dy * dy + dz * dz;
  }
  
  public double distToLowCornerSqr(double x, double y, double z) {
    double dx = (double)getX() - x;
    double dy = (double)getY() - y;
    double dz = (double)getZ() - z;
    return dx * dx + dy * dy + dz * dz;
  }
  
  public int distManhattan(Vec3i pos) {
    float xd = (float)Math.abs(pos.getX() - getX());
    float yd = (float)Math.abs(pos.getY() - getY());
    float zd = (float)Math.abs(pos.getZ() - getZ());
    return (int)(xd + yd + zd);
  }
  
  public int distChessboard(Vec3i pos) {
    int xd = Math.abs(getX() - pos.getX());
    int yd = Math.abs(getY() - pos.getY());
    int zd = Math.abs(getZ() - pos.getZ());
    return Math.max(Math.max(xd, yd), zd);
  }
  
  public int get(Direction.Axis axis) {
    return axis.choose(this.x, this.y, this.z);
  }
  
  public Vector3i toMutable() {
    return new Vector3i(this.x, this.y, this.z);
  }
  
  public String toString() {
    return MoreObjects.toStringHelper(this)
      .add("x", getX())
      .add("y", getY())
      .add("z", getZ())
      .toString();
  }
  
  public String toShortString() {
    return "" + getX() + ", " + getX() + ", " + getY();
  }
}
