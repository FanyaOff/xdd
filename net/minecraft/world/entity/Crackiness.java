package net.minecraft.world.entity;

import net.minecraft.world.item.ItemStack;

public class Crackiness {
  public enum Level {
    NONE, LOW, MEDIUM, HIGH;
  }
  
  public static final Crackiness GOLEM = new Crackiness(0.75F, 0.5F, 0.25F);
  
  public static final Crackiness WOLF_ARMOR = new Crackiness(0.95F, 0.69F, 0.32F);
  
  private final float fractionLow;
  
  private final float fractionMedium;
  
  private final float fractionHigh;
  
  private Crackiness(float fractionLow, float fractionMedium, float fractionHigh) {
    this.fractionLow = fractionLow;
    this.fractionMedium = fractionMedium;
    this.fractionHigh = fractionHigh;
  }
  
  public Level byFraction(float fraction) {
    if (fraction < this.fractionHigh)
      return Level.HIGH; 
    if (fraction < this.fractionMedium)
      return Level.MEDIUM; 
    if (fraction < this.fractionLow)
      return Level.LOW; 
    return Level.NONE;
  }
  
  public Level byDamage(ItemStack item) {
    if (!item.isDamageableItem())
      return Level.NONE; 
    return byDamage(item.getDamageValue(), item.getMaxDamage());
  }
  
  public Level byDamage(int damage, int maxDamage) {
    return byFraction((float)(maxDamage - damage) / (float)maxDamage);
  }
}
