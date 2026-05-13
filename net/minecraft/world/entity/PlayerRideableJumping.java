package net.minecraft.world.entity;

public interface PlayerRideableJumping extends PlayerRideable {
  void onPlayerJump(int paramInt);
  
  boolean canJump();
  
  void handleStartJump(int paramInt);
  
  void handleStopJump();
  
  default int getJumpCooldown() {
    return 0;
  }
  
  default float getPlayerJumpPendingScale(int jumpAmount) {
    return (jumpAmount >= 90) ? 1.0F : (0.4F + 0.4F * (float)jumpAmount / 90.0F);
  }
}
