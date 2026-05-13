package net.minecraft.world.level.chunk.storage;

import java.util.Objects;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.world.level.ChunkPos;

public interface ChunkIOErrorReporter {
  void reportChunkLoadFailure(Throwable paramThrowable, RegionStorageInfo paramRegionStorageInfo, ChunkPos paramChunkPos);
  
  void reportChunkSaveFailure(Throwable paramThrowable, RegionStorageInfo paramRegionStorageInfo, ChunkPos paramChunkPos);
  
  static ReportedException createMisplacedChunkReport(ChunkPos storedPos, ChunkPos requestedPos) {
    CrashReport report = CrashReport.forThrowable(new IllegalStateException("Retrieved chunk position " + String.valueOf(storedPos) + " does not match requested " + String.valueOf(requestedPos)), "Chunk found in invalid location");
    CrashReportCategory category = report.addCategory("Misplaced Chunk");
    Objects.requireNonNull(storedPos);
    category.setDetail("Stored Position", storedPos::toString);
    return new ReportedException(report);
  }
  
  default void reportMisplacedChunk(ChunkPos storedPos, ChunkPos requestedPos, RegionStorageInfo storageInfo) {
    reportChunkLoadFailure(createMisplacedChunkReport(storedPos, requestedPos), storageInfo, requestedPos);
  }
}
