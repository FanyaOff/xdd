package net.minecraft.world.level.redstone;

import java.util.Locale;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public interface NeighborUpdater {
  public static final Direction[] UPDATE_ORDER = new Direction[] { Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH };
  
  void shapeUpdate(Direction paramDirection, BlockState paramBlockState, BlockPos paramBlockPos1, BlockPos paramBlockPos2, int paramInt1, int paramInt2);
  
  void neighborChanged(BlockPos paramBlockPos, Block paramBlock, Orientation paramOrientation);
  
  void neighborChanged(BlockState paramBlockState, BlockPos paramBlockPos, Block paramBlock, Orientation paramOrientation, boolean paramBoolean);
  
  default void updateNeighborsAtExceptFromFacing(BlockPos pos, Block block, Direction skipDirection, Orientation orientation) {
    for (Direction direction : UPDATE_ORDER) {
      if (direction != skipDirection)
        neighborChanged(pos.relative(direction), block, null); 
    } 
  }
  
  static void executeShapeUpdate(LevelAccessor level, Direction direction, BlockPos pos, BlockPos neighborPos, BlockState neighborState, int updateFlags, int updateLimit) {
    BlockState currentState = level.getBlockState(pos);
    if ((updateFlags & 0x80) != 0 && currentState.is(Blocks.REDSTONE_WIRE))
      return; 
    try {
      BlockState newState = currentState.updateShape(level, level, pos, direction, neighborPos, neighborState, level.getRandom());
      Block.updateOrDestroy(currentState, newState, level, pos, updateFlags, updateLimit);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Exception while updating neighbour shapes");
      CrashReportCategory ownCategory = report.addCategory("Block being updated");
      CrashReportCategory.populateBlockDetails(ownCategory, level, pos, currentState);
      CrashReportCategory neighborCategory = report.addCategory("Neighbor block");
      CrashReportCategory.populateBlockDetails(neighborCategory, level, neighborPos, neighborState);
      throw new ReportedException(report);
    } 
  }
  
  static void executeUpdate(Level level, BlockState state, BlockPos pos, Block changedBlock, Orientation orientation, boolean movedByPiston) {
    try {
      state.handleNeighborChanged(level, pos, changedBlock, orientation, movedByPiston);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Exception while updating neighbours");
      CrashReportCategory category = report.addCategory("Block being updated");
      category.setDetail("Source block type", (CrashReportDetail<String>)(() -> {
            try {
              return String.format(Locale.ROOT, "ID #%s (%s // %s)", BuiltInRegistries.BLOCK.getKey(changedBlock), changedBlock.getDescriptionId(), changedBlock.getClass().getCanonicalName());
            } catch (Throwable ignored) {
              return "ID #" + String.valueOf(BuiltInRegistries.BLOCK.getKey(changedBlock));
            } 
          }));
      CrashReportCategory.populateBlockDetails(category, level, pos, state);
      throw new ReportedException(report);
    } 
  }
}
