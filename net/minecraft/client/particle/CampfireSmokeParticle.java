package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class CampfireSmokeParticle extends SingleQuadParticle {
  private CampfireSmokeParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, boolean isSignalFire, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    scale(3.0F);
    setSize(0.25F, 0.25F);
    if (isSignalFire) {
      this.lifetime = this.random.nextInt(50) + 280;
    } else {
      this.lifetime = this.random.nextInt(50) + 80;
    } 
    this.gravity = 3.0E-6F;
    this.xd = xa;
    this.yd = ya + (double)(this.random.nextFloat() / 500.0F);
    this.zd = za;
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.age++ >= this.lifetime || this.alpha <= 0.0F) {
      remove();
      return;
    } 
    this.xd += (double)(this.random.nextFloat() / 5000.0F * (float)(this.random.nextBoolean() ? true : -1));
    this.zd += (double)(this.random.nextFloat() / 5000.0F * (float)(this.random.nextBoolean() ? true : -1));
    this.yd -= (double)this.gravity;
    move(this.xd, this.yd, this.zd);
    if (this.age >= this.lifetime - 60 && this.alpha > 0.01F)
      this.alpha -= 0.015F; 
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.TRANSLUCENT;
  }
  
  public static class CosyProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public CosyProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      CampfireSmokeParticle particle = new CampfireSmokeParticle(level, x, y, z, xAux, yAux, zAux, false, this.sprites.get(random));
      particle.setAlpha(0.9F);
      return particle;
    }
  }
  
  public static class SignalProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public SignalProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      CampfireSmokeParticle particle = new CampfireSmokeParticle(level, x, y, z, xAux, yAux, zAux, true, this.sprites.get(random));
      particle.setAlpha(0.95F);
      return particle;
    }
  }
}
