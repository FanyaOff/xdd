package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class GlowParticle extends SingleQuadParticle {
  private final SpriteSet sprites;
  
  private GlowParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
    super(level, x, y, z, xa, ya, za, sprites.first());
    this.friction = 0.96F;
    this.speedUpWhenYMotionIsBlocked = true;
    this.sprites = sprites;
    this.quadSize *= 0.75F;
    this.hasPhysics = false;
    setSpriteFromAge(sprites);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public int getLightCoords(float a) {
    return LightCoordsUtil.addSmoothBlockEmission(super.getLightCoords(a), ((float)this.age + a) / (float)this.lifetime);
  }
  
  public void tick() {
    super.tick();
    setSpriteFromAge(this.sprites);
  }
  
  public static class GlowSquidProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public GlowSquidProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      GlowParticle glowParticle = new GlowParticle(level, x, y, z, 0.5D - random.nextDouble(), yAux, 0.5D - random.nextDouble(), this.sprite);
      if (random.nextBoolean()) {
        glowParticle.setColor(0.6F, 1.0F, 0.8F);
      } else {
        glowParticle.setColor(0.08F, 0.4F, 0.4F);
      } 
      glowParticle.yd *= 0.20000000298023224D;
      if (xAux == 0.0D && zAux == 0.0D) {
        glowParticle.xd *= 0.10000000149011612D;
        glowParticle.zd *= 0.10000000149011612D;
      } 
      glowParticle.setLifetime((int)(8.0D / (random.nextDouble() * 0.8D + 0.2D)));
      return glowParticle;
    }
  }
  
  public static class WaxOnProvider implements ParticleProvider<SimpleParticleType> {
    private static final double SPEED_FACTOR = 0.01D;
    
    private final SpriteSet sprite;
    
    public WaxOnProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      GlowParticle glowParticle = new GlowParticle(level, x, y, z, 0.0D, 0.0D, 0.0D, this.sprite);
      glowParticle.setColor(0.91F, 0.55F, 0.08F);
      glowParticle.setParticleSpeed(xAux * 0.01D / 2.0D, yAux * 0.01D, zAux * 0.01D / 2.0D);
      int minLifespan = 10;
      int maxLifespan = 40;
      glowParticle.setLifetime(random.nextInt(30) + 10);
      return glowParticle;
    }
  }
  
  public static class WaxOffProvider implements ParticleProvider<SimpleParticleType> {
    private static final double SPEED_FACTOR = 0.01D;
    
    private final SpriteSet sprite;
    
    public WaxOffProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      GlowParticle glowParticle = new GlowParticle(level, x, y, z, 0.0D, 0.0D, 0.0D, this.sprite);
      glowParticle.setColor(1.0F, 0.9F, 1.0F);
      glowParticle.setParticleSpeed(xAux * 0.01D / 2.0D, yAux * 0.01D, zAux * 0.01D / 2.0D);
      int minLifespan = 10;
      int maxLifespan = 40;
      glowParticle.setLifetime(random.nextInt(30) + 10);
      return glowParticle;
    }
  }
  
  public static class ElectricSparkProvider implements ParticleProvider<SimpleParticleType> {
    private static final double SPEED_FACTOR = 0.25D;
    
    private final SpriteSet sprite;
    
    public ElectricSparkProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      GlowParticle glowParticle = new GlowParticle(level, x, y, z, 0.0D, 0.0D, 0.0D, this.sprite);
      glowParticle.setColor(1.0F, 0.9F, 1.0F);
      glowParticle.setParticleSpeed(xAux * 0.25D, yAux * 0.25D, zAux * 0.25D);
      int minLifespan = 2;
      int maxLifespan = 4;
      glowParticle.setLifetime(random.nextInt(2) + 2);
      return glowParticle;
    }
  }
  
  public static class ScrapeProvider implements ParticleProvider<SimpleParticleType> {
    private static final double SPEED_FACTOR = 0.01D;
    
    private final SpriteSet sprite;
    
    public ScrapeProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      GlowParticle glowParticle = new GlowParticle(level, x, y, z, 0.0D, 0.0D, 0.0D, this.sprite);
      if (random.nextBoolean()) {
        glowParticle.setColor(0.29F, 0.58F, 0.51F);
      } else {
        glowParticle.setColor(0.43F, 0.77F, 0.62F);
      } 
      glowParticle.setParticleSpeed(xAux * 0.01D, yAux * 0.01D, zAux * 0.01D);
      int minLifespan = 10;
      int maxLifespan = 40;
      glowParticle.setLifetime(random.nextInt(30) + 10);
      return glowParticle;
    }
  }
}
