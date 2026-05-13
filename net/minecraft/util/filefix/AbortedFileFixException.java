package net.minecraft.util.filefix;

import java.util.List;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.util.filefix.virtualfilesystem.FileMove;

public final class AbortedFileFixException extends FileFixException {
  private final List<FileMove> notRevertedMoves;
  
  public AbortedFileFixException(Exception cause, List<FileMove> notRevertedMoves, FileSystemCapabilities fileSystemCapabilities) {
    super(cause, fileSystemCapabilities);
    this.notRevertedMoves = notRevertedMoves;
  }
  
  public AbortedFileFixException(Exception cause) {
    this(cause, List.of(), null);
  }
  
  public List<FileMove> notRevertedMoves() {
    return this.notRevertedMoves;
  }
  
  protected CrashReport createCrashReport() {
    CrashReport crashReport = super.createCrashReport();
    CrashReportCategory failedReverts = crashReport.addCategory("Moves that failed to revert");
    for (int i = 0; i < this.notRevertedMoves.size(); i++) {
      FileMove notRevertedMove = this.notRevertedMoves.get(i);
      failedReverts.setDetail(String.valueOf(i), String.valueOf(notRevertedMove.from()) + " -> " + String.valueOf(notRevertedMove.from()));
    } 
    return crashReport;
  }
}
