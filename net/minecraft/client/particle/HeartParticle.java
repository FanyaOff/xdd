package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class HeartParticle extends SingleQuadParticle {
  private HeartParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprite);
    this.speedUpWhenYMotionIsBlocked = true;
    this.friction = 0.86F;
    this.xd *= 0.009999999776482582D;
    this.yd *= 0.009999999776482582D;
    this.zd *= 0.009999999776482582D;
    this.yd += 0.1D;
    this.quadSize *= 1.5F;
    this.lifetime = 16;
    this.hasPhysics = false;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public float getQuadSize(float a) {
    return this.quadSize * Mth.clamp(((float)this.age + a) / (float)this.lifetime * 32.0F, 0.0F, 1.0F);
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      HeartParticle particle = new HeartParticle(level, x, y, z, this.sprite.get(random));
      return particle;
    }
  }
  
  public static class AngryVillagerProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public AngryVillagerProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      HeartParticle particle = new HeartParticle(level, x, y + 0.5D, z, this.sprite.get(random));
      particle.setColor(1.0F, 1.0F, 1.0F);
      return particle;
    }
  }
}
