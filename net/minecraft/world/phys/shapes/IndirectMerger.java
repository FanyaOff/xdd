package net.minecraft.world.phys.shapes;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.doubles.DoubleLists;

public class IndirectMerger implements IndexMerger {
  private static final DoubleList EMPTY = DoubleLists.unmodifiable((DoubleList)DoubleArrayList.wrap(new double[] { 0.0D }));
  
  private final double[] result;
  
  private final int[] firstIndices;
  
  private final int[] secondIndices;
  
  private final int resultLength;
  
  public IndirectMerger(DoubleList first, DoubleList second, boolean firstOnlyMatters, boolean secondOnlyMatters) {
    double lastValue = Double.NaN;
    int firstSize = first.size();
    int secondSize = second.size();
    int capacity = firstSize + secondSize;
    this.result = new double[capacity];
    this.firstIndices = new int[capacity];
    this.secondIndices = new int[capacity];
    boolean canSkipFirst = !firstOnlyMatters;
    boolean canSkipSecond = !secondOnlyMatters;
    int resultIndex = 0;
    int firstIndex = 0;
    int secondIndex = 0;
    while (true) {
      boolean ranOutOfFirst = (firstIndex >= firstSize);
      boolean ranOutOfSecond = (secondIndex >= secondSize);
      if (ranOutOfFirst && ranOutOfSecond)
        break; 
      boolean choseFirst = (!ranOutOfFirst && (ranOutOfSecond || first.getDouble(firstIndex) < second.getDouble(secondIndex) + 1.0E-7D));
      if (choseFirst) {
        firstIndex++;
        if (canSkipFirst && (secondIndex == 0 || ranOutOfSecond))
          continue; 
      } else {
        secondIndex++;
        if (canSkipSecond && (firstIndex == 0 || ranOutOfFirst))
          continue; 
      } 
      int currentFirstIndex = firstIndex - 1;
      int currentSecondIndex = secondIndex - 1;
      double nextValue = choseFirst ? first.getDouble(currentFirstIndex) : second.getDouble(currentSecondIndex);
      if (lastValue < nextValue - 1.0E-7D) {
        this.firstIndices[resultIndex] = currentFirstIndex;
        this.secondIndices[resultIndex] = currentSecondIndex;
        this.result[resultIndex] = nextValue;
        resultIndex++;
        lastValue = nextValue;
        continue;
      } 
      this.firstIndices[resultIndex - 1] = currentFirstIndex;
      this.secondIndices[resultIndex - 1] = currentSecondIndex;
    } 
    this.resultLength = Math.max(1, resultIndex);
  }
  
  public boolean forMergedIndexes(IndexMerger.IndexConsumer consumer) {
    int length = this.resultLength - 1;
    for (int i = 0; i < length; i++) {
      if (!consumer.merge(this.firstIndices[i], this.secondIndices[i], i))
        return false; 
    } 
    return true;
  }
  
  public int size() {
    return this.resultLength;
  }
  
  public DoubleList getList() {
    return (this.resultLength <= 1) ? EMPTY : (DoubleList)DoubleArrayList.wrap(this.result, this.resultLength);
  }
}
