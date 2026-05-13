package net.minecraft.client.particle;

import java.util.Objects;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;

public class QuadParticleGroup extends ParticleGroup<SingleQuadParticle> {
  private final ParticleRenderType particleType;
  
  private final QuadParticleRenderState particleTypeRenderState = new QuadParticleRenderState();
  
  public QuadParticleGroup(ParticleEngine engine, ParticleRenderType particleType) {
    super(engine);
    this.particleType = particleType;
  }
  
  public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTickTime) {
    for (SingleQuadParticle particle : this.particles) {
      if (frustum.pointInFrustum(particle.x, particle.y, particle.z))
        try {
          particle.extract(this.particleTypeRenderState, camera, partialTickTime);
        } catch (Throwable throwable) {
          CrashReport report = CrashReport.forThrowable(throwable, "Rendering Particle");
          CrashReportCategory category = report.addCategory("Particle being rendered");
          Objects.requireNonNull(particle);
          category.setDetail("Particle", particle::toString);
          Objects.requireNonNull(this.particleType);
          category.setDetail("Particle Type", this.particleType::toString);
          throw new ReportedException(report);
        }  
    } 
    return this.particleTypeRenderState;
  }
}
