package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class FallingLeavesParticle extends SingleQuadParticle {
  private static final float ACCELERATION_SCALE = 0.0025F;
  
  private static final int INITIAL_LIFETIME = 300;
  
  private static final int CURVE_ENDPOINT_TIME = 300;
  
  private float rotSpeed;
  
  private final float spinAcceleration;
  
  private final float windBig;
  
  private final boolean swirl;
  
  private final boolean flowAway;
  
  private final double xaFlowScale;
  
  private final double zaFlowScale;
  
  private final double swirlPeriod;
  
  protected FallingLeavesParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite, float fallAcceleration, float sideAcceleration, boolean swirl, boolean flowAway, float scale, float startVelocity) {
    super(level, x, y, z, sprite);
    this.rotSpeed = (float)Math.toRadians(this.random.nextBoolean() ? -30.0D : 30.0D);
    this.spinAcceleration = (float)Math.toRadians(this.random.nextBoolean() ? -5.0D : 5.0D);
    this.windBig = sideAcceleration;
    this.swirl = swirl;
    this.flowAway = flowAway;
    this.lifetime = 300;
    this.gravity = fallAcceleration * 1.2F * 0.0025F;
    float size = scale * (this.random.nextBoolean() ? 0.05F : 0.075F);
    this.quadSize = size;
    setSize(size, size);
    this.friction = 1.0F;
    this.yd = (double)-startVelocity;
    float particleRandom = this.random.nextFloat();
    this.xaFlowScale = Math.cos(Math.toRadians((double)(particleRandom * 60.0F))) * (double)this.windBig;
    this.zaFlowScale = Math.sin(Math.toRadians((double)(particleRandom * 60.0F))) * (double)this.windBig;
    this.swirlPeriod = Math.toRadians((double)(1000.0F + particleRandom * 3000.0F));
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.lifetime-- <= 0)
      remove(); 
    if (this.removed)
      return; 
    float aliveTicks = (float)(300 - this.lifetime);
    float relativeAge = Math.min(aliveTicks / 300.0F, 1.0F);
    double xa = 0.0D;
    double za = 0.0D;
    if (this.flowAway) {
      xa += this.xaFlowScale * Math.pow((double)relativeAge, 1.25D);
      za += this.zaFlowScale * Math.pow((double)relativeAge, 1.25D);
    } 
    if (this.swirl) {
      xa += (double)relativeAge * Math.cos((double)relativeAge * this.swirlPeriod) * (double)this.windBig;
      za += (double)relativeAge * Math.sin((double)relativeAge * this.swirlPeriod) * (double)this.windBig;
    } 
    this.xd += xa * 0.0024999999441206455D;
    this.zd += za * 0.0024999999441206455D;
    this.yd -= (double)this.gravity;
    this.rotSpeed += this.spinAcceleration / 20.0F;
    this.oRoll = this.roll;
    this.roll += this.rotSpeed / 20.0F;
    move(this.xd, this.yd, this.zd);
    if (this.onGround || (this.lifetime < 299 && (this.xd == 0.0D || this.zd == 0.0D)))
      remove(); 
    if (this.removed)
      return; 
    this.xd *= (double)this.friction;
    this.yd *= (double)this.friction;
    this.zd *= (double)this.friction;
  }
  
  public static class CherryProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public CherryProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new FallingLeavesParticle(level, x, y, z, this.sprites.get(random), 0.25F, 2.0F, false, true, 1.0F, 0.0F);
    }
  }
  
  public static class PaleOakProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public PaleOakProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new FallingLeavesParticle(level, x, y, z, this.sprites.get(random), 0.07F, 10.0F, true, false, 2.0F, 0.021F);
    }
  }
  
  public static class TintedLeavesProvider implements ParticleProvider<ColorParticleOption> {
    private final SpriteSet sprites;
    
    public TintedLeavesProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      FallingLeavesParticle particle = new FallingLeavesParticle(level, x, y, z, this.sprites.get(random), 0.07F, 10.0F, true, false, 2.0F, 0.021F);
      particle.setColor(options.getRed(), options.getGreen(), options.getBlue());
      return particle;
    }
  }
}
