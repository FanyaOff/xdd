package net.minecraft.client.gui.components.debugchart;

import java.util.Objects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.debugchart.SampleStorage;

public abstract class AbstractDebugChart {
  protected static final int CHART_HEIGHT = 60;
  
  protected static final int LINE_WIDTH = 1;
  
  protected final Font font;
  
  protected final SampleStorage sampleStorage;
  
  protected AbstractDebugChart(Font font, SampleStorage sampleStorage) {
    this.font = font;
    this.sampleStorage = sampleStorage;
  }
  
  public int getWidth(int maxWidth) {
    return Math.min(this.sampleStorage.capacity() + 2, maxWidth);
  }
  
  public int getFullHeight() {
    Objects.requireNonNull(this.font);
    return 60 + 9;
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int left, int width) {
    long l1, l2;
    int bottom = graphics.guiHeight();
    graphics.fill(left, bottom - 60, left + width, bottom, -1873784752);
    long avg = 0L;
    int j = Integer.MAX_VALUE;
    int k = Integer.MIN_VALUE;
    int startIndex = Math.max(0, this.sampleStorage.capacity() - (width - 2));
    int sampleCount = this.sampleStorage.size() - startIndex;
    for (int i = 0; i < sampleCount; i++) {
      int currentX = left + i + 1;
      int sampleIndex = startIndex + i;
      long valueForAggregation = getValueForAggregation(sampleIndex);
      l1 = Math.min(j, valueForAggregation);
      l2 = Math.max(k, valueForAggregation);
      avg += valueForAggregation;
      extractSampleBars(graphics, bottom, currentX, sampleIndex);
    } 
    graphics.horizontalLine(left, left + width - 1, bottom - 60, -1);
    graphics.horizontalLine(left, left + width - 1, bottom - 1, -1);
    graphics.verticalLine(left, bottom - 60, bottom, -1);
    graphics.verticalLine(left + width - 1, bottom - 60, bottom, -1);
    if (sampleCount > 0) {
      String minText = toDisplayString((double)l1) + " min";
      String avgText = toDisplayString((double)avg / (double)sampleCount) + " avg";
      String maxText = toDisplayString((double)l2) + " max";
      Objects.requireNonNull(this.font);
      graphics.text(this.font, minText, left + 2, bottom - 60 - 9, -2039584);
      Objects.requireNonNull(this.font);
      graphics.centeredText(this.font, avgText, left + width / 2, bottom - 60 - 9, -2039584);
      Objects.requireNonNull(this.font);
      graphics.text(this.font, maxText, left + width - this.font.width(maxText) - 2, bottom - 60 - 9, -2039584);
    } 
    extractAdditionalLinesAndLabels(graphics, left, width, bottom);
  }
  
  protected void extractSampleBars(GuiGraphicsExtractor graphics, int bottom, int currentX, int sampleIndex) {
    extractMainSampleBar(graphics, bottom, currentX, sampleIndex);
    extractAdditionalSampleBars(graphics, bottom, currentX, sampleIndex);
  }
  
  protected void extractMainSampleBar(GuiGraphicsExtractor graphics, int bottom, int currentX, int sampleIndex) {
    long value = this.sampleStorage.get(sampleIndex);
    int sampleHeight = getSampleHeight((double)value);
    int color = getSampleColor(value);
    graphics.fill(currentX, bottom - sampleHeight, currentX + 1, bottom, color);
  }
  
  protected void extractAdditionalSampleBars(GuiGraphicsExtractor graphics, int bottom, int currentX, int sampleIndex) {}
  
  protected long getValueForAggregation(int sampleIndex) {
    return this.sampleStorage.get(sampleIndex);
  }
  
  protected void extractAdditionalLinesAndLabels(GuiGraphicsExtractor graphics, int left, int width, int bottom) {}
  
  protected void extractStringWithShade(GuiGraphicsExtractor graphics, String str, int x, int y) {
    Objects.requireNonNull(this.font);
    graphics.fill(x, y, x + this.font.width(str) + 1, y + 9, -1873784752);
    graphics.text(this.font, str, x + 1, y + 1, -2039584, false);
  }
  
  protected abstract String toDisplayString(double paramDouble);
  
  protected abstract int getSampleHeight(double paramDouble);
  
  protected abstract int getSampleColor(long paramLong);
  
  protected int getSampleColor(double sample, double min, int minColor, double mid, int midColor, double max, int maxColor) {
    sample = Mth.clamp(sample, min, max);
    if (sample < mid)
      return ARGB.srgbLerp((float)((sample - min) / (mid - min)), minColor, midColor); 
    return ARGB.srgbLerp((float)((sample - mid) / (max - mid)), midColor, maxColor);
  }
}
