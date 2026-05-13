package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class DragonBreathParticle extends SingleQuadParticle {
  private static final int COLOR_MIN = 11993298;
  
  private static final int COLOR_MAX = 14614777;
  
  private static final float COLOR_MIN_RED = 0.7176471F;
  
  private static final float COLOR_MIN_GREEN = 0.0F;
  
  private static final float COLOR_MIN_BLUE = 0.8235294F;
  
  private static final float COLOR_MAX_RED = 0.8745098F;
  
  private static final float COLOR_MAX_GREEN = 0.0F;
  
  private static final float COLOR_MAX_BLUE = 0.9764706F;
  
  private boolean hasHitGround;
  
  private final SpriteSet sprites;
  
  private DragonBreathParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites) {
    super(level, x, y, z, sprites.first());
    this.friction = 0.96F;
    this.xd = xa;
    this.yd = ya;
    this.zd = za;
    this.rCol = Mth.nextFloat(this.random, 0.7176471F, 0.8745098F);
    this.gCol = Mth.nextFloat(this.random, 0.0F, 0.0F);
    this.bCol = Mth.nextFloat(this.random, 0.8235294F, 0.9764706F);
    this.quadSize *= 0.75F;
    this.lifetime = (int)(20.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
    this.hasHitGround = false;
    this.hasPhysics = false;
    this.sprites = sprites;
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
    setSpriteFromAge(this.sprites);
    if (this.onGround) {
      this.yd = 0.0D;
      this.hasHitGround = true;
    } 
    if (this.hasHitGround)
      this.yd += 0.002D; 
    move(this.xd, this.yd, this.zd);
    if (this.y == this.yo) {
      this.xd *= 1.1D;
      this.zd *= 1.1D;
    } 
    this.xd *= (double)this.friction;
    this.zd *= (double)this.friction;
    if (this.hasHitGround)
      this.yd *= (double)this.friction; 
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public float getQuadSize(float a) {
    return this.quadSize * Mth.clamp(((float)this.age + a) / (float)this.lifetime * 32.0F, 0.0F, 1.0F);
  }
  
  public static class Provider implements ParticleProvider<PowerParticleOption> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(PowerParticleOption options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DragonBreathParticle particle = new DragonBreathParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
      particle.setPower(options.getPower());
      return particle;
    }
  }
}
