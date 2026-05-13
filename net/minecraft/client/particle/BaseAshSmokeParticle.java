package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

public abstract class BaseAshSmokeParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  protected BaseAshSmokeParticle(ClientLevel level, double x, double y, double z, float dirX, float dirY, float dirZ, double xa, double ya, double za, float scale, SpriteSet sprites, float colorRandom, int maxLifetime, float gravity, boolean hasPhysics) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprites.first());
    this.friction = 0.96F;
    this.gravity = gravity;
    this.speedUpWhenYMotionIsBlocked = true;
    this.sprites = sprites;
    this.xd *= (double)dirX;
    this.yd *= (double)dirY;
    this.zd *= (double)dirZ;
    this.xd += xa;
    this.yd += ya;
    this.zd += za;
    float col = this.random.nextFloat() * colorRandom;
    this.rCol = col;
    this.gCol = col;
    this.bCol = col;
    this.quadSize *= 0.75F * scale;
    this.lifetime = (int)((double)maxLifetime / ((double)this.random.nextFloat() * 0.8D + 0.2D) * (double)scale);
    this.lifetime = Math.max(this.lifetime, 1);
    setSpriteFromAge(sprites);
    this.hasPhysics = hasPhysics;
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
