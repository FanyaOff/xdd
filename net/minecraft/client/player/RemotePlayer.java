package net.minecraft.client.player;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.Zone;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

public class RemotePlayer extends AbstractClientPlayer {
  private Vec3 lerpDeltaMovement = Vec3.ZERO;
  
  private int lerpDeltaMovementSteps;
  
  public RemotePlayer(ClientLevel level, GameProfile gameProfile) {
    super(level, gameProfile);
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    double size = getBoundingBox().getSize() * 10.0D;
    if (Double.isNaN(size))
      size = 1.0D; 
    size *= 64.0D * getViewScale();
    return (distance < size * size);
  }
  
  public boolean hurtClient(DamageSource source) {
    return true;
  }
  
  public void tick() {
    super.tick();
    calculateEntityAnimation(false);
  }
  
  public void aiStep() {
    if (isInterpolating())
      getInterpolation().interpolate(); 
    if (this.lerpHeadSteps > 0) {
      lerpHeadRotationStep(this.lerpHeadSteps, this.lerpYHeadRot);
      this.lerpHeadSteps--;
    } 
    if (this.lerpDeltaMovementSteps > 0) {
      addDeltaMovement(new Vec3((this.lerpDeltaMovement.x - 
            (getDeltaMovement()).x) / (double)this.lerpDeltaMovementSteps, (this.lerpDeltaMovement.y - 
            (getDeltaMovement()).y) / (double)this.lerpDeltaMovementSteps, (this.lerpDeltaMovement.z - 
            (getDeltaMovement()).z) / (double)this.lerpDeltaMovementSteps));
      this.lerpDeltaMovementSteps--;
    } 
    updateSwingTime();
    updateBob();
    try (Zone ignored = Profiler.get().zone("push")) {
      pushEntities();
    } 
  }
  
  public void lerpMotion(Vec3 movement) {
    this.lerpDeltaMovement = movement;
    this.lerpDeltaMovementSteps = getType().updateInterval() + 1;
  }
  
  protected void updatePlayerPose() {}
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    setOldPosAndRot();
  }
}
