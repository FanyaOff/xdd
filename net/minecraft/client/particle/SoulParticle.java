package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class SoulParticle extends RisingParticle {
  private final SpriteSet sprites;
  
  protected boolean isGlowing;
  
  private SoulParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
    super(level, x, y, z, xd, yd, zd, sprites.first());
    this.sprites = sprites;
    scale(1.5F);
    setSpriteFromAge(sprites);
  }
  
  public int getLightCoords(float a) {
    if (this.isGlowing)
      return LightCoordsUtil.withBlock(super.getLightCoords(a), 15); 
    return super.getLightCoords(a);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.TRANSLUCENT;
  }
  
  public void tick() {
    super.tick();
    setSpriteFromAge(this.sprites);
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      SoulParticle particle = new SoulParticle(level, x, y, z, xAux, yAux, zAux, this.sprite);
      particle.setAlpha(1.0F);
      return particle;
    }
  }
  
  public static class EmissiveProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public EmissiveProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      SoulParticle particle = new SoulParticle(level, x, y, z, xAux, yAux, zAux, this.sprite);
      particle.setAlpha(1.0F);
      particle.isGlowing = true;
      return particle;
    }
  }
}
