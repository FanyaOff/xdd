package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class NoteParticle extends SingleQuadParticle {
  private NoteParticle(ClientLevel level, double x, double y, double z, double color, TextureAtlasSprite sprite) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprite);
    this.friction = 0.66F;
    this.speedUpWhenYMotionIsBlocked = true;
    this.xd *= 0.009999999776482582D;
    this.yd *= 0.009999999776482582D;
    this.zd *= 0.009999999776482582D;
    this.yd += 0.2D;
    this.rCol = Math.max(0.0F, Mth.sin((double)(((float)color + 0.0F) * 6.2831855F)) * 0.65F + 0.35F);
    this.gCol = Math.max(0.0F, Mth.sin((double)(((float)color + 0.33333334F) * 6.2831855F)) * 0.65F + 0.35F);
    this.bCol = Math.max(0.0F, Mth.sin((double)(((float)color + 0.6666667F) * 6.2831855F)) * 0.65F + 0.35F);
    this.quadSize *= 1.5F;
    this.lifetime = 6;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public float getQuadSize(float a) {
    return this.quadSize * Mth.clamp(((float)this.age + a) / (float)this.lifetime * 32.0F, 0.0F, 1.0F);
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      NoteParticle particle = new NoteParticle(level, x, y, z, xAux, this.sprite.get(random));
      return particle;
    }
  }
}
