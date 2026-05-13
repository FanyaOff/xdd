package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;

public class BubbleParticle extends SingleQuadParticle {
  private BubbleParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    setSize(0.02F, 0.02F);
    this.quadSize *= this.random.nextFloat() * 0.6F + 0.2F;
    this.xd = xa * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.yd = ya * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.zd = za * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.lifetime = (int)(8.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.lifetime-- <= 0) {
      remove();
      return;
    } 
    this.yd += 0.002D;
    move(this.xd, this.yd, this.zd);
    this.xd *= 0.8500000238418579D;
    this.yd *= 0.8500000238418579D;
    this.zd *= 0.8500000238418579D;
    if (!this.level.getFluidState(BlockPos.containing(this.x, this.y, this.z)).is(FluidTags.WATER))
      remove(); 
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
      BubbleParticle particle = new BubbleParticle(level, x, y, z, xAux, yAux, zAux, this.sprite.get(random));
      return particle;
    }
  }
}
