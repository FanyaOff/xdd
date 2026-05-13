package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class NoxiousGasParticle extends BaseAshSmokeParticle {
  private final float fadeOutStartingPoint;
  
  protected NoxiousGasParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, float scale, SpriteSet sprites) {
    super(level, x, y, z, 0.1F, 0.1F, 0.1F, xa, ya, za, scale, sprites, 0.3F, 5, -0.02F, true);
    this.rCol = 1.0F;
    this.gCol = 1.0F;
    this.bCol = 1.0F;
    this.lifetime = (int)(6.0D / ((double)this.random.nextFloat() * 0.5D + 0.5D) * (double)scale);
    this.fadeOutStartingPoint = (float)this.lifetime / 2.0F;
  }
  
  public void tick() {
    super.tick();
    if ((float)this.age > this.fadeOutStartingPoint) {
      float framesSinceFadeOutStart = (float)this.age - this.fadeOutStartingPoint;
      setAlpha(((float)this.lifetime - framesSinceFadeOutStart) / (float)this.lifetime);
    } 
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.TRANSLUCENT;
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new NoxiousGasParticle(level, x, y, z, xAux, yAux, zAux, 3.0F, this.sprites);
    }
  }
}
