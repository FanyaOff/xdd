package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class FlameParticle extends RisingParticle {
  private FlameParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
    super(level, x, y, z, xd, yd, zd, sprite);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public void move(double xa, double ya, double za) {
    setBoundingBox(getBoundingBox().move(xa, ya, za));
    setLocationFromBoundingbox();
  }
  
  public float getQuadSize(float a) {
    float s = ((float)this.age + a) / (float)this.lifetime;
    return this.quadSize * (1.0F - s * s * 0.5F);
  }
  
  public int getLightCoords(float a) {
    return LightCoordsUtil.addSmoothBlockEmission(super.getLightCoords(a), ((float)this.age + a) / (float)this.lifetime);
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      FlameParticle particle = new FlameParticle(level, x, y, z, xAux, yAux, zAux, this.sprite.get(random));
      return particle;
    }
  }
  
  public static class SmallFlameProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public SmallFlameProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      FlameParticle particle = new FlameParticle(level, x, y, z, xAux, yAux, zAux, this.sprite.get(random));
      particle.scale(0.5F);
      return particle;
    }
  }
}
