package net.minecraft.client.particle;

import com.google.common.collect.EvictingQueue;
import java.util.Iterator;
import java.util.Objects;
import java.util.Queue;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.core.particles.ParticleLimit;

public abstract class ParticleGroup<P extends Particle> {
  private static final int MAX_PARTICLES = 16384;
  
  protected final ParticleEngine engine;
  
  protected final Queue<P> particles = (Queue<P>)EvictingQueue.create(16384);
  
  public ParticleGroup(ParticleEngine engine) {
    this.engine = engine;
  }
  
  public boolean isEmpty() {
    return this.particles.isEmpty();
  }
  
  public void tickParticles() {
    if (!this.particles.isEmpty())
      for (Iterator<P> iterator = this.particles.iterator(); iterator.hasNext(); ) {
        P particle = iterator.next();
        tickParticle(particle);
        if (!particle.isAlive()) {
          particle.getParticleLimit().ifPresent(options -> this.engine.updateCount(options, -1));
          iterator.remove();
        } 
      }  
  }
  
  private void tickParticle(Particle particle) {
    try {
      particle.tick();
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Ticking Particle");
      CrashReportCategory category = report.addCategory("Particle being ticked");
      Objects.requireNonNull(particle);
      category.setDetail("Particle", particle::toString);
      Objects.requireNonNull(particle.getGroup());
      category.setDetail("Particle Type", particle.getGroup()::toString);
      throw new ReportedException(report);
    } 
  }
  
  public void add(Particle particle) {
    this.particles.add((P)particle);
  }
  
  public int size() {
    return this.particles.size();
  }
  
  public Queue<P> getAll() {
    return this.particles;
  }
  
  public abstract ParticleGroupRenderState extractRenderState(Frustum paramFrustum, Camera paramCamera, float paramFloat);
}
