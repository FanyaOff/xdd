package net.minecraft.util.debugchart;

public class LocalSampleLogger extends AbstractSampleLogger implements SampleStorage {
  public static final int CAPACITY = 240;
  
  private final long[][] samples;
  
  private int start;
  
  private int size;
  
  public LocalSampleLogger(int dimensions) {
    this(dimensions, new long[dimensions]);
  }
  
  public LocalSampleLogger(int dimensions, long[] defaults) {
    super(dimensions, defaults);
    this.samples = new long[240][dimensions];
  }
  
  protected void useSample() {
    int nextIndex = wrapIndex(this.start + this.size);
    System.arraycopy(this.sample, 0, this.samples[nextIndex], 0, this.sample.length);
    if (this.size < 240) {
      this.size++;
    } else {
      this.start = wrapIndex(this.start + 1);
    } 
  }
  
  public int capacity() {
    return this.samples.length;
  }
  
  public int size() {
    return this.size;
  }
  
  public long get(int index) {
    return get(index, 0);
  }
  
  public long get(int index, int dimension) {
    if (index < 0 || index >= this.size)
      throw new IndexOutOfBoundsException("" + index + " out of bounds for length " + index); 
    long[] sampleArray = this.samples[wrapIndex(this.start + index)];
    if (dimension < 0 || dimension >= sampleArray.length)
      throw new IndexOutOfBoundsException("" + dimension + " out of bounds for dimensions " + dimension); 
    return sampleArray[dimension];
  }
  
  private int wrapIndex(int index) {
    return index % 240;
  }
  
  public void reset() {
    this.start = 0;
    this.size = 0;
  }
}
