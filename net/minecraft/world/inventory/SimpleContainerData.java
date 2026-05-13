package net.minecraft.world.inventory;

public class SimpleContainerData implements ContainerData {
  private final int[] ints;
  
  public SimpleContainerData(int count) {
    this.ints = new int[count];
  }
  
  public int get(int dataId) {
    return this.ints[dataId];
  }
  
  public void set(int dataId, int value) {
    this.ints[dataId] = value;
  }
  
  public int getCount() {
    return this.ints.length;
  }
}
