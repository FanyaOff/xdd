package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class HugeExplosionSeedParticle extends NoRenderParticle {
  private HugeExplosionSeedParticle(ClientLevel level, double x, double y, double z) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D);
    this.lifetime = 8;
  }
  
  public void tick() {
    for (int i = 0; i < 6; i++) {
      double xx = this.x + (this.random.nextDouble() - this.random.nextDouble()) * 4.0D;
      double yy = this.y + (this.random.nextDouble() - this.random.nextDouble()) * 4.0D;
      double zz = this.z + (this.random.nextDouble() - this.random.nextDouble()) * 4.0D;
      this.level.addParticle(ParticleTypes.EXPLOSION, xx, yy, zz, (double)((float)this.age / (float)this.lifetime), 0.0D, 0.0D);
    } 
    this.age++;
    if (this.age == this.lifetime)
      remove(); 
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new HugeExplosionSeedParticle(level, x, y, z);
    }
  }
}
