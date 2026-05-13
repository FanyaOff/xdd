package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class EndRodParticle extends SimpleAnimatedParticle {
  private EndRodParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
    super(level, x, y, z, sprites, 0.0125F);
    this.xd = xa;
    this.yd = ya;
    this.zd = za;
    this.quadSize *= 0.75F;
    this.lifetime = 60 + this.random.nextInt(12);
    setFadeColor(15916745);
    setSpriteFromAge(sprites);
  }
  
  public void move(double xa, double ya, double za) {
    setBoundingBox(getBoundingBox().move(xa, ya, za));
    setLocationFromBoundingbox();
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new EndRodParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
    }
  }
}
