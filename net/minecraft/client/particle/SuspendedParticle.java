package net.minecraft.client.particle;

import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class SuspendedParticle extends SingleQuadParticle {
  private SuspendedParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y - 0.125D, z, sprite);
    setSize(0.01F, 0.01F);
    this.quadSize *= this.random.nextFloat() * 0.6F + 0.2F;
    this.lifetime = (int)(16.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
    this.hasPhysics = false;
    this.friction = 1.0F;
    this.gravity = 0.0F;
  }
  
  private SuspendedParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
    super(level, x, y - 0.125D, z, xd, yd, zd, sprite);
    setSize(0.01F, 0.01F);
    this.quadSize *= this.random.nextFloat() * 0.6F + 0.6F;
    this.lifetime = (int)(16.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
    this.hasPhysics = false;
    this.friction = 1.0F;
    this.gravity = 0.0F;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public static class UnderwaterProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public UnderwaterProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      SuspendedParticle particle = new SuspendedParticle(level, x, y, z, this.sprite.get(random));
      particle.setColor(0.4F, 0.4F, 0.7F);
      return particle;
    }
  }
  
  public static class SporeBlossomAirProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public SporeBlossomAirProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      SuspendedParticle particle = new SuspendedParticle(this, level, x, y, z, 0.0D, -0.800000011920929D, 0.0D, this.sprite.get(random)) {
          public Optional<ParticleLimit> getParticleLimit() {
            return Optional.of(ParticleLimit.SPORE_BLOSSOM);
          }
        };
      particle.lifetime = Mth.randomBetweenInclusive(random, 500, 1000);
      particle.gravity = 0.01F;
      particle.setColor(0.32F, 0.5F, 0.22F);
      return particle;
    }
  }
  
  public static class CrimsonSporeProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public CrimsonSporeProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      double xa = random.nextGaussian() * 9.999999974752427E-7D;
      double ya = random.nextGaussian() * 9.999999747378752E-5D;
      double za = random.nextGaussian() * 9.999999974752427E-7D;
      SuspendedParticle particle = new SuspendedParticle(level, x, y, z, xa, ya, za, this.sprite.get(random));
      particle.setColor(0.9F, 0.4F, 0.5F);
      return particle;
    }
  }
  
  public static class WarpedSporeProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public WarpedSporeProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      double ya = (double)random.nextFloat() * -1.9D * (double)random.nextFloat() * 0.1D;
      SuspendedParticle particle = new SuspendedParticle(level, x, y, z, 0.0D, ya, 0.0D, this.sprite.get(random));
      particle.setColor(0.1F, 0.1F, 0.3F);
      particle.setSize(0.001F, 0.001F);
      return particle;
    }
  }
}
