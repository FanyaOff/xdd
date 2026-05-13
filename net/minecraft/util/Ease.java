package net.minecraft.util;

public class Ease {
  public static float inBack(float x) {
    float c1 = 1.70158F;
    float c3 = 2.70158F;
    return Mth.square(x) * (2.70158F * x - 1.70158F);
  }
  
  public static float inBounce(float x) {
    return 1.0F - outBounce(1.0F - x);
  }
  
  public static float inCubic(float x) {
    return Mth.cube(x);
  }
  
  public static float inElastic(float x) {
    if (x == 0.0F)
      return 0.0F; 
    if (x == 1.0F)
      return 1.0F; 
    float c4 = 2.0943952F;
    return (float)(-Math.pow(2.0D, 10.0D * (double)x - 10.0D) * Math.sin(((double)x * 10.0D - 10.75D) * 2.094395160675049D));
  }
  
  public static float inExpo(float x) {
    return (x == 0.0F) ? 0.0F : (float)Math.pow(2.0D, 10.0D * (double)x - 10.0D);
  }
  
  public static float inQuart(float x) {
    return Mth.square(Mth.square(x));
  }
  
  public static float inQuint(float x) {
    return Mth.square(Mth.square(x)) * x;
  }
  
  public static float inSine(float x) {
    return 1.0F - Mth.cos((double)(x * 1.5707964F));
  }
  
  public static float inOutBounce(float x) {
    if (x < 0.5F)
      return (1.0F - outBounce(1.0F - 2.0F * x)) / 2.0F; 
    return (1.0F + outBounce(2.0F * x - 1.0F)) / 2.0F;
  }
  
  public static float inOutCirc(float x) {
    if (x < 0.5F)
      return (float)((1.0D - Math.sqrt(1.0D - Math.pow(2.0D * (double)x, 2.0D))) / 2.0D); 
    return (float)((Math.sqrt(1.0D - Math.pow(-2.0D * (double)x + 2.0D, 2.0D)) + 1.0D) / 2.0D);
  }
  
  public static float inOutCubic(float x) {
    if (x < 0.5F)
      return 4.0F * Mth.cube(x); 
    return (float)(1.0D - Math.pow(-2.0D * (double)x + 2.0D, 3.0D) / 2.0D);
  }
  
  public static float inOutQuad(float x) {
    if (x < 0.5F)
      return 2.0F * Mth.square(x); 
    return (float)(1.0D - Math.pow(-2.0D * (double)x + 2.0D, 2.0D) / 2.0D);
  }
  
  public static float inOutQuart(float x) {
    if (x < 0.5F)
      return 8.0F * Mth.square(Mth.square(x)); 
    return (float)(1.0D - Math.pow(-2.0D * (double)x + 2.0D, 4.0D) / 2.0D);
  }
  
  public static float inOutQuint(float x) {
    if ((double)x < 0.5D)
      return 16.0F * x * x * x * x * x; 
    return (float)(1.0D - Math.pow(-2.0D * (double)x + 2.0D, 5.0D) / 2.0D);
  }
  
  public static float outBounce(float x) {
    float n1 = 7.5625F;
    float d1 = 2.75F;
    if (x < 0.36363637F)
      return 7.5625F * Mth.square(x); 
    if (x < 0.72727275F)
      return 7.5625F * Mth.square(x - 0.54545456F) + 0.75F; 
    if ((double)x < 0.9090909090909091D)
      return 7.5625F * Mth.square(x - 0.8181818F) + 0.9375F; 
    return 7.5625F * Mth.square(x - 0.95454544F) + 0.984375F;
  }
  
  public static float outElastic(float x) {
    float c4 = 2.0943952F;
    if (x == 0.0F)
      return 0.0F; 
    if (x == 1.0F)
      return 1.0F; 
    return (float)(Math.pow(2.0D, -10.0D * (double)x) * Math.sin(((double)x * 10.0D - 0.75D) * 2.094395160675049D) + 1.0D);
  }
  
  public static float outExpo(float x) {
    if (x == 1.0F)
      return 1.0F; 
    return 1.0F - (float)Math.pow(2.0D, -10.0D * (double)x);
  }
  
  public static float outQuad(float x) {
    return 1.0F - Mth.square(1.0F - x);
  }
  
  public static float outQuint(float x) {
    return 1.0F - (float)Math.pow(1.0D - (double)x, 5.0D);
  }
  
  public static float outSine(float x) {
    return Mth.sin((double)(x * 1.5707964F));
  }
  
  public static float inOutSine(float x) {
    return -(Mth.cos((double)(3.1415927F * x)) - 1.0F) / 2.0F;
  }
  
  public static float outBack(float x) {
    float c1 = 1.70158F;
    float c3 = 2.70158F;
    return 1.0F + 2.70158F * Mth.cube(x - 1.0F) + 1.70158F * Mth.square(x - 1.0F);
  }
  
  public static float outQuart(float x) {
    return 1.0F - Mth.square(Mth.square(1.0F - x));
  }
  
  public static float outCubic(float x) {
    return 1.0F - Mth.cube(1.0F - x);
  }
  
  public static float inOutExpo(float x) {
    if (x < 0.5F)
      return (x == 0.0F) ? 0.0F : (float)(Math.pow(2.0D, 20.0D * (double)x - 10.0D) / 2.0D); 
    return (x == 1.0F) ? 1.0F : (float)((2.0D - Math.pow(2.0D, -20.0D * (double)x + 10.0D)) / 2.0D);
  }
  
  public static float inQuad(float x) {
    return x * x;
  }
  
  public static float outCirc(float x) {
    return (float)Math.sqrt((double)(1.0F - Mth.square(x - 1.0F)));
  }
  
  public static float inOutElastic(float x) {
    float c5 = 1.3962635F;
    if (x == 0.0F)
      return 0.0F; 
    if (x == 1.0F)
      return 1.0F; 
    double sin = Math.sin((20.0D * (double)x - 11.125D) * 1.3962634801864624D);
    if (x < 0.5F)
      return (float)(-(Math.pow(2.0D, 20.0D * (double)x - 10.0D) * sin) / 2.0D); 
    return (float)(Math.pow(2.0D, -20.0D * (double)x + 10.0D) * sin / 2.0D + 1.0D);
  }
  
  public static float inCirc(float x) {
    return (float)-Math.sqrt((double)(1.0F - x * x)) + 1.0F;
  }
  
  public static float inOutBack(float x) {
    float c1 = 1.70158F;
    float c2 = 2.5949094F;
    if (x < 0.5F)
      return 4.0F * x * x * (7.189819F * x - 2.5949094F) / 2.0F; 
    float dt = 2.0F * x - 2.0F;
    return (dt * dt * (3.5949094F * dt + 2.5949094F) + 2.0F) / 2.0F;
  }
}
