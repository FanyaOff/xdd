package net.minecraft.world.level;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.core.BlockPos;

public class PotentialCalculator {
  private static class PointCharge {
    private final BlockPos pos;
    
    private final double charge;
    
    public PointCharge(BlockPos pos, double charge) {
      this.pos = pos;
      this.charge = charge;
    }
    
    public double getPotentialChange(BlockPos pos) {
      double distSqr = this.pos.distSqr(pos);
      if (distSqr == 0.0D)
        return Double.POSITIVE_INFINITY; 
      return this.charge / Math.sqrt(distSqr);
    }
  }
  
  private final List<PointCharge> charges = Lists.newArrayList();
  
  public void addCharge(BlockPos pos, double charge) {
    if (charge != 0.0D)
      this.charges.add(new PointCharge(pos, charge)); 
  }
  
  public double getPotentialEnergyChange(BlockPos pos, double charge) {
    if (charge == 0.0D)
      return 0.0D; 
    double potentialChange = 0.0D;
    for (PointCharge point : this.charges)
      potentialChange += point.getPotentialChange(pos); 
    return potentialChange * charge;
  }
}
