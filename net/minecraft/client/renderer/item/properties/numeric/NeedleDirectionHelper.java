package net.minecraft.client.renderer.item.properties.numeric;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public abstract class NeedleDirectionHelper {
  private final boolean wobble;
  
  protected NeedleDirectionHelper(boolean wobble) {
    this.wobble = wobble;
  }
  
  public float get(ItemStack itemStack, ClientLevel clientLevel, ItemOwner owner, int seed) {
    if (owner == null)
      return 0.0F; 
    if (clientLevel == null) {
      Level level = owner.level();
      if (level instanceof ClientLevel) {
        ClientLevel clientLevel1 = (ClientLevel)level;
        clientLevel = clientLevel1;
      } 
    } 
    if (clientLevel == null)
      return 0.0F; 
    return calculate(itemStack, clientLevel, seed, owner);
  }
  
  protected abstract float calculate(ItemStack paramItemStack, ClientLevel paramClientLevel, int paramInt, ItemOwner paramItemOwner);
  
  protected boolean wobble() {
    return this.wobble;
  }
  
  protected Wobbler newWobbler(float factor) {
    return this.wobble ? standardWobbler(factor) : nonWobbler();
  }
  
  public static Wobbler standardWobbler(final float factor) {
    return new Wobbler() {
        private float rotation;
        
        private float deltaRotation;
        
        private long lastUpdateTick;
        
        public float rotation() {
          return this.rotation;
        }
        
        public boolean shouldUpdate(long tick) {
          return (this.lastUpdateTick != tick);
        }
        
        public void update(long tick, float targetRotation) {
          this.lastUpdateTick = tick;
          float tempDeltaRotation = Mth.positiveModulo(targetRotation - this.rotation + 0.5F, 1.0F) - 0.5F;
          this.deltaRotation += tempDeltaRotation * 0.1F;
          this.deltaRotation *= factor;
          this.rotation = Mth.positiveModulo(this.rotation + this.deltaRotation, 1.0F);
        }
      };
  }
  
  public static interface Wobbler {
    float rotation();
    
    boolean shouldUpdate(long param1Long);
    
    void update(long param1Long, float param1Float);
  }
  
  public static Wobbler nonWobbler() {
    return new Wobbler() {
        private float targetValue;
        
        public float rotation() {
          return this.targetValue;
        }
        
        public boolean shouldUpdate(long tick) {
          return true;
        }
        
        public void update(long tick, float targetRotation) {
          this.targetValue = targetRotation;
        }
      };
  }
}
