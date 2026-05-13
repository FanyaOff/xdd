package net.minecraft.client.gui.components.debugchart;

import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.debugchart.SampleStorage;
import net.minecraft.util.debugchart.TpsDebugDimensions;

public class TpsDebugChart extends AbstractDebugChart {
  private static final int TICK_METHOD_COLOR = -6745839;
  
  private static final int TASK_COLOR = -4548257;
  
  private static final int OTHER_COLOR = -10547572;
  
  private final Supplier<Float> msptSupplier;
  
  public TpsDebugChart(Font font, SampleStorage sampleStorage, Supplier<Float> msptSupplier) {
    super(font, sampleStorage);
    this.msptSupplier = msptSupplier;
  }
  
  protected void extractAdditionalLinesAndLabels(GuiGraphicsExtractor graphics, int left, int width, int bottom) {
    float tps = (float)TimeUtil.MILLISECONDS_PER_SECOND / this.msptSupplier.get();
    extractStringWithShade(graphics, String.format(Locale.ROOT, "%.1f TPS", tps), left + 1, bottom - 60 + 1);
  }
  
  protected void extractAdditionalSampleBars(GuiGraphicsExtractor graphics, int bottom, int currentX, int sampleIndex) {
    long tickMethodTime = this.sampleStorage.get(sampleIndex, TpsDebugDimensions.TICK_SERVER_METHOD.ordinal());
    int tickMethodHeight = getSampleHeight((double)tickMethodTime);
    graphics.fill(currentX, bottom - tickMethodHeight, currentX + 1, bottom, -6745839);
    long tasksTime = this.sampleStorage.get(sampleIndex, TpsDebugDimensions.SCHEDULED_TASKS.ordinal());
    int tasksHeight = getSampleHeight((double)tasksTime);
    graphics.fill(currentX, bottom - tickMethodHeight - tasksHeight, currentX + 1, bottom - tickMethodHeight, -4548257);
    long otherTime = this.sampleStorage.get(sampleIndex) - this.sampleStorage.get(sampleIndex, TpsDebugDimensions.IDLE.ordinal()) - tickMethodTime - tasksTime;
    int otherHeight = getSampleHeight((double)otherTime);
    graphics.fill(currentX, bottom - otherHeight - tasksHeight - tickMethodHeight, currentX + 1, bottom - tasksHeight - tickMethodHeight, -10547572);
  }
  
  protected long getValueForAggregation(int sampleIndex) {
    return this.sampleStorage.get(sampleIndex) - this.sampleStorage.get(sampleIndex, TpsDebugDimensions.IDLE.ordinal());
  }
  
  protected String toDisplayString(double nanos) {
    return String.format(Locale.ROOT, "%d ms", (int)Math.round(toMilliseconds(nanos)));
  }
  
  protected int getSampleHeight(double nanos) {
    return (int)Math.round(toMilliseconds(nanos) * 60.0D / (double)this.msptSupplier.get());
  }
  
  protected int getSampleColor(long nanos) {
    float mspt = this.msptSupplier.get();
    return getSampleColor(toMilliseconds((double)nanos), (double)mspt, -16711936, (double)mspt * 1.125D, -256, (double)mspt * 1.25D, -65536);
  }
  
  private static double toMilliseconds(double nanos) {
    return nanos / 1000000.0D;
  }
}
