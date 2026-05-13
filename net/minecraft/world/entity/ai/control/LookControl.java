package net.minecraft.world.entity.ai.control;

import java.util.Optional;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public class LookControl implements Control {
  protected final Mob mob;
  
  protected float yMaxRotSpeed;
  
  protected float xMaxRotAngle;
  
  protected int lookAtCooldown;
  
  protected double wantedX;
  
  protected double wantedY;
  
  protected double wantedZ;
  
  public LookControl(Mob mob) {
    this.mob = mob;
  }
  
  public void setLookAt(Vec3 vec) {
    setLookAt(vec.x, vec.y, vec.z);
  }
  
  public void setLookAt(Entity target) {
    setLookAt(target.getX(), target.getEyeY(), target.getZ());
  }
  
  public void setLookAt(Entity target, float yMaxRotSpeed, float xMaxRotAngle) {
    setLookAt(target.getX(), target.getEyeY(), target.getZ(), yMaxRotSpeed, xMaxRotAngle);
  }
  
  public void setLookAt(double x, double y, double z) {
    setLookAt(x, y, z, (float)this.mob.getHeadRotSpeed(), (float)this.mob.getMaxHeadXRot());
  }
  
  public void setLookAt(double x, double y, double z, float yMaxRotSpeed, float xMaxRotAngle) {
    this.wantedX = x;
    this.wantedY = y;
    this.wantedZ = z;
    this.yMaxRotSpeed = yMaxRotSpeed;
    this.xMaxRotAngle = xMaxRotAngle;
    this.lookAtCooldown = 2;
  }
  
  public void tick() {
    if (resetXRotOnTick())
      this.mob.setXRot(0.0F); 
    if (this.lookAtCooldown > 0) {
      this.lookAtCooldown--;
      getYRotD().ifPresent(yRotD -> this.mob.yHeadRot = rotateTowards(this.mob.yHeadRot, yRotD.floatValue(), this.yMaxRotSpeed));
      getXRotD().ifPresent(xRotD -> this.mob.setXRot(rotateTowards(this.mob.getXRot(), xRotD.floatValue(), this.xMaxRotAngle)));
    } else {
      this.mob.yHeadRot = rotateTowards(this.mob.yHeadRot, this.mob.yBodyRot, 10.0F);
    } 
    clampHeadRotationToBody();
  }
  
  protected void clampHeadRotationToBody() {
    if (!this.mob.getNavigation().isDone())
      this.mob.yHeadRot = Mth.rotateIfNecessary(this.mob.yHeadRot, this.mob.yBodyRot, (float)this.mob.getMaxHeadYRot()); 
  }
  
  protected boolean resetXRotOnTick() {
    return true;
  }
  
  public boolean isLookingAtTarget() {
    return (this.lookAtCooldown > 0);
  }
  
  public double getWantedX() {
    return this.wantedX;
  }
  
  public double getWantedY() {
    return this.wantedY;
  }
  
  public double getWantedZ() {
    return this.wantedZ;
  }
  
  protected Optional<Float> getXRotD() {
    double xd = this.wantedX - this.mob.getX();
    double yd = this.wantedY - this.mob.getEyeY();
    double zd = this.wantedZ - this.mob.getZ();
    double sd = Math.sqrt(xd * xd + zd * zd);
    return (Math.abs(yd) > 9.999999747378752E-6D || Math.abs(sd) > 9.999999747378752E-6D) ? Optional.<Float>of(Float.valueOf((float)-(Mth.atan2(yd, sd) * 57.2957763671875D))) : Optional.<Float>empty();
  }
  
  protected Optional<Float> getYRotD() {
    double xd = this.wantedX - this.mob.getX();
    double zd = this.wantedZ - this.mob.getZ();
    return (Math.abs(zd) > 9.999999747378752E-6D || Math.abs(xd) > 9.999999747378752E-6D) ? Optional.<Float>of(Float.valueOf((float)(Mth.atan2(zd, xd) * 57.2957763671875D) - 90.0F)) : Optional.<Float>empty();
  }
}
