package net.minecraft.world.entity.boss.enderdragon.phases;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class DragonStrafePlayerPhase extends AbstractDragonPhaseInstance {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int FIREBALL_CHARGE_AMOUNT = 5;
  
  private int fireballCharge;
  
  private Path currentPath;
  
  private Vec3 targetLocation;
  
  private LivingEntity attackTarget;
  
  private boolean holdingPatternClockwise;
  
  public DragonStrafePlayerPhase(EnderDragon dragon) {
    super(dragon);
  }
  
  public void doServerTick(ServerLevel level) {
    if (this.attackTarget == null) {
      LOGGER.warn("Skipping player strafe phase because no player was found");
      this.dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
      return;
    } 
    if (this.currentPath != null && this.currentPath.isDone()) {
      double xTarget = this.attackTarget.getX();
      double zTarget = this.attackTarget.getZ();
      double xTargetDist = xTarget - this.dragon.getX();
      double zTargetDist = zTarget - this.dragon.getZ();
      double dist = Math.sqrt(xTargetDist * xTargetDist + zTargetDist * zTargetDist);
      double heightOffset = Math.min(0.4000000059604645D + dist / 80.0D - 1.0D, 10.0D);
      this.targetLocation = new Vec3(xTarget, this.attackTarget.getY() + heightOffset, zTarget);
    } 
    double distToTarget = (this.targetLocation == null) ? 0.0D : this.targetLocation.distanceToSqr(this.dragon.getX(), this.dragon.getY(), this.dragon.getZ());
    if (distToTarget < 100.0D || distToTarget > 22500.0D)
      findNewTarget(); 
    double maxDist = 64.0D;
    if (this.attackTarget.distanceToSqr(this.dragon) < 4096.0D) {
      if (this.dragon.hasLineOfSight(this.attackTarget)) {
        this.fireballCharge++;
        Vec3 aim = new Vec3(this.attackTarget.getX() - this.dragon.getX(), 0.0D, this.attackTarget.getZ() - this.dragon.getZ()).normalize();
        Vec3 dir = new Vec3((double)Mth.sin((double)(this.dragon.getYRot() * 0.017453292F)), 0.0D, (double)-Mth.cos((double)(this.dragon.getYRot() * 0.017453292F))).normalize();
        float dot = (float)dir.dot(aim);
        float angleDegs = (float)(Math.acos((double)dot) * 57.2957763671875D);
        angleDegs += 0.5F;
        if (this.fireballCharge >= 5 && angleDegs >= 0.0F && angleDegs < 10.0F) {
          double d = 1.0D;
          Vec3 viewVector = this.dragon.getViewVector(1.0F);
          double startingX = this.dragon.head.getX() - viewVector.x * 1.0D;
          double startingY = this.dragon.head.getY(0.5D) + 0.5D;
          double startingZ = this.dragon.head.getZ() - viewVector.z * 1.0D;
          double xdd = this.attackTarget.getX() - startingX;
          double ydd = this.attackTarget.getY(0.5D) - startingY;
          double zdd = this.attackTarget.getZ() - startingZ;
          Vec3 direction = new Vec3(xdd, ydd, zdd);
          if (!this.dragon.isSilent())
            level.levelEvent(null, 1017, this.dragon.blockPosition(), 0); 
          DragonFireball entity = new DragonFireball(level, this.dragon, direction.normalize());
          entity.snapTo(startingX, startingY, startingZ, 0.0F, 0.0F);
          level.addFreshEntity(entity);
          this.fireballCharge = 0;
          if (this.currentPath != null)
            while (!this.currentPath.isDone())
              this.currentPath.advance();  
          this.dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        } 
      } else if (this.fireballCharge > 0) {
        this.fireballCharge--;
      } 
    } else if (this.fireballCharge > 0) {
      this.fireballCharge--;
    } 
  }
  
  private void findNewTarget() {
    if (this.currentPath == null || this.currentPath.isDone()) {
      int currentNodeIndex = this.dragon.findClosestNode();
      int targetNodeIndex = currentNodeIndex;
      if (this.dragon.getRandom().nextInt(8) == 0) {
        this.holdingPatternClockwise = !this.holdingPatternClockwise;
        targetNodeIndex += 6;
      } 
      if (this.holdingPatternClockwise) {
        targetNodeIndex++;
      } else {
        targetNodeIndex--;
      } 
      if (this.dragon.getDragonFight() == null || this.dragon.getDragonFight().aliveCrystals() <= 0) {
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
  
  public void begin() {
    this.fireballCharge = 0;
    this.targetLocation = null;
    this.currentPath = null;
    this.attackTarget = null;
  }
  
  public void setTarget(LivingEntity target) {
    this.attackTarget = target;
    int currentNodeIndex = this.dragon.findClosestNode();
    int targetNodeIndex = this.dragon.findClosestNode(this.attackTarget.getX(), this.attackTarget.getY(), this.attackTarget.getZ());
    int finalXTarget = this.attackTarget.getBlockX();
    int finalZTarget = this.attackTarget.getBlockZ();
    double xd = (double)finalXTarget - this.dragon.getX();
    double zd = (double)finalZTarget - this.dragon.getZ();
    double sd = Math.sqrt(xd * xd + zd * zd);
    double ho = Math.min(0.4000000059604645D + sd / 80.0D - 1.0D, 10.0D);
    int finalYTarget = Mth.floor(this.attackTarget.getY() + ho);
    Node finalNode = new Node(finalXTarget, finalYTarget, finalZTarget);
    this.currentPath = this.dragon.findPath(currentNodeIndex, targetNodeIndex, finalNode);
    if (this.currentPath != null) {
      this.currentPath.advance();
      navigateToNextPathNode();
    } 
  }
  
  public Vec3 getFlyTargetLocation() {
    return this.targetLocation;
  }
  
  public EnderDragonPhase<DragonStrafePlayerPhase> getPhase() {
    return EnderDragonPhase.STRAFE_PLAYER;
  }
}
