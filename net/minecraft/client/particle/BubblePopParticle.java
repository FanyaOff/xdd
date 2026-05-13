package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class BubblePopParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  private BubblePopParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
    super(level, x, y, z, sprites.first());
    this.sprites = sprites;
    this.lifetime = 4;
    this.gravity = 0.008F;
    this.xd = xa;
    this.yd = ya;
    this.zd = za;
    setSpriteFromAge(sprites);
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.age++ >= this.lifetime) {
      remove();
      return;
    } 
    this.yd -= (double)this.gravity;
    move(this.xd, this.yd, this.zd);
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
      return new BubblePopParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
    }
  }
}
