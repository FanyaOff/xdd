package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class WakeParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  private WakeParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprites.first());
    this.sprites = sprites;
    this.xd *= 0.30000001192092896D;
    this.yd = (double)(this.random.nextFloat() * 0.2F + 0.1F);
    this.zd *= 0.30000001192092896D;
    setSize(0.01F, 0.01F);
    this.lifetime = (int)(8.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
    setSpriteFromAge(sprites);
    this.gravity = 0.0F;
    this.xd = xa;
    this.yd = ya;
    this.zd = za;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    int life = 60 - this.lifetime;
    if (this.lifetime-- <= 0) {
      remove();
      return;
    } 
    this.yd -= (double)this.gravity;
    move(this.xd, this.yd, this.zd);
    this.xd *= 0.9800000190734863D;
    this.yd *= 0.9800000190734863D;
    this.zd *= 0.9800000190734863D;
    float size = (float)life * 0.001F;
    setSize(size, size);
    setSprite(this.sprites.get(life % 4, 4));
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new WakeParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
    }
  }
}
