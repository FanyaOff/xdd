package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ScalableParticleOptionsBase;
import net.minecraft.util.Mth;

public class DustParticleBase<T extends ScalableParticleOptionsBase> extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  protected DustParticleBase(ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, T options, SpriteSet sprites) {
    super(level, x, y, z, xAux, yAux, zAux, sprites.first());
    this.friction = 0.96F;
    this.speedUpWhenYMotionIsBlocked = true;
    this.sprites = sprites;
    this.xd *= 0.10000000149011612D;
    this.yd *= 0.10000000149011612D;
    this.zd *= 0.10000000149011612D;
    this.quadSize *= 0.75F * options.getScale();
    int baseLifetime = (int)(8.0D / (this.random.nextDouble() * 0.8D + 0.2D));
    this.lifetime = (int)Math.max((float)baseLifetime * options.getScale(), 1.0F);
    setSpriteFromAge(sprites);
  }
  
  protected float randomizeColor(float color, float baseFactor) {
    return (this.random.nextFloat() * 0.2F + 0.8F) * color * baseFactor;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public float getQuadSize(float a) {
    return this.quadSize * Mth.clamp(((float)this.age + a) / (float)this.lifetime * 32.0F, 0.0F, 1.0F);
  }
  
  public void tick() {
    super.tick();
    setSpriteFromAge(this.sprites);
  }
}
