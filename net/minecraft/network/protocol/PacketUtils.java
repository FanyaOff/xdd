package net.minecraft.network.protocol;

import com.mojang.logging.LogUtils;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.network.PacketProcessor;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;

public class PacketUtils {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static <T extends net.minecraft.network.PacketListener> void ensureRunningOnSameThread(Packet<T> packet, T listener, ServerLevel level) throws RunningOnDifferentThreadException {
    ensureRunningOnSameThread(packet, listener, level.getServer().packetProcessor());
  }
  
  public static <T extends net.minecraft.network.PacketListener> void ensureRunningOnSameThread(Packet<T> packet, T listener, PacketProcessor packetProcessor) throws RunningOnDifferentThreadException {
    if (!packetProcessor.isSameThread()) {
      packetProcessor.scheduleIfPossible(listener, packet);
      throw RunningOnDifferentThreadException.RUNNING_ON_DIFFERENT_THREAD;
    } 
  }
  
  public static <T extends net.minecraft.network.PacketListener> ReportedException makeReportedException(Exception cause, Packet<T> packet, T listener) {
    if (cause instanceof ReportedException) {
      ReportedException re = (ReportedException)cause;
      fillCrashReport(re.getReport(), listener, packet);
      return re;
    } 
    CrashReport report = CrashReport.forThrowable(cause, "Main thread packet handler");
    fillCrashReport(report, listener, packet);
    return new ReportedException(report);
  }
  
  public static <T extends net.minecraft.network.PacketListener> void fillCrashReport(CrashReport report, T listener, Packet<T> packet) {
    if (packet != null) {
      CrashReportCategory details = report.addCategory("Incoming Packet");
      details.setDetail("Type", (CrashReportDetail<String>)(() -> packet.type().toString()));
      details.setDetail("Is Terminal", (CrashReportDetail<String>)(() -> Boolean.toString(packet.isTerminal())));
      details.setDetail("Is Skippable", (CrashReportDetail<String>)(() -> Boolean.toString(packet.isSkippable())));
    } 
    listener.fillCrashReport(report);
  }
}
