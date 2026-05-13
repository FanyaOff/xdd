package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class WaterCurrentDownParticle extends SingleQuadParticle {
  private float angle;
  
  private WaterCurrentDownParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    this.lifetime = (int)(this.random.nextFloat() * 60.0F) + 30;
    this.hasPhysics = false;
    this.xd = 0.0D;
    this.yd = -0.05D;
    this.zd = 0.0D;
    setSize(0.02F, 0.02F);
    this.quadSize *= this.random.nextFloat() * 0.6F + 0.2F;
    this.gravity = 0.002F;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.age++ >= this.lifetime) {
      remove();
      return;
    } 
    float radius = 0.6F;
    this.xd += (double)(0.6F * Mth.cos((double)this.angle));
    this.zd += (double)(0.6F * Mth.sin((double)this.angle));
    this.xd *= 0.07D;
    this.zd *= 0.07D;
    move(this.xd, this.yd, this.zd);
    if (!this.level.getFluidState(BlockPos.containing(this.x, this.y, this.z)).is(FluidTags.WATER) || this.onGround)
      remove(); 
    this.angle += 0.08F;
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new WaterCurrentDownParticle(level, x, y, z, this.sprite.get(random));
    }
  }
}
