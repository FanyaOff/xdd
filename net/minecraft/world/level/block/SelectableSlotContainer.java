package net.minecraft.world.level.block;

import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public interface SelectableSlotContainer {
  default OptionalInt getHitSlot(BlockHitResult hitResult, Direction blockFacing) {
    return getRelativeHitCoordinatesForBlockFace(hitResult, blockFacing)
      .map(hitCoords -> {
          int row = getSection(1.0F - hitCoords.y, getRows());
          int column = getSection(hitCoords.x, getColumns());
          return OptionalInt.of(column + row * getColumns());
        }).orElseGet(OptionalInt::empty);
  }
  
  private static Optional<Vec2> getRelativeHitCoordinatesForBlockFace(BlockHitResult hitResult, Direction blockFacing) {
    Direction hitDirection = hitResult.getDirection();
    if (blockFacing != hitDirection)
      return Optional.empty(); 
    BlockPos hitBlockPos = hitResult.getBlockPos().relative(hitDirection);
    Vec3 relativeHit = hitResult.getLocation().subtract((double)hitBlockPos.getX(), (double)hitBlockPos.getY(), (double)hitBlockPos.getZ());
    double relativeX = relativeHit.x();
    double relativeY = relativeHit.y();
    double relativeZ = relativeHit.z();
    switch (hitDirection) {
      default:
        throw new MatchException(null, null);
      case NORTH:
      
      case SOUTH:
      
      case WEST:
      
      case EAST:
      
      case DOWN:
      case UP:
        break;
    } 
    return 



      
      Optional.empty();
  }
  
  private static int getSection(float relativeCoordinate, int maxSections) {
    float targetedPixel = relativeCoordinate * 16.0F;
    float sectionSize = 16.0F / (float)maxSections;
    return Mth.clamp(Mth.floor(targetedPixel / sectionSize), 0, maxSections - 1);
  }
  
  int getRows();
  
  int getColumns();
}
