package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class WaterDropParticle extends SingleQuadParticle {
  protected WaterDropParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprite);
    this.xd *= 0.30000001192092896D;
    this.yd = (double)(this.random.nextFloat() * 0.2F + 0.1F);
    this.zd *= 0.30000001192092896D;
    setSize(0.01F, 0.01F);
    this.gravity = 0.06F;
    this.lifetime = (int)(8.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.lifetime-- <= 0) {
      remove();
      return;
    } 
    this.yd -= (double)this.gravity;
    move(this.xd, this.yd, this.zd);
    this.xd *= 0.9800000190734863D;
    this.yd *= 0.9800000190734863D;
    this.zd *= 0.9800000190734863D;
    if (this.onGround) {
      if (this.random.nextFloat() < 0.5F)
        remove(); 
      this.xd *= 0.699999988079071D;
      this.zd *= 0.699999988079071D;
    } 
    BlockPos pos = BlockPos.containing(this.x, this.y, this.z);
    double offset = Math.max(
        this.level.getBlockState(pos).getCollisionShape(this.level, pos).max(Direction.Axis.Y, this.x - (double)pos.getX(), this.z - (double)pos.getZ()), 
        (double)this.level.getFluidState(pos).getHeight(this.level, pos));
    if (offset > 0.0D && this.y < (double)pos.getY() + offset)
      remove(); 
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new WaterDropParticle(level, x, y, z, this.sprite.get(random));
    }
  }
}
