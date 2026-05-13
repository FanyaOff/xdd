package net.minecraft.core;

public enum AxisCycle {
  NONE {
    public int cycle(int x, int y, int z, Direction.Axis axis) {
      return axis.choose(x, y, z);
    }
    
    public double cycle(double x, double y, double z, Direction.Axis axis) {
      return axis.choose(x, y, z);
    }
    
    public Direction.Axis cycle(Direction.Axis axis) {
      return axis;
    }
    
    public AxisCycle inverse() {
      return this;
    }
  },
  FORWARD {
    public int cycle(int x, int y, int z, Direction.Axis axis) {
      return axis.choose(z, x, y);
    }
    
    public double cycle(double x, double y, double z, Direction.Axis axis) {
      return axis.choose(z, x, y);
    }
    
    public Direction.Axis cycle(Direction.Axis axis) {
      return AXIS_VALUES[Math.floorMod(axis.ordinal() + 1, 3)];
    }
    
    public AxisCycle inverse() {
      return BACKWARD;
    }
  },
  BACKWARD {
    public int cycle(int x, int y, int z, Direction.Axis axis) {
      return axis.choose(y, z, x);
    }
    
    public double cycle(double x, double y, double z, Direction.Axis axis) {
      return axis.choose(y, z, x);
    }
    
    public Direction.Axis cycle(Direction.Axis axis) {
      return AXIS_VALUES[Math.floorMod(axis.ordinal() - 1, 3)];
    }
    
    public AxisCycle inverse() {
      return FORWARD;
    }
  };
  
  public static final Direction.Axis[] AXIS_VALUES = Direction.Axis.values();
  
  public static final AxisCycle[] VALUES = values();
  
  public static AxisCycle between(Direction.Axis from, Direction.Axis to) {
    return VALUES[Math.floorMod(to.ordinal() - from.ordinal(), 3)];
  }
  
  public abstract int cycle(int paramInt1, int paramInt2, int paramInt3, Direction.Axis paramAxis);
  
  public abstract double cycle(double paramDouble1, double paramDouble2, double paramDouble3, Direction.Axis paramAxis);
  
  public abstract Direction.Axis cycle(Direction.Axis paramAxis);
  
  public abstract AxisCycle inverse();
}
