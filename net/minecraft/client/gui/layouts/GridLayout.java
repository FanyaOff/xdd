package net.minecraft.client.gui.layouts;

import com.mojang.math.Divisor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

public class GridLayout extends AbstractLayout {
  private final List<ChildContainer> children = new ArrayList<>();
  
  private final LayoutSettings defaultCellSettings = LayoutSettings.defaults();
  
  private int rowSpacing = 0;
  
  private int columnSpacing = 0;
  
  public GridLayout() {
    this(0, 0);
  }
  
  public GridLayout(int x, int y) {
    super(x, y, 0, 0);
  }
  
  public void arrangeElements() {
    super.arrangeElements();
    int maxRow = 0;
    int maxColumn = 0;
    for (ChildContainer child : this.children) {
      maxRow = Math.max(child.getLastOccupiedRow(), maxRow);
      maxColumn = Math.max(child.getLastOccupiedColumn(), maxColumn);
    } 
    int[] maxColumnWidths = new int[maxColumn + 1];
    int[] maxRowHeights = new int[maxRow + 1];
    for (ChildContainer child : this.children) {
      int childHeight = child.getHeight() - (child.occupiedRows - 1) * this.rowSpacing;
      Divisor heightDivisor = new Divisor(childHeight, child.occupiedRows);
      for (int i = child.row; i <= child.getLastOccupiedRow(); i++)
        maxRowHeights[i] = Math.max(maxRowHeights[i], heightDivisor.nextInt()); 
      int childWidth = child.getWidth() - (child.occupiedColumns - 1) * this.columnSpacing;
      Divisor widthDivisor = new Divisor(childWidth, child.occupiedColumns);
      for (int j = child.column; j <= child.getLastOccupiedColumn(); j++)
        maxColumnWidths[j] = Math.max(maxColumnWidths[j], widthDivisor.nextInt()); 
    } 
    int[] columnXOffsets = new int[maxColumn + 1];
    int[] rowYOffsets = new int[maxRow + 1];
    columnXOffsets[0] = 0;
    for (int column = 1; column <= maxColumn; column++)
      columnXOffsets[column] = columnXOffsets[column - 1] + maxColumnWidths[column - 1] + this.columnSpacing; 
    rowYOffsets[0] = 0;
    for (int row = 1; row <= maxRow; row++)
      rowYOffsets[row] = rowYOffsets[row - 1] + maxRowHeights[row - 1] + this.rowSpacing; 
    for (ChildContainer child : this.children) {
      int availableWidth = 0;
      for (int i = child.column; i <= child.getLastOccupiedColumn(); i++)
        availableWidth += maxColumnWidths[i]; 
      availableWidth += this.columnSpacing * (child.occupiedColumns - 1);
      child.setX(getX() + columnXOffsets[child.column], availableWidth);
      int availableHeight = 0;
      for (int j = child.row; j <= child.getLastOccupiedRow(); j++)
        availableHeight += maxRowHeights[j]; 
      availableHeight += this.rowSpacing * (child.occupiedRows - 1);
      child.setY(getY() + rowYOffsets[child.row], availableHeight);
    } 
    this.width = columnXOffsets[maxColumn] + maxColumnWidths[maxColumn];
    this.height = rowYOffsets[maxRow] + maxRowHeights[maxRow];
  }
  
  public <T extends LayoutElement> T addChild(T child, int row, int column) {
    return addChild(child, row, column, newCellSettings());
  }
  
  public <T extends LayoutElement> T addChild(T child, int row, int column, LayoutSettings cellSettings) {
    return addChild(child, row, column, 1, 1, cellSettings);
  }
  
  public <T extends LayoutElement> T addChild(T child, int row, int column, Consumer<LayoutSettings> layoutSettingsAdjustments) {
    return addChild(child, row, column, 1, 1, Util.<LayoutSettings>make(newCellSettings(), layoutSettingsAdjustments));
  }
  
