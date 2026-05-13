package net.minecraft.world.phys.shapes;

import com.mojang.math.OctahedralGroup;
import net.minecraft.core.AxisCycle;
import net.minecraft.core.Direction;
import org.joml.Vector3i;

public abstract class DiscreteVoxelShape {
  private static final Direction.Axis[] AXIS_VALUES = Direction.Axis.values();
  
  protected final int xSize;
  
  protected final int ySize;
  
  protected final int zSize;
  
  protected DiscreteVoxelShape(int xSize, int ySize, int zSize) {
    if (xSize < 0 || ySize < 0 || zSize < 0)
      throw new IllegalArgumentException("Need all positive sizes: x: " + xSize + ", y: " + ySize + ", z: " + zSize); 
    this.xSize = xSize;
    this.ySize = ySize;
    this.zSize = zSize;
  }
  
  public DiscreteVoxelShape rotate(OctahedralGroup rotation) {
    if (rotation == OctahedralGroup.IDENTITY)
      return this; 
    Vector3i v = rotation.rotate(new Vector3i(this.xSize, this.ySize, this.zSize));
    int shiftX = fixupCoordinate(v, 0);
    int shiftY = fixupCoordinate(v, 1);
    int shiftZ = fixupCoordinate(v, 2);
    DiscreteVoxelShape newShape = new BitSetDiscreteVoxelShape(v.x, v.y, v.z);
    for (int x = 0; x < this.xSize; x++) {
      for (int y = 0; y < this.ySize; y++) {
        for (int z = 0; z < this.zSize; z++) {
          if (isFull(x, y, z)) {
            Vector3i newPos = rotation.rotate(v.set(x, y, z));
            int newX = shiftX + newPos.x;
            int newY = shiftY + newPos.y;
            int newZ = shiftZ + newPos.z;
            newShape.fill(newX, newY, newZ);
          } 
        } 
      } 
    } 
    return newShape;
  }
  
  private static int fixupCoordinate(Vector3i v, int index) {
    int value = v.get(index);
    if (value < 0) {
      v.setComponent(index, -value);
      return -value - 1;
    } 
    return 0;
  }
  
  public boolean isFullWide(AxisCycle transform, int x, int y, int z) {
    return isFullWide(
        transform.cycle(x, y, z, Direction.Axis.X), 
        transform.cycle(x, y, z, Direction.Axis.Y), 
        transform.cycle(x, y, z, Direction.Axis.Z));
  }
  
  public boolean isFullWide(int x, int y, int z) {
    if (x < 0 || y < 0 || z < 0)
      return false; 
    if (x >= this.xSize || y >= this.ySize || z >= this.zSize)
      return false; 
    return isFull(x, y, z);
  }
  
  public boolean isFull(AxisCycle transform, int x, int y, int z) {
    return isFull(
        transform.cycle(x, y, z, Direction.Axis.X), 
        transform.cycle(x, y, z, Direction.Axis.Y), 
        transform.cycle(x, y, z, Direction.Axis.Z));
  }
  
  public abstract boolean isFull(int paramInt1, int paramInt2, int paramInt3);
  
  public abstract void fill(int paramInt1, int paramInt2, int paramInt3);
  
  public boolean isEmpty() {
    for (Direction.Axis axis : AXIS_VALUES) {
      if (firstFull(axis) >= lastFull(axis))
        return true; 
    } 
    return false;
  }
  
  public abstract int firstFull(Direction.Axis paramAxis);
  
  public abstract int lastFull(Direction.Axis paramAxis);
  
  public int firstFull(Direction.Axis aAxis, int b, int c) {
    int aSize = getSize(aAxis);
    if (b < 0 || c < 0)
      return aSize; 
    Direction.Axis bAxis = AxisCycle.FORWARD.cycle(aAxis);
    Direction.Axis cAxis = AxisCycle.BACKWARD.cycle(aAxis);
    if (b >= getSize(bAxis) || c >= getSize(cAxis))
      return aSize; 
    AxisCycle transform = AxisCycle.between(Direction.Axis.X, aAxis);
    for (int a = 0; a < aSize; a++) {
      if (isFull(transform, a, b, c))
        return a; 
    } 
    return aSize;
  }
  
  public int lastFull(Direction.Axis aAxis, int b, int c) {
    if (b < 0 || c < 0)
      return 0; 
    Direction.Axis bAxis = AxisCycle.FORWARD.cycle(aAxis);
    Direction.Axis cAxis = AxisCycle.BACKWARD.cycle(aAxis);
    if (b >= getSize(bAxis) || c >= getSize(cAxis))
      return 0; 
    int aSize = getSize(aAxis);
    AxisCycle transform = AxisCycle.between(Direction.Axis.X, aAxis);
    for (int a = aSize - 1; a >= 0; a--) {
      if (isFull(transform, a, b, c))
        return a + 1; 
    } 
    return 0;
  }
  
  public int getSize(Direction.Axis axis) {
    return axis.choose(this.xSize, this.ySize, this.zSize);
  }
  
  public int getXSize() {
    return getSize(Direction.Axis.X);
  }
  
