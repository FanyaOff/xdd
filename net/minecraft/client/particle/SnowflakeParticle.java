package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class SnowflakeParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  protected SnowflakeParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
    super(level, x, y, z, sprites.first());
    this.gravity = 0.225F;
    this.friction = 1.0F;
    this.sprites = sprites;
    this.xd = xa + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.05F);
    this.yd = ya + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.05F);
    this.zd = za + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.05F);
    this.quadSize = 0.1F * (this.random.nextFloat() * this.random.nextFloat() * 1.0F + 1.0F);
    this.lifetime = (int)(16.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D)) + 2;
    setSpriteFromAge(sprites);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public void tick() {
    super.tick();
    setSpriteFromAge(this.sprites);
    this.xd *= 0.949999988079071D;
    this.yd *= 0.8999999761581421D;
    this.zd *= 0.949999988079071D;
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      SnowflakeParticle snowflakeParticle = new SnowflakeParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
      snowflakeParticle.setColor(0.923F, 0.964F, 0.999F);
      return snowflakeParticle;
    }
  }
}
