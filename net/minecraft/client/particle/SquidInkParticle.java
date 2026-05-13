package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;

public class SquidInkParticle extends SimpleAnimatedParticle {
  private SquidInkParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, int color, SpriteSet sprites) {
    super(level, x, y, z, sprites, 0.0F);
    this.friction = 0.92F;
    this.quadSize = 0.5F;
    setAlpha(1.0F);
    setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
    this.lifetime = (int)(this.quadSize * 12.0F / (this.random.nextFloat() * 0.8F + 0.2F));
    setSpriteFromAge(sprites);
    this.hasPhysics = false;
    this.xd = xa;
    this.yd = ya;
    this.zd = za;
  }
  
  public void tick() {
    super.tick();
    if (!this.removed) {
      setSpriteFromAge(this.sprites);
      if (this.age > this.lifetime / 2)
        setAlpha(1.0F - ((float)this.age - (float)(this.lifetime / 2)) / (float)this.lifetime); 
      if (this.level.getBlockState(BlockPos.containing(this.x, this.y, this.z)).isAir())
        this.yd -= 0.007400000002235174D; 
    } 
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new SquidInkParticle(level, x, y, z, xAux, yAux, zAux, -16777216, this.sprites);
    }
  }
  
  public static class GlowInkProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public GlowInkProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new SquidInkParticle(level, x, y, z, xAux, yAux, zAux, ARGB.colorFromFloat(1.0F, 0.2F, 0.8F, 0.6F), this.sprites);
    }
  }
}
