package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class CritParticle extends SingleQuadParticle {
  private CritParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, TextureAtlasSprite sprite) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprite);
    this.friction = 0.7F;
    this.gravity = 0.5F;
    this.xd *= 0.10000000149011612D;
    this.yd *= 0.10000000149011612D;
    this.zd *= 0.10000000149011612D;
    this.xd += xa * 0.4D;
    this.yd += ya * 0.4D;
    this.zd += za * 0.4D;
    float col = this.random.nextFloat() * 0.3F + 0.6F;
    this.rCol = col;
    this.gCol = col;
    this.bCol = col;
    this.quadSize *= 0.75F;
    this.lifetime = Math.max((int)(6.0D / ((double)this.random.nextFloat() * 0.8D + 0.6D)), 1);
    this.hasPhysics = false;
    tick();
  }
  
  public float getQuadSize(float a) {
    return this.quadSize * Mth.clamp(((float)this.age + a) / (float)this.lifetime * 32.0F, 0.0F, 1.0F);
  }
  
  public void tick() {
    super.tick();
    this.gCol *= 0.96F;
    this.bCol *= 0.9F;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      CritParticle particle = new CritParticle(level, x, y, z, xAux, yAux, zAux, this.sprite.get(random));
      return particle;
    }
  }
  
  public static class MagicProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public MagicProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      CritParticle particle = new CritParticle(level, x, y, z, xAux, yAux, zAux, this.sprite.get(random));
      particle.rCol *= 0.3F;
      particle.gCol *= 0.8F;
      return particle;
    }
  }
  
  public static class DamageIndicatorProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public DamageIndicatorProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      CritParticle particle = new CritParticle(level, x, y, z, xAux, yAux + 1.0D, zAux, this.sprite.get(random));
      particle.setLifetime(20);
      return particle;
    }
  }
}
