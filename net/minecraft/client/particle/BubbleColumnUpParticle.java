package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;

public class BubbleColumnUpParticle extends SingleQuadParticle {
  private BubbleColumnUpParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    this.gravity = -0.125F;
    this.friction = 0.85F;
    setSize(0.02F, 0.02F);
    this.quadSize *= this.random.nextFloat() * 0.6F + 0.2F;
    this.xd = xa * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.yd = ya * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.zd = za * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.lifetime = (int)(40.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
  }
  
  public void tick() {
    super.tick();
    if (!this.removed && !this.level.getFluidState(BlockPos.containing(this.x, this.y, this.z)).is(FluidTags.WATER))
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
      BubbleColumnUpParticle particle = new BubbleColumnUpParticle(level, x, y, z, xAux, yAux, zAux, this.sprite.get(random));
      return particle;
    }
  }
}
