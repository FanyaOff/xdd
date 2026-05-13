package net.minecraft.world.entity.boss.enderdragon.phases;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.phys.Vec3;

public class DragonLandingPhase extends AbstractDragonPhaseInstance {
  private Vec3 targetLocation;
  
  public DragonLandingPhase(EnderDragon dragon) {
    super(dragon);
  }
  
  public void doClientTick() {
    Vec3 look = this.dragon.getHeadLookVector(1.0F).normalize();
    look.yRot(-0.7853982F);
    double particleX = this.dragon.head.getX();
    double particleY = this.dragon.head.getY(0.5D);
    double particleZ = this.dragon.head.getZ();
    for (int i = 0; i < 8; i++) {
      RandomSource random = this.dragon.getRandom();
      double px = particleX + random.nextGaussian() / 2.0D;
      double py = particleY + random.nextGaussian() / 2.0D;
      double pz = particleZ + random.nextGaussian() / 2.0D;
      Vec3 movement = this.dragon.getDeltaMovement();
      this.dragon.level().addParticle(PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), px, py, pz, -look.x * 0.07999999821186066D + movement.x, -look.y * 0.30000001192092896D + movement.y, -look.z * 0.07999999821186066D + movement.z);
      look.yRot(0.19634955F);
    } 
  }
  
  public void doServerTick(ServerLevel level) {
    if (this.targetLocation == null)
      this.targetLocation = Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndPodiumFeature.getLocation(this.dragon.getFightOrigin()))); 
    if (this.targetLocation.distanceToSqr(this.dragon.getX(), this.dragon.getY(), this.dragon.getZ()) < 1.0D) {
      this.dragon.getPhaseManager().<DragonSittingFlamingPhase>getPhase(EnderDragonPhase.SITTING_FLAMING).resetFlameCount();
      this.dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
    } 
  }
  
  public float getFlySpeed() {
    return 1.5F;
  }
  
  public float getTurnSpeed() {
    float rotSpeed = (float)this.dragon.getDeltaMovement().horizontalDistance() + 1.0F;
    float dist = Math.min(rotSpeed, 40.0F);
    return dist / rotSpeed;
  }
  
  public void begin() {
    this.targetLocation = null;
  }
  
  public Vec3 getFlyTargetLocation() {
    return this.targetLocation;
  }
  
  public EnderDragonPhase<DragonLandingPhase> getPhase() {
    return EnderDragonPhase.LANDING;
  }
}
