package net.minecraft.world.level;

public interface ColorMapColorUtil {
  static int get(double temp, double rain, int[] pixels, int defaultMapColor) {
    rain *= temp;
    int x = (int)((1.0D - temp) * 255.0D);
    int y = (int)((1.0D - rain) * 255.0D);
    int index = y << 8 | x;
    if (index >= pixels.length)
      return defaultMapColor; 
    return pixels[index];
  }
}
