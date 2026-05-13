package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.PotentSulfurBlockEntity;
import net.minecraft.world.phys.Vec3;

public class NoxiousGasCloudParticle extends NoRenderParticle {
  private static final int PARTICLE_TICKS = 2;
  
  protected NoxiousGasCloudParticle(ClientLevel level, double x, double y, double z) {
    super(level, x, y, z);
    this.lifetime = 20;
  }
  
  public void tick() {
    super.tick();
    if (this.age % 2 != 0)
      return; 
    BlockPos sourceBlock = BlockPos.containing(this.x, this.y, this.z);
    Vec3 particlePos = pickRandomParticleSpawnPoint(this.level, sourceBlock);
    if (PotentSulfurBlockEntity.canBeReachedByNoxiousGas(this.level, sourceBlock, particlePos))
      spawnNoxiousGasParticle(this.level, particlePos); 
  }
  
  private static Vec3 pickRandomParticleSpawnPoint(Level level, BlockPos centerBlock) {
    RandomSource random = level.getRandom();
    Vec3 horizontalDirection = new Vec3((double)(random.nextFloat() - 0.5F), 0.0D, (double)(random.nextFloat() - 0.5F)).normalize();
    float distance = random.nextFloat() * 3.0F;
    return Vec3.atCenterOf(centerBlock).add(horizontalDirection.scale((double)distance)).subtract(0.0D, 0.25D, 0.0D);
  }
  
  private static void spawnNoxiousGasParticle(Level level, Vec3 pos) {
    level.addAlwaysVisibleParticle(ParticleTypes.NOXIOUS_GAS, pos.x, pos.y, pos.z, 0.0D, 0.0D, 0.0D);
  }
  
  public static class Provider implements ParticleProvider<SimpleParticleType> {
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new NoxiousGasCloudParticle(level, x, y, z);
    }
  }
}
