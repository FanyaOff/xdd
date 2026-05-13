package net.minecraft.world.phys;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class AABB {
  private static final double EPSILON = 1.0E-7D;
  
  public final double minX;
  
  public final double minY;
  
  public final double minZ;
  
  public final double maxX;
  
  public final double maxY;
  
  public final double maxZ;
  
  public AABB(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    this.minX = Math.min(minX, maxX);
    this.minY = Math.min(minY, maxY);
    this.minZ = Math.min(minZ, maxZ);
    this.maxX = Math.max(minX, maxX);
    this.maxY = Math.max(minY, maxY);
    this.maxZ = Math.max(minZ, maxZ);
  }
  
  public AABB(BlockPos pos) {
    this((double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + 1), (double)(pos.getY() + 1), (double)(pos.getZ() + 1));
  }
  
  public AABB(Vec3 begin, Vec3 end) {
    this(begin.x, begin.y, begin.z, end.x, end.y, end.z);
  }
  
  public static AABB of(BoundingBox box) {
    return new AABB((double)box.minX(), (double)box.minY(), (double)box.minZ(), (double)(box.maxX() + 1), (double)(box.maxY() + 1), (double)(box.maxZ() + 1));
  }
  
  public static AABB unitCubeFromLowerCorner(Vec3 pos) {
    return new AABB(pos.x, pos.y, pos.z, pos.x + 1.0D, pos.y + 1.0D, pos.z + 1.0D);
  }
  
  public static AABB encapsulatingFullBlocks(BlockPos pos0, BlockPos pos1) {
    return new AABB((double)Math.min(pos0.getX(), pos1.getX()), (double)Math.min(pos0.getY(), pos1.getY()), (double)Math.min(pos0.getZ(), pos1.getZ()), (double)(Math.max(pos0.getX(), pos1.getX()) + 1), (double)(Math.max(pos0.getY(), pos1.getY()) + 1), (double)(Math.max(pos0.getZ(), pos1.getZ()) + 1));
  }
  
  public AABB setMinX(double minX) {
    return new AABB(minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ);
  }
  
  public AABB setMinY(double minY) {
    return new AABB(this.minX, minY, this.minZ, this.maxX, this.maxY, this.maxZ);
  }
  
  public AABB setMinZ(double minZ) {
    return new AABB(this.minX, this.minY, minZ, this.maxX, this.maxY, this.maxZ);
  }
  
  public AABB setMaxX(double maxX) {
    return new AABB(this.minX, this.minY, this.minZ, maxX, this.maxY, this.maxZ);
  }
  
  public AABB setMaxY(double maxY) {
    return new AABB(this.minX, this.minY, this.minZ, this.maxX, maxY, this.maxZ);
  }
  
  public AABB setMaxZ(double maxZ) {
    return new AABB(this.minX, this.minY, this.minZ, this.maxX, this.maxY, maxZ);
  }
  
  public double min(Direction.Axis axis) {
    return axis.choose(this.minX, this.minY, this.minZ);
  }
  
  public double max(Direction.Axis axis) {
    return axis.choose(this.maxX, this.maxY, this.maxZ);
  }
  
  public boolean equals(Object o) {
    AABB aabb;
    if (this == o)
      return true; 
    if (o instanceof AABB) {
      aabb = (AABB)o;
    } else {
      return false;
    } 
    if (Double.compare(aabb.minX, this.minX) != 0)
      return false; 
    if (Double.compare(aabb.minY, this.minY) != 0)
      return false; 
    if (Double.compare(aabb.minZ, this.minZ) != 0)
      return false; 
    if (Double.compare(aabb.maxX, this.maxX) != 0)
      return false; 
    if (Double.compare(aabb.maxY, this.maxY) != 0)
      return false; 
    return (Double.compare(aabb.maxZ, this.maxZ) == 0);
  }
  
  public int hashCode() {
    long temp = Double.doubleToLongBits(this.minX);
    int result = (int)(temp ^ temp >>> 32L);
    temp = Double.doubleToLongBits(this.minY);
    result = 31 * result + (int)(temp ^ temp >>> 32L);
    temp = Double.doubleToLongBits(this.minZ);
    result = 31 * result + (int)(temp ^ temp >>> 32L);
    temp = Double.doubleToLongBits(this.maxX);
    result = 31 * result + (int)(temp ^ temp >>> 32L);
    temp = Double.doubleToLongBits(this.maxY);
    result = 31 * result + (int)(temp ^ temp >>> 32L);
    temp = Double.doubleToLongBits(this.maxZ);
    result = 31 * result + (int)(temp ^ temp >>> 32L);
    return result;
  }
  
  public AABB contract(double xa, double ya, double za) {
    double minX = this.minX;
    double minY = this.minY;
    double minZ = this.minZ;
    double maxX = this.maxX;
    double maxY = this.maxY;
    double maxZ = this.maxZ;
    if (xa < 0.0D) {
      minX -= xa;
    } else if (xa > 0.0D) {
      maxX -= xa;
    } 
    if (ya < 0.0D) {
      minY -= ya;
    } else if (ya > 0.0D) {
      maxY -= ya;
    } 
    if (za < 0.0D) {
      minZ -= za;
    } else if (za > 0.0D) {
      maxZ -= za;
    } 
    return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
  }
  
  public AABB expandTowards(Vec3 delta) {
    return expandTowards(delta.x, delta.y, delta.z);
  }
  
  public AABB expandTowards(double xa, double ya, double za) {
    double minX = this.minX;
    double minY = this.minY;
    double minZ = this.minZ;
    double maxX = this.maxX;
    double maxY = this.maxY;
    double maxZ = this.maxZ;
    if (xa < 0.0D) {
      minX += xa;
    } else if (xa > 0.0D) {
      maxX += xa;
    } 
    if (ya < 0.0D) {
      minY += ya;
    } else if (ya > 0.0D) {
      maxY += ya;
    } 
    if (za < 0.0D) {
      minZ += za;
    } else if (za > 0.0D) {
      maxZ += za;
    } 
    return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
  }
  
  public AABB inflate(double xAdd, double yAdd, double zAdd) {
    double minX = this.minX - xAdd;
    double minY = this.minY - yAdd;
    double minZ = this.minZ - zAdd;
    double maxX = this.maxX + xAdd;
    double maxY = this.maxY + yAdd;
    double maxZ = this.maxZ + zAdd;
    return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
  }
  
  public AABB inflate(double amountToAddInAllDirections) {
    return inflate(amountToAddInAllDirections, amountToAddInAllDirections, amountToAddInAllDirections);
  }
  
  public AABB intersect(AABB other) {
    double minX = Math.max(this.minX, other.minX);
    double minY = Math.max(this.minY, other.minY);
    double minZ = Math.max(this.minZ, other.minZ);
    double maxX = Math.min(this.maxX, other.maxX);
    double maxY = Math.min(this.maxY, other.maxY);
    double maxZ = Math.min(this.maxZ, other.maxZ);
    return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
  }
  
  public AABB minmax(AABB other) {
    double minX = Math.min(this.minX, other.minX);
    double minY = Math.min(this.minY, other.minY);
    double minZ = Math.min(this.minZ, other.minZ);
    double maxX = Math.max(this.maxX, other.maxX);
    double maxY = Math.max(this.maxY, other.maxY);
    double maxZ = Math.max(this.maxZ, other.maxZ);
    return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
  }
  
  public AABB move(double xa, double ya, double za) {
    return new AABB(this.minX + xa, this.minY + ya, this.minZ + za, this.maxX + xa, this.maxY + ya, this.maxZ + za);
  }
  
  public AABB move(BlockPos pos) {
    return new AABB(this.minX + (double)pos.getX(), this.minY + (double)pos.getY(), this.minZ + (double)pos.getZ(), this.maxX + (double)pos.getX(), this.maxY + (double)pos.getY(), this.maxZ + (double)pos.getZ());
  }
  
  public AABB move(Vec3 pos) {
    return move(pos.x, pos.y, pos.z);
  }
  
  public AABB move(Vector3f pos) {
    return move((double)pos.x, (double)pos.y, (double)pos.z);
  }
  
  public boolean intersects(AABB aabb) {
    return intersects(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ);
  }
  
  public boolean intersects(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    return (this.minX < maxX && this.maxX > minX && this.minY < maxY && this.maxY > minY && this.minZ < maxZ && this.maxZ > minZ);
  }
  
  public boolean intersects(Vec3 min, Vec3 max) {
    return intersects(Math.min(min.x, max.x), Math.min(min.y, max.y), Math.min(min.z, max.z), Math.max(min.x, max.x), Math.max(min.y, max.y), Math.max(min.z, max.z));
  }
  
  public boolean intersects(BlockPos pos) {
    return intersects((double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + 1), (double)(pos.getY() + 1), (double)(pos.getZ() + 1));
  }
  
  public boolean contains(Vec3 vec) {
    return contains(vec.x, vec.y, vec.z);
  }
  
  public boolean contains(double x, double y, double z) {
    return (x >= this.minX && x < this.maxX && y >= this.minY && y < this.maxY && z >= this.minZ && z < this.maxZ);
  }
  
  public double getSize() {
    double xs = getXsize();
    double ys = getYsize();
    double zs = getZsize();
    return (xs + ys + zs) / 3.0D;
  }
  
  public double getXsize() {
    return this.maxX - this.minX;
  }
  
  public double getYsize() {
    return this.maxY - this.minY;
  }
  
  public double getZsize() {
    return this.maxZ - this.minZ;
  }
  
  public AABB deflate(double xSubstract, double ySubtract, double zSubtract) {
    return inflate(-xSubstract, -ySubtract, -zSubtract);
  }
  
  public AABB deflate(double amount) {
    return inflate(-amount);
  }
  
  public Optional<Vec3> clip(Vec3 from, Vec3 to) {
    return clip(this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ, from, to);
  }
  
  public static Optional<Vec3> clip(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, Vec3 from, Vec3 to) {
    double[] scaleReference = { 1.0D };
    double dx = to.x - from.x;
    double dy = to.y - from.y;
    double dz = to.z - from.z;
    Direction direction = getDirection(minX, minY, minZ, maxX, maxY, maxZ, from, scaleReference, null, dx, dy, dz);
    if (direction == null)
      return Optional.empty(); 
    double scale = scaleReference[0];
    return Optional.of(from.add(scale * dx, scale * dy, scale * dz));
  }
  
  public static BlockHitResult clip(Iterable<AABB> aabBs, Vec3 from, Vec3 to, BlockPos pos) {
    double[] scaleReference = { 1.0D };
    Direction direction = null;
    double dx = to.x - from.x;
    double dy = to.y - from.y;
    double dz = to.z - from.z;
    for (AABB aabb : aabBs)
      direction = getDirection(aabb.move(pos), from, scaleReference, direction, dx, dy, dz); 
    if (direction == null)
      return null; 
    double scale = scaleReference[0];
    return new BlockHitResult(from.add(scale * dx, scale * dy, scale * dz), direction, pos, false);
  }
  
  private static Direction getDirection(AABB aabb, Vec3 from, double[] scaleReference, Direction direction, double dx, double dy, double dz) {
    return getDirection(aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY, aabb.maxZ, from, scaleReference, direction, dx, dy, dz);
  }
  
  private static Direction getDirection(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, Vec3 from, double[] scaleReference, Direction direction, double dx, double dy, double dz) {
    if (dx > 1.0E-7D) {
      direction = clipPoint(scaleReference, direction, dx, dy, dz, minX, minY, maxY, minZ, maxZ, Direction.WEST, from.x, from.y, from.z);
    } else if (dx < -1.0E-7D) {
      direction = clipPoint(scaleReference, direction, dx, dy, dz, maxX, minY, maxY, minZ, maxZ, Direction.EAST, from.x, from.y, from.z);
    } 
    if (dy > 1.0E-7D) {
      direction = clipPoint(scaleReference, direction, dy, dz, dx, minY, minZ, maxZ, minX, maxX, Direction.DOWN, from.y, from.z, from.x);
    } else if (dy < -1.0E-7D) {
      direction = clipPoint(scaleReference, direction, dy, dz, dx, maxY, minZ, maxZ, minX, maxX, Direction.UP, from.y, from.z, from.x);
    } 
    if (dz > 1.0E-7D) {
      direction = clipPoint(scaleReference, direction, dz, dx, dy, minZ, minX, maxX, minY, maxY, Direction.NORTH, from.z, from.x, from.y);
    } else if (dz < -1.0E-7D) {
      direction = clipPoint(scaleReference, direction, dz, dx, dy, maxZ, minX, maxX, minY, maxY, Direction.SOUTH, from.z, from.x, from.y);
    } 
    return direction;
  }
  
  private static Direction clipPoint(double[] scaleReference, Direction direction, double da, double db, double dc, double point, double minB, double maxB, double minC, double maxC, Direction newDirection, double fromA, double fromB, double fromC) {
    double s = (point - fromA) / da;
    double pb = fromB + s * db;
    double pc = fromC + s * dc;
    if (0.0D < s && s < scaleReference[0] && minB - 1.0E-7D < pb && pb < maxB + 1.0E-7D && minC - 1.0E-7D < pc && pc < maxC + 1.0E-7D) {
      scaleReference[0] = s;
      return newDirection;
    } 
    return direction;
  }
  
  public boolean collidedAlongVector(Vec3 vector, List<AABB> aabbs) {
    Vec3 from = getCenter();
    Vec3 to = from.add(vector);
    for (AABB shapePart : aabbs) {
      AABB inflated = shapePart.inflate(
          getXsize() * 0.5D - 1.0E-7D, 
          getYsize() * 0.5D - 1.0E-7D, 
          getZsize() * 0.5D - 1.0E-7D);
      if (inflated.contains(to) || inflated.contains(from))
        return true; 
      if (inflated.clip(from, to).isPresent())
        return true; 
    } 
    return false;
  }
  
  public double distanceToSqr(Vec3 point) {
    double dx = Math.max(Math.max(this.minX - point.x, point.x - this.maxX), 0.0D);
    double dy = Math.max(Math.max(this.minY - point.y, point.y - this.maxY), 0.0D);
    double dz = Math.max(Math.max(this.minZ - point.z, point.z - this.maxZ), 0.0D);
    return Mth.lengthSquared(dx, dy, dz);
  }
  
  public double distanceToSqr(AABB boundingBox) {
    double dx = Math.max(Math.max(this.minX - boundingBox.maxX, boundingBox.minX - this.maxX), 0.0D);
    double dy = Math.max(Math.max(this.minY - boundingBox.maxY, boundingBox.minY - this.maxY), 0.0D);
    double dz = Math.max(Math.max(this.minZ - boundingBox.maxZ, boundingBox.minZ - this.maxZ), 0.0D);
    return Mth.lengthSquared(dx, dy, dz);
  }
  
  public String toString() {
    return "AABB[" + this.minX + ", " + this.minY + ", " + this.minZ + "] -> [" + this.maxX + ", " + this.maxY + ", " + this.maxZ + "]";
  }
  
  public boolean hasNaN() {
    return (Double.isNaN(this.minX) || Double.isNaN(this.minY) || Double.isNaN(this.minZ) || Double.isNaN(this.maxX) || Double.isNaN(this.maxY) || Double.isNaN(this.maxZ));
  }
  
  public Vec3 getCenter() {
    return new Vec3(Mth.lerp(0.5D, this.minX, this.maxX), Mth.lerp(0.5D, this.minY, this.maxY), Mth.lerp(0.5D, this.minZ, this.maxZ));
  }
  
  public Vec3 getBottomCenter() {
    return new Vec3(Mth.lerp(0.5D, this.minX, this.maxX), this.minY, Mth.lerp(0.5D, this.minZ, this.maxZ));
  }
  
  public Vec3 getMinPosition() {
    return new Vec3(this.minX, this.minY, this.minZ);
  }
  
  public Vec3 getMaxPosition() {
    return new Vec3(this.maxX, this.maxY, this.maxZ);
  }
  
  public static AABB ofSize(Vec3 center, double sizeX, double sizeY, double sizeZ) {
    return new AABB(center.x - sizeX / 2.0D, center.y - sizeY / 2.0D, center.z - sizeZ / 2.0D, center.x + sizeX / 2.0D, center.y + sizeY / 2.0D, center.z + sizeZ / 2.0D);
  }
  
  public static class Builder {
    private float minX = Float.POSITIVE_INFINITY;
    
    private float minY = Float.POSITIVE_INFINITY;
    
    private float minZ = Float.POSITIVE_INFINITY;
    
    private float maxX = Float.NEGATIVE_INFINITY;
    
    private float maxY = Float.NEGATIVE_INFINITY;
    
    private float maxZ = Float.NEGATIVE_INFINITY;
    
    private boolean defined;
    
    public void include(Vector3fc v) {
      this.minX = Math.min(this.minX, v.x());
      this.minY = Math.min(this.minY, v.y());
      this.minZ = Math.min(this.minZ, v.z());
      this.maxX = Math.max(this.maxX, v.x());
      this.maxY = Math.max(this.maxY, v.y());
      this.maxZ = Math.max(this.maxZ, v.z());
      this.defined = true;
    }
    
    public boolean isDefined() {
      return this.defined;
    }
    
    public AABB build() {
      if (!this.defined)
        throw new IllegalStateException("Cannot build an undefined AABB. Include at least one point."); 
      return new AABB((double)this.minX, (double)this.minY, (double)this.minZ, (double)this.maxX, (double)this.maxY, (double)this.maxZ);
    }
  }
}
