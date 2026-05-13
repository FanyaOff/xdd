package net.minecraft.client.gui.components.debugchart;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.util.debugchart.SampleStorage;

public class BandwidthDebugChart extends AbstractDebugChart {
  private static final int MIN_COLOR = -16711681;
  
  private static final int MID_COLOR = -6250241;
  
  private static final int MAX_COLOR = -65536;
  
  private static final int KILOBYTE = 1024;
  
  private static final int MEGABYTE = 1048576;
  
  private static final int CHART_TOP_VALUE = 1048576;
  
  public BandwidthDebugChart(Font font, SampleStorage sampleStorage) {
    super(font, sampleStorage);
  }
  
  protected void extractAdditionalLinesAndLabels(GuiGraphicsExtractor graphics, int left, int width, int bottom) {
    extractLabeledLineAtValue(graphics, left, width, bottom, 64);
    extractLabeledLineAtValue(graphics, left, width, bottom, 1024);
    extractLabeledLineAtValue(graphics, left, width, bottom, 16384);
    extractStringWithShade(graphics, toDisplayStringInternal(1048576.0D), left + 1, bottom - getSampleHeightInternal(1048576.0D) + 1);
  }
  
  private void extractLabeledLineAtValue(GuiGraphicsExtractor graphics, int left, int width, int bottom, int bytesPerSecond) {
    extractLineWithLabel(graphics, left, width, bottom - getSampleHeightInternal((double)bytesPerSecond), toDisplayStringInternal((double)bytesPerSecond));
  }
  
  private void extractLineWithLabel(GuiGraphicsExtractor graphics, int x, int width, int y, String label) {
    extractStringWithShade(graphics, label, x + 1, y + 1);
    graphics.horizontalLine(x, x + width - 1, y, -1);
  }
  
  protected String toDisplayString(double bytesPerTick) {
    return toDisplayStringInternal(toBytesPerSecond(bytesPerTick));
  }
  
  private static String toDisplayStringInternal(double bytesPerSecond) {
    if (bytesPerSecond >= 1048576.0D)
      return String.format(Locale.ROOT, "%.1f MiB/s", bytesPerSecond / 1048576.0D); 
    if (bytesPerSecond >= 1024.0D)
      return String.format(Locale.ROOT, "%.1f KiB/s", bytesPerSecond / 1024.0D); 
    return String.format(Locale.ROOT, "%d B/s", Mth.floor(bytesPerSecond));
  }
  
  protected int getSampleHeight(double bytesPerTick) {
    return getSampleHeightInternal(toBytesPerSecond(bytesPerTick));
  }
  
  private static int getSampleHeightInternal(double bytesPerSecond) {
    return (int)Math.round(Math.log(bytesPerSecond + 1.0D) * 60.0D / Math.log(1048576.0D));
  }
  
  protected int getSampleColor(long bytesPerTick) {
    return getSampleColor(toBytesPerSecond((double)bytesPerTick), 0.0D, -16711681, 8192.0D, -6250241, 1.048576E7D, -65536);
  }
  
  private static double toBytesPerSecond(double bytesPerTick) {
    return bytesPerTick * 20.0D;
  }
}
