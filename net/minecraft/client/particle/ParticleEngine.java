package net.minecraft.client.particle;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Queues;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.Entity;

public class ParticleEngine {
  private static final List<ParticleRenderType> RENDER_ORDER = List.of(ParticleRenderType.SINGLE_QUADS, ParticleRenderType.ITEM_PICKUP, ParticleRenderType.ELDER_GUARDIANS);
  
  protected ClientLevel level;
  
  private final Map<ParticleRenderType, ParticleGroup<?>> particles = Maps.newIdentityHashMap();
  
  private final Queue<TrackingEmitter> trackingEmitters = Queues.newArrayDeque();
  
  private final Queue<Particle> particlesToAdd = Queues.newArrayDeque();
  
  private final Object2IntOpenHashMap<ParticleLimit> trackedParticleCounts = new Object2IntOpenHashMap();
  
  private final ParticleResources resourceManager;
  
  private final RandomSource random = RandomSource.create();
  
  public ParticleEngine(ClientLevel level, ParticleResources resourceManager) {
    this.level = level;
    this.resourceManager = resourceManager;
  }
  
  public void createTrackingEmitter(Entity entity, ParticleOptions particle) {
    this.trackingEmitters.add(new TrackingEmitter(this.level, entity, particle));
  }
  
  public void createTrackingEmitter(Entity entity, ParticleOptions particle, int lifeTime) {
    this.trackingEmitters.add(new TrackingEmitter(this.level, entity, particle, lifeTime));
  }
  
  public Particle createParticle(ParticleOptions options, double x, double y, double z, double xa, double ya, double za) {
    Particle particle = makeParticle(options, x, y, z, xa, ya, za);
    if (particle != null) {
      add(particle);
      return particle;
    } 
    return null;
  }
  
  private <T extends ParticleOptions> Particle makeParticle(T options, double x, double y, double z, double xa, double ya, double za) {
    ParticleProvider<T> provider = (ParticleProvider<T>)this.resourceManager.getProviders().get(BuiltInRegistries.PARTICLE_TYPE.getId(options.getType()));
    if (provider == null)
      return null; 
    return provider.createParticle(options, this.level, x, y, z, xa, ya, za, this.random);
  }
  
  public void add(Particle p) {
    Optional<ParticleLimit> limit = p.getParticleLimit();
    if (limit.isPresent()) {
      if (hasSpaceInParticleLimit(limit.get())) {
        this.particlesToAdd.add(p);
        updateCount(limit.get(), 1);
      } 
    } else {
      this.particlesToAdd.add(p);
    } 
  }
  
  public void tick() {
    this.particles.forEach((type, group) -> {
          Profiler.get().push(type.name());
          group.tickParticles();
          Profiler.get().pop();
        });
    if (!this.trackingEmitters.isEmpty()) {
      List<TrackingEmitter> removed = Lists.newArrayList();
      for (TrackingEmitter emitter : this.trackingEmitters) {
        emitter.tick();
        if (!emitter.isAlive())
          removed.add(emitter); 
      } 
      this.trackingEmitters.removeAll(removed);
    } 
    if (!this.particlesToAdd.isEmpty()) {
      Particle particle;
      while ((particle = this.particlesToAdd.poll()) != null)
        this.particles.computeIfAbsent(particle.getGroup(), this::createParticleGroup).add(particle); 
    } 
  }
  
  private ParticleGroup<?> createParticleGroup(ParticleRenderType type) {
    if (type == ParticleRenderType.ITEM_PICKUP)
      return new ItemPickupParticleGroup(this); 
    if (type == ParticleRenderType.ELDER_GUARDIANS)
      return new ElderGuardianParticleGroup(this); 
    if (type == ParticleRenderType.NO_RENDER)
      return new NoRenderParticleGroup(this); 
    return new QuadParticleGroup(this, type);
  }
  
  protected void updateCount(ParticleLimit limit, int change) {
    this.trackedParticleCounts.addTo(limit, change);
  }
  
  public void extract(ParticlesRenderState particlesRenderState, Frustum frustum, Camera camera, float partialTickTime) {
    for (ParticleRenderType particleType : RENDER_ORDER) {
      ParticleGroup<?> particles = this.particles.get(particleType);
      if (particles != null && !particles.isEmpty())
        particlesRenderState.add(particles.extractRenderState(frustum, camera, partialTickTime)); 
    } 
  }
  
  public void setLevel(ClientLevel level) {
    this.level = level;
    clearParticles();
    this.trackingEmitters.clear();
  }
  
  public String countParticles() {
    return String.valueOf(this.particles.values().stream().mapToInt(ParticleGroup::size).sum());
  }
  
  private boolean hasSpaceInParticleLimit(ParticleLimit limit) {
    return (this.trackedParticleCounts.getInt(limit) < limit.limit());
  }
  
  public void clearParticles() {
    this.particles.clear();
    this.particlesToAdd.clear();
    this.trackingEmitters.clear();
    this.trackedParticleCounts.clear();
  }
}
