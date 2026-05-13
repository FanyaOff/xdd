package net.minecraft.world.phys.shapes;

import com.google.common.collect.Lists;
import com.google.common.math.DoubleMath;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.AxisCycle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableObject;

public abstract class VoxelShape {
  protected final DiscreteVoxelShape shape;
  
  private VoxelShape[] faces;
  
  protected VoxelShape(DiscreteVoxelShape shape) {
    this.shape = shape;
  }
  
  public double min(Direction.Axis axis) {
    int i = this.shape.firstFull(axis);
    if (i >= this.shape.getSize(axis))
      return Double.POSITIVE_INFINITY; 
    return get(axis, i);
  }
  
  public double max(Direction.Axis axis) {
    int i = this.shape.lastFull(axis);
    if (i <= 0)
      return Double.NEGATIVE_INFINITY; 
    return get(axis, i);
  }
  
  public AABB bounds() {
    if (isEmpty())
      throw (UnsupportedOperationException)Util.pauseInIde(new UnsupportedOperationException("No bounds for empty shape.")); 
    return new AABB(min(Direction.Axis.X), min(Direction.Axis.Y), min(Direction.Axis.Z), max(Direction.Axis.X), max(Direction.Axis.Y), max(Direction.Axis.Z));
  }
  
  public VoxelShape singleEncompassing() {
    if (isEmpty())
      return Shapes.empty(); 
    return Shapes.box(min(Direction.Axis.X), min(Direction.Axis.Y), min(Direction.Axis.Z), max(Direction.Axis.X), max(Direction.Axis.Y), max(Direction.Axis.Z));
  }
  
  protected double get(Direction.Axis axis, int i) {
    return getCoords(axis).getDouble(i);
  }
  
  public boolean isEmpty() {
    return this.shape.isEmpty();
  }
  
  public VoxelShape move(Vec3 delta) {
    return move(delta.x, delta.y, delta.z);
  }
  
  public VoxelShape move(Vec3i delta) {
    return move((double)delta.getX(), (double)delta.getY(), (double)delta.getZ());
  }
  
  public VoxelShape move(double dx, double dy, double dz) {
    if (isEmpty())
      return Shapes.empty(); 
    return new ArrayVoxelShape(this.shape, new OffsetDoubleList(
          
          getCoords(Direction.Axis.X), dx), new OffsetDoubleList(
          getCoords(Direction.Axis.Y), dy), new OffsetDoubleList(
          getCoords(Direction.Axis.Z), dz));
  }
  
  public VoxelShape optimize() {
    VoxelShape[] result = { Shapes.empty() };
    forAllBoxes((x1, y1, z1, x2, y2, z2) -> 
        result[0] = Shapes.joinUnoptimized(result[0], Shapes.box(x1, y1, z1, x2, y2, z2), BooleanOp.OR));
    return result[0];
  }
  
  public void forAllEdges(Shapes.DoubleLineConsumer consumer) {
    this.shape.forAllEdges((xi1, yi1, zi1, xi2, yi2, zi2) -> consumer.consume(get(Direction.Axis.X, xi1), get(Direction.Axis.Y, yi1), get(Direction.Axis.Z, zi1), get(Direction.Axis.X, xi2), get(Direction.Axis.Y, yi2), get(Direction.Axis.Z, zi2)), true);
  }
  
  public void forAllBoxes(Shapes.DoubleLineConsumer consumer) {
    DoubleList xCoords = getCoords(Direction.Axis.X);
    DoubleList yCoords = getCoords(Direction.Axis.Y);
    DoubleList zCoords = getCoords(Direction.Axis.Z);
    this.shape.forAllBoxes((xi1, yi1, zi1, xi2, yi2, zi2) -> consumer.consume(xCoords.getDouble(xi1), yCoords.getDouble(yi1), zCoords.getDouble(zi1), xCoords.getDouble(xi2), yCoords.getDouble(yi2), zCoords.getDouble(zi2)), true);
  }
  
  public List<AABB> toAabbs() {
    List<AABB> list = Lists.newArrayList();
    forAllBoxes((x1, y1, z1, x2, y2, z2) -> list.add(new AABB(x1, y1, z1, x2, y2, z2)));
    return list;
  }
  
  public double min(Direction.Axis aAxis, double b, double c) {
    Direction.Axis bAxis = AxisCycle.FORWARD.cycle(aAxis);
    Direction.Axis cAxis = AxisCycle.BACKWARD.cycle(aAxis);
    int bi = findIndex(bAxis, b);
    int ci = findIndex(cAxis, c);
    int i = this.shape.firstFull(aAxis, bi, ci);
    if (i >= this.shape.getSize(aAxis))
      return Double.POSITIVE_INFINITY; 
    return get(aAxis, i);
  }
  
  public double max(Direction.Axis aAxis, double b, double c) {
    Direction.Axis bAxis = AxisCycle.FORWARD.cycle(aAxis);
    Direction.Axis cAxis = AxisCycle.BACKWARD.cycle(aAxis);
    int bi = findIndex(bAxis, b);
    int ci = findIndex(cAxis, c);
    int i = this.shape.lastFull(aAxis, bi, ci);
    if (i <= 0)
      return Double.NEGATIVE_INFINITY; 
    return get(aAxis, i);
  }
  
  protected int findIndex(Direction.Axis axis, double coord) {
    return Mth.binarySearch(0, this.shape.getSize(axis) + 1, index -> (coord < get(axis, index))) - 1;
  }
  
