package net.minecraft.world.level.levelgen.synth;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class SimplexNoise {
  protected static final int[][] GRADIENT = new int[][] { 
      new int[] { 1, 1, 0 }, new int[] { -1, 1, 0 }, new int[] { 1, -1, 0 }, new int[] { -1, -1, 0 }, new int[] { 1, 0, 1 }, new int[] { -1, 0, 1 }, new int[] { 1, 0, -1 }, new int[] { -1, 0, -1 }, new int[] { 0, 1, 1 }, new int[] { 0, -1, 1 }, 
      new int[] { 0, 1, -1 }, new int[] { 0, -1, -1 }, new int[] { 1, 1, 0 }, new int[] { 0, -1, 1 }, new int[] { -1, 1, 0 }, new int[] { 0, -1, -1 } };
  
  private static final double SQRT_3 = Math.sqrt(3.0D);
  
  private static final double F2 = 0.5D * (SQRT_3 - 1.0D);
  
  private static final double G2 = (3.0D - SQRT_3) / 6.0D;
  
  private final int[] p = new int[512];
  
  public final double xo;
  
  public final double yo;
  
  public final double zo;
  
  public SimplexNoise(RandomSource random) {
    this.xo = random.nextDouble() * 256.0D;
    this.yo = random.nextDouble() * 256.0D;
    this.zo = random.nextDouble() * 256.0D;
    for (int j = 0; j < 256; j++)
      this.p[j] = j; 
    for (int i = 0; i < 256; i++) {
      int offset = random.nextInt(256 - i);
      int tmp = this.p[i];
      this.p[i] = this.p[offset + i];
      this.p[offset + i] = tmp;
    } 
  }
  
  private int p(int x) {
    return this.p[x & 0xFF];
  }
  
  protected static double dot(int[] g, double x, double y, double z) {
    return (double)g[0] * x + (double)g[1] * y + (double)g[2] * z;
  }
  
  private double getCornerNoise3D(int index, double x, double y, double z, double base) {
    double n0;
    double t0 = base - x * x - y * y - z * z;
    if (t0 < 0.0D) {
      n0 = 0.0D;
    } else {
      t0 *= t0;
      n0 = t0 * t0 * dot(GRADIENT[index], x, y, z);
    } 
    return n0;
  }
  
  public double getValue(double xin, double yin) {
    int i1, j1;
    double s = (xin + yin) * F2;
    int i = Mth.floor(xin + s);
    int j = Mth.floor(yin + s);
    double t = (double)(i + j) * G2;
    double X0 = (double)i - t;
    double Y0 = (double)j - t;
    double x0 = xin - X0;
    double y0 = yin - Y0;
    if (x0 > y0) {
      i1 = 1;
      j1 = 0;
    } else {
      i1 = 0;
      j1 = 1;
    } 
    double x1 = x0 - (double)i1 + G2;
    double y1 = y0 - (double)j1 + G2;
    double x2 = x0 - 1.0D + 2.0D * G2;
    double y2 = y0 - 1.0D + 2.0D * G2;
    int ii = i & 0xFF;
    int jj = j & 0xFF;
    int gi0 = p(ii + p(jj)) % 12;
    int gi1 = p(ii + i1 + p(jj + j1)) % 12;
    int gi2 = p(ii + 1 + p(jj + 1)) % 12;
    double n0 = getCornerNoise3D(gi0, x0, y0, 0.0D, 0.5D);
    double n1 = getCornerNoise3D(gi1, x1, y1, 0.0D, 0.5D);
    double n2 = getCornerNoise3D(gi2, x2, y2, 0.0D, 0.5D);
    return 70.0D * (n0 + n1 + n2);
  }
  
  public double getValue(double xin, double yin, double zin) {
    int i1, j1, k1, i2, j2, k2;
    double F3 = 0.3333333333333333D;
    double s = (xin + yin + zin) * 0.3333333333333333D;
    int i = Mth.floor(xin + s);
    int j = Mth.floor(yin + s);
    int k = Mth.floor(zin + s);
    double G3 = 0.16666666666666666D;
    double t = (double)(i + j + k) * 0.16666666666666666D;
    double X0 = (double)i - t;
    double Y0 = (double)j - t;
    double Z0 = (double)k - t;
    double x0 = xin - X0;
    double y0 = yin - Y0;
    double z0 = zin - Z0;
    if (x0 >= y0) {
      if (y0 >= z0) {
        i1 = 1;
        j1 = 0;
        k1 = 0;
        i2 = 1;
        j2 = 1;
        k2 = 0;
      } else if (x0 >= z0) {
        i1 = 1;
        j1 = 0;
        k1 = 0;
        i2 = 1;
        j2 = 0;
        k2 = 1;
      } else {
        i1 = 0;
        j1 = 0;
        k1 = 1;
        i2 = 1;
        j2 = 0;
        k2 = 1;
      } 
    } else if (y0 < z0) {
      i1 = 0;
      j1 = 0;
      k1 = 1;
      i2 = 0;
      j2 = 1;
      k2 = 1;
    } else if (x0 < z0) {
      i1 = 0;
      j1 = 1;
      k1 = 0;
      i2 = 0;
      j2 = 1;
      k2 = 1;
    } else {
      i1 = 0;
      j1 = 1;
      k1 = 0;
      i2 = 1;
      j2 = 1;
      k2 = 0;
    } 
    double x1 = x0 - (double)i1 + 0.16666666666666666D;
    double y1 = y0 - (double)j1 + 0.16666666666666666D;
    double z1 = z0 - (double)k1 + 0.16666666666666666D;
    double x2 = x0 - (double)i2 + 0.3333333333333333D;
    double y2 = y0 - (double)j2 + 0.3333333333333333D;
    double z2 = z0 - (double)k2 + 0.3333333333333333D;
    double x3 = x0 - 1.0D + 0.5D;
    double y3 = y0 - 1.0D + 0.5D;
    double z3 = z0 - 1.0D + 0.5D;
    int ii = i & 0xFF;
    int jj = j & 0xFF;
    int kk = k & 0xFF;
    int gi0 = p(ii + p(jj + p(kk))) % 12;
    int gi1 = p(ii + i1 + p(jj + j1 + p(kk + k1))) % 12;
    int gi2 = p(ii + i2 + p(jj + j2 + p(kk + k2))) % 12;
    int gi3 = p(ii + 1 + p(jj + 1 + p(kk + 1))) % 12;
    double n0 = getCornerNoise3D(gi0, x0, y0, z0, 0.6D);
    double n1 = getCornerNoise3D(gi1, x1, y1, z1, 0.6D);
    double n2 = getCornerNoise3D(gi2, x2, y2, z2, 0.6D);
    double n3 = getCornerNoise3D(gi3, x3, y3, z3, 0.6D);
    return 32.0D * (n0 + n1 + n2 + n3);
  }
}
