package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluids;

public class SulfurBubbleParticle extends SingleQuadParticle {
  private static final float SIZE_START = 0.02F;
  
  private static final float SIZE_END = 0.15F;
  
  private static final float UPWARDS_SPEED = 0.04F;
  
  private static final float HORIZONTAL_WIGGLING = 0.003F;
  
  private final double yStart;
  
  private final double yEnd;
  
  private final float sizeStart;
  
  private double yPrev;
  
  private SulfurBubbleParticle(ClientLevel level, double x, double y, double z, double xa, double za, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    this.gravity = -0.04F;
    this.friction = 0.85F;
    setSize(0.02F, 0.02F);
    this.xd = xa * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.zd = za * 0.20000000298023224D + (double)((this.random.nextFloat() * 2.0F - 1.0F) * 0.02F);
    this.sizeStart = 0.02F + 0.02F * this.random.nextFloat();
    this.quadSize = this.sizeStart;
    this.lifetime = Integer.MAX_VALUE;
    this.yStart = this.yo;
    this.yEnd = this.yo + 4.0D - 1.0D;
    this.yPrev = y;
  }
  
  public void tick() {
    super.tick();
    if (!this.removed && !this.level.getFluidState(BlockPos.containing(this.x, this.y, this.z)).isSourceOfType(Fluids.WATER))
      remove(); 
    if (!this.removed && this.y >= this.yEnd)
      remove(); 
    if (!this.removed && this.y <= this.yPrev)
      remove(); 
    this.xd += randomHorizontalWiggling();
    this.zd += randomHorizontalWiggling();
    move(this.xd, 0.0D, this.zd);
    float travelProgress = (float)((this.y - this.yStart) / (this.yEnd - this.yStart));
    this.quadSize = this.sizeStart + travelProgress * (0.15F - this.sizeStart);
    this.yPrev = this.y;
  }
  
  private double randomHorizontalWiggling() {
    return (double)(this.random.nextFloat() * 0.003F * (float)(this.random.nextBoolean() ? true : -1)) * 0.5D;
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
      return new SulfurBubbleParticle(level, x, y, z, xAux, yAux, this.sprite.get(random));
    }
  }
}
