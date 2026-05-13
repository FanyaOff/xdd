package net.minecraft.client.gui.components.debugchart;

import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.debugchart.SampleStorage;

public class PingDebugChart extends AbstractDebugChart {
  private static final int CHART_TOP_VALUE = 500;
  
  public PingDebugChart(Font font, SampleStorage sampleStorage) {
    super(font, sampleStorage);
  }
  
  protected void extractAdditionalLinesAndLabels(GuiGraphicsExtractor graphics, int left, int width, int bottom) {
    extractStringWithShade(graphics, "500 ms", left + 1, bottom - 60 + 1);
  }
  
  protected String toDisplayString(double millis) {
    return String.format(Locale.ROOT, "%d ms", (int)Math.round(millis));
  }
  
  protected int getSampleHeight(double millis) {
    return (int)Math.round(millis * 60.0D / 500.0D);
  }
  
  protected int getSampleColor(long millis) {
    return getSampleColor((double)millis, 0.0D, -16711936, 250.0D, -256, 500.0D, -65536);
  }
}
