package net.minecraft.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class DustColorTransitionParticle extends DustParticleBase<DustColorTransitionOptions> {
  private final Vector3f fromColor;
  
  private final Vector3f toColor;
  
  protected DustColorTransitionParticle(ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, DustColorTransitionOptions options, SpriteSet sprites) {
    super(level, x, y, z, xAux, yAux, zAux, options, sprites);
    float baseFactor = this.random.nextFloat() * 0.4F + 0.6F;
    this.fromColor = randomizeColor(options.getFromColor(), baseFactor);
    this.toColor = randomizeColor(options.getToColor(), baseFactor);
  }
  
  private Vector3f randomizeColor(Vector3f color, float baseFactor) {
    return new Vector3f(randomizeColor(color.x(), baseFactor), randomizeColor(color.y(), baseFactor), randomizeColor(color.z(), baseFactor));
  }
  
  private void lerpColors(float partialTickTime) {
    float a = ((float)this.age + partialTickTime) / ((float)this.lifetime + 1.0F);
    Vector3f lerpedColor = new Vector3f((Vector3fc)this.fromColor).lerp((Vector3fc)this.toColor, a);
    this.rCol = lerpedColor.x();
    this.gCol = lerpedColor.y();
    this.bCol = lerpedColor.z();
  }
  
  public void extract(QuadParticleRenderState particleTypeRenderState, Camera camera, float partialTickTime) {
    lerpColors(partialTickTime);
    super.extract(particleTypeRenderState, camera, partialTickTime);
  }
  
  public static class Provider implements ParticleProvider<DustColorTransitionOptions> {
    private final SpriteSet sprites;
    
    public Provider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(DustColorTransitionOptions options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new DustColorTransitionParticle(level, x, y, z, xAux, yAux, zAux, options, this.sprites);
    }
  }
}
