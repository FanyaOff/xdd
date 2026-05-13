package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public abstract class RisingParticle extends SingleQuadParticle {
  protected RisingParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
    super(level, x, y, z, xd, yd, zd, sprite);
    this.friction = 0.96F;
    this.xd = this.xd * 0.009999999776482582D + xd;
    this.yd = this.yd * 0.009999999776482582D + yd;
    this.zd = this.zd * 0.009999999776482582D + zd;
    this.x += (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
    this.y += (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
    this.z += (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.05F);
    this.lifetime = (int)(8.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D)) + 4;
  }
}
