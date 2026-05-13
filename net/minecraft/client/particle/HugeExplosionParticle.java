package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class HugeExplosionParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  protected HugeExplosionParticle(ClientLevel level, double x, double y, double z, double size, SpriteSet sprites) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprites.first());
    this.lifetime = 6 + this.random.nextInt(4);
    float col = this.random.nextFloat() * 0.6F + 0.4F;
    this.rCol = col;
    this.gCol = col;
    this.bCol = col;
    this.quadSize = 2.0F * (1.0F - (float)size * 0.5F);
    this.sprites = sprites;
    setSpriteFromAge(sprites);
  }
  
  public int getLightCoords(float a) {
    return 15728880;
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.age++ >= this.lifetime) {
      remove();
      return;
    } 
    setSpriteFromAge(this.sprites);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new HugeExplosionParticle(level, x, y, z, xAux, this.sprites);
    }
  }
}
