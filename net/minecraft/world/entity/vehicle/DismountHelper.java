package net.minecraft.world.entity.vehicle;

import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DismountHelper {
  public static int[][] offsetsForDirection(Direction forward) {
    Direction right = forward.getClockWise();
    Direction left = right.getOpposite();
    Direction back = forward.getOpposite();
    return new int[][] { new int[] { right.getStepX(), right.getStepZ() }, new int[] { left.getStepX(), left.getStepZ() }, new int[] { back.getStepX() + right.getStepX(), back.getStepZ() + right.getStepZ() }, new int[] { back.getStepX() + left.getStepX(), back.getStepZ() + left.getStepZ() }, new int[] { forward.getStepX() + right.getStepX(), forward.getStepZ() + right.getStepZ() }, new int[] { forward.getStepX() + left.getStepX(), forward.getStepZ() + left.getStepZ() }, new int[] { back.getStepX(), back.getStepZ() }, new int[] { forward.getStepX(), forward.getStepZ() } };
  }
  
  public static boolean isBlockFloorValid(double blockFloorHeight) {
    return (!Double.isInfinite(blockFloorHeight) && blockFloorHeight < 1.0D);
  }
  
  public static boolean canDismountTo(CollisionGetter level, LivingEntity passenger, AABB box) {
    Iterable<VoxelShape> blockCollisions = level.getBlockCollisions(passenger, box);
    for (VoxelShape collision : blockCollisions) {
      if (!collision.isEmpty())
        return false; 
    } 
    if (!level.getWorldBorder().isWithinBounds(box))
      return false; 
    return true;
  }
  
  public static boolean canDismountTo(CollisionGetter level, Vec3 location, LivingEntity passenger, Pose dismountPose) {
    return canDismountTo(level, passenger, passenger.getLocalBoundsForPose(dismountPose).move(location));
  }
  
  public static VoxelShape nonClimbableShape(BlockGetter level, BlockPos pos) {
    BlockState blockState = level.getBlockState(pos);
    if (blockState.is(BlockTags.CLIMBABLE) || (blockState.getBlock() instanceof TrapDoorBlock && (Boolean)blockState.getValue(TrapDoorBlock.OPEN)))
      return Shapes.empty(); 
    return blockState.getCollisionShape(level, pos);
  }
  
  public static double findCeilingFrom(BlockPos pos, int blocks, Function<BlockPos, VoxelShape> shapeGetter) {
    BlockPos.MutableBlockPos cursor = pos.mutable();
    int y = 0;
    while (y < blocks) {
      VoxelShape collisionShape = shapeGetter.apply(cursor);
      if (!collisionShape.isEmpty())
        return (double)(pos.getY() + y) + collisionShape.min(Direction.Axis.Y); 
      y++;
      cursor.move(Direction.UP);
    } 
    return Double.POSITIVE_INFINITY;
  }
  
  public static Vec3 findSafeDismountLocation(EntityType<?> type, CollisionGetter level, BlockPos blockPos, boolean checkDangerous) {
    if (checkDangerous && type.isBlockDangerous(level.getBlockState(blockPos)))
      return null; 
    double floorHeight = level.getBlockFloorHeight(nonClimbableShape(level, blockPos), () -> nonClimbableShape(level, blockPos.below()));
    if (!isBlockFloorValid(floorHeight))
      return null; 
    if (checkDangerous && floorHeight <= 0.0D && type.isBlockDangerous(level.getBlockState(blockPos.below())))
      return null; 
    Vec3 position = Vec3.upFromBottomCenterOf(blockPos, floorHeight);
    AABB aabb = type.getDimensions().makeBoundingBox(position);
    Iterable<VoxelShape> worldCollisions = level.getBlockCollisions(null, aabb);
    for (VoxelShape shape : worldCollisions) {
      if (!shape.isEmpty())
        return null; 
    } 
    if (type == EntityTypes.PLAYER)
      if (level.getBlockState(blockPos).is(BlockTags.INVALID_SPAWN_INSIDE) || level.getBlockState(blockPos.above()).is(BlockTags.INVALID_SPAWN_INSIDE))
        return null;  
    if (!level.getWorldBorder().isWithinBounds(aabb))
      return null; 
    return position;
  }
}
