package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;

public class WhiteAshParticle extends BaseAshSmokeParticle {
  private static final int COLOR_RGB24 = 12235202;
  
  protected WhiteAshParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, float scale, SpriteSet sprites) {
    super(level, x, y, z, 0.1F, -0.1F, 0.1F, xa, ya, za, scale, sprites, 0.0F, 20, 0.0125F, false);
    this.rCol = (float)ARGB.red(12235202) / 255.0F;
    this.gCol = (float)ARGB.green(12235202) / 255.0F;
    this.bCol = (float)ARGB.blue(12235202) / 255.0F;
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      double xa = (double)random.nextFloat() * -1.9D * (double)random.nextFloat() * 0.1D;
      double ya = (double)random.nextFloat() * -0.5D * (double)random.nextFloat() * 0.1D * 5.0D;
      double za = (double)random.nextFloat() * -1.9D * (double)random.nextFloat() * 0.1D;
      return new WhiteAshParticle(level, x, y, z, xa, ya, za, 1.0F, this.sprites);
    }
  }
}
