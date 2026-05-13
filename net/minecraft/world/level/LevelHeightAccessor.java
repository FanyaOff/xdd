package net.minecraft.world.level;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

public interface LevelHeightAccessor {
  int getHeight();
  
  int getMinY();
  
  default int getMaxY() {
    return getMinY() + getHeight() - 1;
  }
  
  default int getSectionsCount() {
    return getMaxSectionY() - getMinSectionY() + 1;
  }
  
  default int getMinSectionY() {
    return SectionPos.blockToSectionCoord(getMinY());
  }
  
  default int getMaxSectionY() {
    return SectionPos.blockToSectionCoord(getMaxY());
  }
  
  default boolean isInsideBuildHeight(BlockPos pos) {
    return isInsideBuildHeight(pos.getY());
  }
  
  default boolean isInsideBuildHeight(int blockY) {
    return (blockY >= getMinY() && blockY <= getMaxY());
  }
  
  default boolean isOutsideBuildHeight(BlockPos pos) {
    return isOutsideBuildHeight(pos.getY());
  }
  
  default boolean isOutsideBuildHeight(int blockY) {
    return (blockY < getMinY() || blockY > getMaxY());
  }
  
  default int getSectionIndex(int blockY) {
    return getSectionIndexFromSectionY(SectionPos.blockToSectionCoord(blockY));
  }
  
  default int getSectionIndexFromSectionY(int sectionY) {
    return sectionY - getMinSectionY();
  }
  
  default int getSectionYFromSectionIndex(int sectionIndex) {
    return sectionIndex + getMinSectionY();
  }
  
  static LevelHeightAccessor create(final int minY, final int height) {
    return new LevelHeightAccessor() {
        public int getHeight() {
          return height;
        }
        
        public int getMinY() {
          return minY;
        }
      };
  }
}
