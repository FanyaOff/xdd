package net.minecraft.client.gui.components.debugchart;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.profiling.ProfileResults;
import net.minecraft.util.profiling.ResultField;

public class ProfilerPieChart {
  public static final int RADIUS = 105;
  
  public static final int PIE_CHART_THICKNESS = 10;
  
  private static final DecimalFormat PERCENTAGE_FORMAT = new DecimalFormat("##0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
  
  private static final int MARGIN = 5;
  
  private static final int WIDTH = 260;
  
  private static final int SUBSEQUENT_LINES_INDENT = 10;
  
  private final Font font;
  
  private ProfileResults profilerPieChartResults;
  
  private String profilerTreePath = "root";
  
  private int bottomOffset = 0;
  
  public ProfilerPieChart(Font font) {
    this.font = font;
  }
  
  public void setPieChartResults(ProfileResults results) {
    this.profilerPieChartResults = results;
  }
  
  public void setBottomOffset(int bottomOffset) {
    this.bottomOffset = bottomOffset;
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics) {
    if (this.profilerPieChartResults == null)
      return; 
    List<ResultField> list = this.profilerPieChartResults.getTimes(this.profilerTreePath);
    ResultField currentNode = list.removeFirst();
    int chartCenterX = graphics.guiWidth() - 130 - 10;
    int left = chartCenterX - 130;
    int right = chartCenterX + 130;
    Objects.requireNonNull(this.font);
    int textUnderChartHeight = list.size() * 9;
    int bottom = graphics.guiHeight() - this.bottomOffset - 5;
    int textStartY = bottom - textUnderChartHeight;
    int chartHalfSizeY = 62;
    int chartCenterY = textStartY - 62 - 5;
    String globalPercentage = PERCENTAGE_FORMAT.format(currentNode.globalPercentage) + "%";
    int globalPercentageWidth = this.font.width(globalPercentage);
    int zeroPrefixWidth = this.font.width("[0] ");
    int topTextMaxWidth = right - globalPercentageWidth - 5 - left - zeroPrefixWidth;
    String currentNodeName = ProfileResults.demanglePath(currentNode.name);
    List<String> currentNodeNameLines = splitNodeName(currentNodeName, topTextMaxWidth, topTextMaxWidth - 10);
    Objects.requireNonNull(this.font);
    int currentNodeNameTop = chartCenterY - 62 - (currentNodeNameLines.size() - 1) * 9;
    graphics.fill(left - 5, currentNodeNameTop - 5, right + 5, bottom + 5, -1873784752);
    graphics.profilerChart(list, left, chartCenterY - 62 + 10, right, chartCenterY + 62);
    String firstLineText = "";
    if (!"unspecified".equals(currentNodeName) && !"root".equals(currentNodeName))
      firstLineText = firstLineText + "[0] "; 
    firstLineText = firstLineText + firstLineText;
    int col = -1;
    graphics.text(this.font, firstLineText, left, currentNodeNameTop, -1);
    for (int j = 1; j < currentNodeNameLines.size(); j++) {
      Objects.requireNonNull(this.font);
      graphics.text(this.font, currentNodeNameLines.get(j), left + 10 + zeroPrefixWidth, currentNodeNameTop + j * 9, -1);
    } 
    graphics.text(this.font, globalPercentage, right - globalPercentageWidth, currentNodeNameTop, -1);
    for (int i = 0; i < list.size(); i++) {
      ResultField result = list.get(i);
      StringBuilder string = new StringBuilder();
      if ("unspecified".equals(result.name)) {
        string.append("[?] ");
      } else {
        string.append("[").append(i + 1).append("] ");
      } 
      String msg = string.append(result.name).toString();
      Objects.requireNonNull(this.font);
      int textY = textStartY + i * 9;
      graphics.text(this.font, msg, left, textY, result.getColor());
      msg = PERCENTAGE_FORMAT.format(result.percentage) + "%";
      graphics.text(this.font, msg, right - 50 - this.font.width(msg), textY, result.getColor());
      msg = PERCENTAGE_FORMAT.format(result.globalPercentage) + "%";
      graphics.text(this.font, msg, right - this.font.width(msg), textY, result.getColor());
    } 
  }
  
  private List<String> splitNodeName(String nodeName, int firstLineMaxWidth, int maxWidth) {
    String[] nodeNameSplit = nodeName.split("\\.");
    List<String> lines = new ArrayList<>();
    String currentLine = "";
    int nameIndex = 0;
    while (nameIndex < nodeNameSplit.length) {
      String currentName = nodeNameSplit[nameIndex];
      String currentNameWithPeriod = ((nameIndex != 0) ? "." : "") + ((nameIndex != 0) ? "." : "");
      String newLine = currentLine + currentLine;
      int newWidth = this.font.width(newLine);
      if (newWidth > (!lines.isEmpty() ? maxWidth : firstLineMaxWidth)) {
        if (currentLine.isEmpty()) {
          lines.add(currentNameWithPeriod);
          nameIndex++;
          continue;
        } 
        lines.add(currentLine);
        currentLine = "";
        continue;
      } 
      currentLine = newLine;
      nameIndex++;
    } 
    if (!currentLine.isEmpty())
      lines.add(currentLine); 
    return lines;
  }
  
  public void profilerPieChartKeyPress(int key) {
    if (this.profilerPieChartResults == null)
      return; 
    List<ResultField> list = this.profilerPieChartResults.getTimes(this.profilerTreePath);
    if (list.isEmpty())
      return; 
    ResultField node = (ResultField)list.remove(0);
    if (key == 0) {
      if (!node.name.isEmpty()) {
        int pos = this.profilerTreePath.lastIndexOf('\036');
        if (pos >= 0)
          this.profilerTreePath = this.profilerTreePath.substring(0, pos); 
      } 
    } else {
      key--;
      if (key < list.size() && !"unspecified".equals(((ResultField)list.get(key)).name)) {
        if (!this.profilerTreePath.isEmpty())
          this.profilerTreePath += "\036"; 
        this.profilerTreePath += this.profilerTreePath;
      } 
    } 
  }
}