  public BlockHitResult clip(Vec3 from, Vec3 to, BlockPos pos) {
    if (isEmpty())
      return null; 
    Vec3 diff = to.subtract(from);
    if (diff.lengthSqr() < 1.0E-7D)
      return null; 
    Vec3 testPoint = from.add(diff.scale(0.001D));
    if (this.shape.isFullWide(findIndex(Direction.Axis.X, testPoint.x - (double)pos.getX()), findIndex(Direction.Axis.Y, testPoint.y - (double)pos.getY()), findIndex(Direction.Axis.Z, testPoint.z - (double)pos.getZ())))
      return new BlockHitResult(testPoint, Direction.getApproximateNearest(diff.x, diff.y, diff.z).getOpposite(), pos, true); 
    return AABB.clip(toAabbs(), from, to, pos);
  }
  
  public Optional<Vec3> closestPointTo(Vec3 point) {
    if (isEmpty())
      return Optional.empty(); 
    MutableObject<Vec3> closest = new MutableObject<>();
    forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
          double x = Mth.clamp(point.x(), x1, x2);
          double y = Mth.clamp(point.y(), y1, y2);
          double z = Mth.clamp(point.z(), z1, z2);
          Vec3 currentClosest = closest.get();
          if (currentClosest == null || point.distanceToSqr(x, y, z) < point.distanceToSqr(currentClosest))
            closest.setValue(new Vec3(x, y, z)); 
        });
    return Optional.of(Objects.<Vec3>requireNonNull(closest.get()));
  }
  
  public VoxelShape getFaceShape(Direction direction) {
    if (isEmpty() || this == Shapes.block())
      return this; 
    if (this.faces != null) {
      VoxelShape voxelShape = this.faces[direction.ordinal()];
      if (voxelShape != null)
        return voxelShape; 
    } else {
      this.faces = new VoxelShape[6];
    } 
    VoxelShape face = calculateFace(direction);
    this.faces[direction.ordinal()] = face;
    return face;
  }
  
  private VoxelShape calculateFace(Direction direction) {
    Direction.Axis axis = direction.getAxis();
    if (isCubeLikeAlong(axis))
      return this; 
    Direction.AxisDirection sign = direction.getAxisDirection();
    int index = findIndex(axis, (sign == Direction.AxisDirection.POSITIVE) ? 0.9999999D : 1.0E-7D);
    SliceShape slice = new SliceShape(this, axis, index);
    if (slice.isEmpty())
      return Shapes.empty(); 
    if (slice.isCubeLike())
      return Shapes.block(); 
    return slice;
  }
  
  protected boolean isCubeLike() {
    for (Direction.Axis axis : Direction.Axis.VALUES) {
      if (!isCubeLikeAlong(axis))
        return false; 
    } 
    return true;
  }
  
  private boolean isCubeLikeAlong(Direction.Axis axis) {
    DoubleList coords = getCoords(axis);
    return (coords.size() == 2 && DoubleMath.fuzzyEquals(coords.getDouble(0), 0.0D, 1.0E-7D) && DoubleMath.fuzzyEquals(coords.getDouble(1), 1.0D, 1.0E-7D));
  }
  
  public double collide(Direction.Axis axis, AABB moving, double distance) {
    return collideX(AxisCycle.between(axis, Direction.Axis.X), moving, distance);
  }
  
  protected double collideX(AxisCycle transform, AABB moving, double distance) {
    if (isEmpty())
      return distance; 
    if (Math.abs(distance) < 1.0E-7D)
      return 0.0D; 
    AxisCycle inverse = transform.inverse();
    Direction.Axis aAxis = inverse.cycle(Direction.Axis.X);
    Direction.Axis bAxis = inverse.cycle(Direction.Axis.Y);
    Direction.Axis cAxis = inverse.cycle(Direction.Axis.Z);
    double maxA = moving.max(aAxis);
    double minA = moving.min(aAxis);
    int aMin = findIndex(aAxis, minA + 1.0E-7D);
    int aMax = findIndex(aAxis, maxA - 1.0E-7D);
    int bMin = Math.max(0, findIndex(bAxis, moving.min(bAxis) + 1.0E-7D));
    int bMax = Math.min(this.shape.getSize(bAxis), findIndex(bAxis, moving.max(bAxis) - 1.0E-7D) + 1);
    int cMin = Math.max(0, findIndex(cAxis, moving.min(cAxis) + 1.0E-7D));
    int cMax = Math.min(this.shape.getSize(cAxis), findIndex(cAxis, moving.max(cAxis) - 1.0E-7D) + 1);
    int aSize = this.shape.getSize(aAxis);
    if (distance > 0.0D) {
      for (int a = aMax + 1; a < aSize; a++) {
        for (int b = bMin; b < bMax; b++) {
          for (int c = cMin; c < cMax; c++) {
            if (this.shape.isFullWide(inverse, a, b, c)) {
              double newDistance = get(aAxis, a) - maxA;
              if (newDistance >= -1.0E-7D)
                distance = Math.min(distance, newDistance); 
              return distance;
            } 
          } 
        } 
      } 
    } else if (distance < 0.0D) {
      for (int a = aMin - 1; a >= 0; a--) {
        for (int b = bMin; b < bMax; b++) {
          for (int c = cMin; c < cMax; c++) {
            if (this.shape.isFullWide(inverse, a, b, c)) {
              double newDistance = get(aAxis, a + 1) - minA;
              if (newDistance <= 1.0E-7D)
                distance = Math.max(distance, newDistance); 
              return distance;
            } 
          } 
        } 
      } 
    } 
    return distance;
  }
  
  public boolean equals(Object obj) {
    return super.equals(obj);
  }
  
  public String toString() {
    return isEmpty() ? "EMPTY" : ("VoxelShape[" + String.valueOf(bounds()) + "]");
  }
  
  public abstract DoubleList getCoords(Direction.Axis paramAxis);
}
