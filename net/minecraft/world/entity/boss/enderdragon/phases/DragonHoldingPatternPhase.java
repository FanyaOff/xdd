package net.minecraft.world.entity.boss.enderdragon.phases;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class DragonHoldingPatternPhase extends AbstractDragonPhaseInstance {
  private static final TargetingConditions NEW_TARGET_TARGETING = TargetingConditions.forCombat().ignoreLineOfSight();
  
  private Path currentPath;
  
  private Vec3 targetLocation;
  
  private boolean clockwise;
  
  public DragonHoldingPatternPhase(EnderDragon dragon) {
    super(dragon);
  }
  
  public EnderDragonPhase<DragonHoldingPatternPhase> getPhase() {
    return EnderDragonPhase.HOLDING_PATTERN;
  }
  
  public void doServerTick(ServerLevel level) {
    double distToTarget = (this.targetLocation == null) ? 0.0D : this.targetLocation.distanceToSqr(this.dragon.getX(), this.dragon.getY(), this.dragon.getZ());
    if (distToTarget < 100.0D || distToTarget > 22500.0D || this.dragon.horizontalCollision || this.dragon.verticalCollision)
      findNewTarget(level); 
  }
  
  public void begin() {
    this.currentPath = null;
    this.targetLocation = null;
  }
  
  public Vec3 getFlyTargetLocation() {
    return this.targetLocation;
  }
  
  private void findNewTarget(ServerLevel level) {
    if (this.currentPath != null && this.currentPath.isDone()) {
      double distSqr;
      BlockPos egg = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndPodiumFeature.getLocation(this.dragon.getFightOrigin()));
      int crystals = (this.dragon.getDragonFight() == null) ? 0 : this.dragon.getDragonFight().aliveCrystals();
      if (this.dragon.getRandom().nextInt(crystals + 3) == 0) {
        this.dragon.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
        return;
      } 
      Player playerNearestToEgg = level.getNearestPlayer(NEW_TARGET_TARGETING, this.dragon, (double)egg.getX(), (double)egg.getY(), (double)egg.getZ());
      if (playerNearestToEgg != null) {
        distSqr = egg.distToCenterSqr(playerNearestToEgg.position()) / 512.0D;
      } else {
        distSqr = 64.0D;
      } 
      if (playerNearestToEgg != null && (this.dragon.getRandom().nextInt((int)(distSqr + 2.0D)) == 0 || this.dragon.getRandom().nextInt(crystals + 2) == 0)) {
        strafePlayer(playerNearestToEgg);
        return;
      } 
    } 
    if (this.currentPath == null || this.currentPath.isDone()) {
      int currentNodeIndex = this.dragon.findClosestNode();
      int targetNodeIndex = currentNodeIndex;
      if (this.dragon.getRandom().nextInt(8) == 0) {
        this.clockwise = !this.clockwise;
        targetNodeIndex += 6;
      } 
      if (this.clockwise) {
        targetNodeIndex++;
      } else {
        targetNodeIndex--;
      } 
      if (this.dragon.getDragonFight() == null || this.dragon.getDragonFight().aliveCrystals() < 0) {
        targetNodeIndex -= 12;
        targetNodeIndex &= 0x7;
        targetNodeIndex += 12;
      } else {
        targetNodeIndex %= 12;
        if (targetNodeIndex < 0)
          targetNodeIndex += 12; 
      } 
      this.currentPath = this.dragon.findPath(currentNodeIndex, targetNodeIndex, null);
      if (this.currentPath != null)
        this.currentPath.advance(); 
    } 
    navigateToNextPathNode();
  }
  
  private void strafePlayer(Player playerNearestToEgg) {
    this.dragon.getPhaseManager().setPhase(EnderDragonPhase.STRAFE_PLAYER);
    this.dragon.getPhaseManager().<DragonStrafePlayerPhase>getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(playerNearestToEgg);
  }
  
  private void navigateToNextPathNode() {
    if (this.currentPath != null && !this.currentPath.isDone()) {
      double yTarget;
      Vec3i current = this.currentPath.getNextNodePos();
      this.currentPath.advance();
      double xTarget = (double)current.getX();
      double zTarget = (double)current.getZ();
      do {
        yTarget = (double)((float)current.getY() + this.dragon.getRandom().nextFloat() * 20.0F);
      } while (yTarget < (double)current.getY());
      this.targetLocation = new Vec3(xTarget, yTarget, zTarget);
    } 
  }
  
  public void onCrystalDestroyed(EndCrystal crystal, BlockPos pos, DamageSource source, Player player) {
    if (player != null && this.dragon.canAttack(player))
      strafePlayer(player); 
  }
}