  public int getYSize() {
    return getSize(Direction.Axis.Y);
  }
  
  public int getZSize() {
    return getSize(Direction.Axis.Z);
  }
  
  public void forAllEdges(IntLineConsumer consumer, boolean mergeNeighbors) {
    forAllAxisEdges(consumer, AxisCycle.NONE, mergeNeighbors);
    forAllAxisEdges(consumer, AxisCycle.FORWARD, mergeNeighbors);
    forAllAxisEdges(consumer, AxisCycle.BACKWARD, mergeNeighbors);
  }
  
  private void forAllAxisEdges(IntLineConsumer consumer, AxisCycle transform, boolean mergeNeighbors) {
    AxisCycle inverse = transform.inverse();
    int aSize = getSize(inverse.cycle(Direction.Axis.X));
    int bSize = getSize(inverse.cycle(Direction.Axis.Y));
    int cSize = getSize(inverse.cycle(Direction.Axis.Z));
    for (int a = 0; a <= aSize; a++) {
      for (int b = 0; b <= bSize; b++) {
        int lastStart = -1;
        for (int c = 0; c <= cSize; c++) {
          int fullSectors = 0;
          int oddSectors = 0;
          for (int da = 0; da <= 1; da++) {
            for (int db = 0; db <= 1; db++) {
              if (isFullWide(inverse, a + da - 1, b + db - 1, c)) {
                fullSectors++;
                oddSectors ^= da ^ db;
              } 
            } 
          } 
          if (fullSectors == 1 || fullSectors == 3 || (fullSectors == 2 && (oddSectors & 0x1) == 0)) {
            if (mergeNeighbors) {
              if (lastStart == -1)
                lastStart = c; 
            } else {
              consumer.consume(
                  inverse.cycle(a, b, c, Direction.Axis.X), 
                  inverse.cycle(a, b, c, Direction.Axis.Y), 
                  inverse.cycle(a, b, c, Direction.Axis.Z), 
                  inverse.cycle(a, b, c + 1, Direction.Axis.X), 
                  inverse.cycle(a, b, c + 1, Direction.Axis.Y), 
                  inverse.cycle(a, b, c + 1, Direction.Axis.Z));
            } 
          } else if (lastStart != -1) {
            consumer.consume(
                inverse.cycle(a, b, lastStart, Direction.Axis.X), 
                inverse.cycle(a, b, lastStart, Direction.Axis.Y), 
                inverse.cycle(a, b, lastStart, Direction.Axis.Z), 
                inverse.cycle(a, b, c, Direction.Axis.X), 
                inverse.cycle(a, b, c, Direction.Axis.Y), 
                inverse.cycle(a, b, c, Direction.Axis.Z));
            lastStart = -1;
          } 
        } 
      } 
    } 
  }
  
  public void forAllBoxes(IntLineConsumer consumer, boolean mergeNeighbors) {
    BitSetDiscreteVoxelShape.forAllBoxes(this, consumer, mergeNeighbors);
  }
  
  public void forAllFaces(IntFaceConsumer consumer) {
    forAllAxisFaces(consumer, AxisCycle.NONE);
    forAllAxisFaces(consumer, AxisCycle.FORWARD);
    forAllAxisFaces(consumer, AxisCycle.BACKWARD);
  }
  
  private void forAllAxisFaces(IntFaceConsumer consumer, AxisCycle transform) {
    AxisCycle inverse = transform.inverse();
    Direction.Axis cAxis = inverse.cycle(Direction.Axis.Z);
    int aSize = getSize(inverse.cycle(Direction.Axis.X));
    int bSize = getSize(inverse.cycle(Direction.Axis.Y));
    int cSize = getSize(cAxis);
    Direction negative = Direction.fromAxisAndDirection(cAxis, Direction.AxisDirection.NEGATIVE);
    Direction positive = Direction.fromAxisAndDirection(cAxis, Direction.AxisDirection.POSITIVE);
    for (int a = 0; a < aSize; a++) {
      for (int b = 0; b < bSize; b++) {
        boolean lastFull = false;
        for (int c = 0; c <= cSize; c++) {
          boolean full = (c != cSize && isFull(inverse, a, b, c));
          if (!lastFull && full)
            consumer.consume(negative, 
                
                inverse.cycle(a, b, c, Direction.Axis.X), 
                inverse.cycle(a, b, c, Direction.Axis.Y), 
                inverse.cycle(a, b, c, Direction.Axis.Z)); 
          if (lastFull && !full)
            consumer.consume(positive, 
                
                inverse.cycle(a, b, c - 1, Direction.Axis.X), 
                inverse.cycle(a, b, c - 1, Direction.Axis.Y), 
                inverse.cycle(a, b, c - 1, Direction.Axis.Z)); 
          lastFull = full;
        } 
      } 
    } 
  }
  
  public static interface IntLineConsumer {
    void consume(int param1Int1, int param1Int2, int param1Int3, int param1Int4, int param1Int5, int param1Int6);
  }
  
  public static interface IntFaceConsumer {
    void consume(Direction param1Direction, int param1Int1, int param1Int2, int param1Int3);
  }
}