  public <T extends LayoutElement> T addChild(T child, int row, int column, int rows, int columns) {
    return addChild(child, row, column, rows, columns, newCellSettings());
  }
  
  public <T extends LayoutElement> T addChild(T child, int row, int column, int rows, int columns, LayoutSettings cellSettings) {
    if (rows < 1)
      throw new IllegalArgumentException("Occupied rows must be at least 1"); 
    if (columns < 1)
      throw new IllegalArgumentException("Occupied columns must be at least 1"); 
    this.children.add(new ChildContainer(child, row, column, rows, columns, cellSettings));
    return child;
  }
  
  public <T extends LayoutElement> T addChild(T child, int row, int column, int rows, int columns, Consumer<LayoutSettings> layoutSettingsAdjustments) {
    return addChild(child, row, column, rows, columns, Util.<LayoutSettings>make(newCellSettings(), layoutSettingsAdjustments));
  }
  
  public GridLayout columnSpacing(int columnSpacing) {
    this.columnSpacing = columnSpacing;
    return this;
  }
  
  public GridLayout rowSpacing(int rowSpacing) {
    this.rowSpacing = rowSpacing;
    return this;
  }
  
  public GridLayout spacing(int spacing) {
    return columnSpacing(spacing).rowSpacing(spacing);
  }
  
  public void visitChildren(Consumer<LayoutElement> layoutElementVisitor) {
    this.children.forEach(child -> layoutElementVisitor.accept(child.child));
  }
  
  public void removeChildren() {
    this.children.clear();
  }
  
  public LayoutSettings newCellSettings() {
    return this.defaultCellSettings.copy();
  }
  
  public LayoutSettings defaultCellSetting() {
    return this.defaultCellSettings;
  }
  
  public RowHelper createRowHelper(int columns) {
    return new RowHelper(columns);
  }
  
  private static class ChildContainer extends AbstractLayout.AbstractChildWrapper {
    private final int row;
    
    private final int column;
    
    private final int occupiedRows;
    
    private final int occupiedColumns;
    
    private ChildContainer(LayoutElement widget, int row, int column, int occupiedRows, int occupiedColumns, LayoutSettings cellSettings) {
      super(widget, cellSettings.getExposed());
      this.row = row;
      this.column = column;
      this.occupiedRows = occupiedRows;
      this.occupiedColumns = occupiedColumns;
    }
    
    public int getLastOccupiedRow() {
      return this.row + this.occupiedRows - 1;
    }
    
    public int getLastOccupiedColumn() {
      return this.column + this.occupiedColumns - 1;
    }
  }
  
  public final class RowHelper {
    private final int columns;
    
    private int index;
    
    private RowHelper(int columns) {
      this.columns = columns;
    }
    
    public <T extends LayoutElement> T addChild(T widget) {
      return addChild(widget, 1);
    }
    
    public <T extends LayoutElement> T addChild(T widget, int columnWidth) {
      return addChild(widget, columnWidth, defaultCellSetting());
    }
    
    public <T extends LayoutElement> T addChild(T widget, LayoutSettings layoutSettings) {
      return addChild(widget, 1, layoutSettings);
    }
    
    public <T extends LayoutElement> T addChild(T widget, int columnWidth, LayoutSettings layoutSettings) {
      int row = this.index / this.columns;
      int columnBegin = this.index % this.columns;
      if (columnBegin + columnWidth > this.columns) {
        row++;
        columnBegin = 0;
        this.index = Mth.roundToward(this.index, this.columns);
      } 
      this.index += columnWidth;
      return GridLayout.this.addChild(widget, row, columnBegin, 1, columnWidth, layoutSettings);
    }
    
    public GridLayout getGrid() {
      return GridLayout.this;
    }
    
    public LayoutSettings newCellSettings() {
      return GridLayout.this.newCellSettings();
    }
    
    public LayoutSettings defaultCellSetting() {
      return GridLayout.this.defaultCellSetting();
    }
  }
}
