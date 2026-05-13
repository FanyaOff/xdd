package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class GustParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  protected GustParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
    super(level, x, y, z, sprites.first());
    this.sprites = sprites;
    setSpriteFromAge(sprites);
    this.lifetime = 12 + this.random.nextInt(4);
    this.quadSize = 1.0F;
    setSize(1.0F, 1.0F);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public int getLightCoords(float a) {
    return 15728880;
  }
  
  public void tick() {
    if (this.age++ >= this.lifetime) {
      remove();
      return;
    } 
    setSpriteFromAge(this.sprites);
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new GustParticle(level, x, y, z, this.sprites);
    }
  }
  
  public static class SmallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public SmallProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      Particle particle = new GustParticle(level, x, y, z, this.sprites);
      particle.scale(0.15F);
      return particle;
    }
  }
}
