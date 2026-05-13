package net.minecraft.world.entity.vehicle.minecart;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class OldMinecartBehavior extends MinecartBehavior {
  private static final double MINECART_RIDABLE_THRESHOLD = 0.01D;
  
  private static final double MAX_SPEED_IN_WATER = 0.2D;
  
  private static final double MAX_SPEED_ON_LAND = 0.4D;
  
  private static final double ABSOLUTE_MAX_SPEED = 0.4D;
  
  private final InterpolationHandler interpolation;
  
  private Vec3 targetDeltaMovement = Vec3.ZERO;
  
  public OldMinecartBehavior(AbstractMinecart minecart) {
    super(minecart);
    this.interpolation = new InterpolationHandler(minecart, this::onInterpolation);
  }
  
  public InterpolationHandler getInterpolation() {
    return this.interpolation;
  }
  
  public void onInterpolation(InterpolationHandler interpolation) {
    setDeltaMovement(this.targetDeltaMovement);
  }
  
  public void lerpMotion(Vec3 movement) {
    this.targetDeltaMovement = movement;
    setDeltaMovement(this.targetDeltaMovement);
  }
  
  public void tick() {
    ServerLevel level;
    Level level1 = level();
    if (level1 instanceof ServerLevel) {
      level = (ServerLevel)level1;
    } else {
      if (this.interpolation.hasActiveInterpolation()) {
        this.interpolation.interpolate();
      } else {
        this.minecart.reapplyPosition();
        setXRot(getXRot() % 360.0F);
        setYRot(getYRot() % 360.0F);
      } 
      return;
    } 
    this.minecart.applyGravity();
    BlockPos pos = this.minecart.getCurrentBlockPosOrRailBelow();
    BlockState state = level().getBlockState(pos);
    boolean onRails = BaseRailBlock.isRail(state);
    this.minecart.setOnRails(onRails);
    if (onRails) {
      moveAlongTrack(level);
      if (state.is(Blocks.ACTIVATOR_RAIL))
        this.minecart.activateMinecart(level, pos.getX(), pos.getY(), pos.getZ(), ((Boolean)state.getValue(PoweredRailBlock.POWERED)).booleanValue()); 
    } else {
      this.minecart.comeOffTrack(level);
    } 
    this.minecart.applyEffectsFromBlocks();
    setXRot(0.0F);
    double xDiff = this.minecart.xo - getX();
    double zDiff = this.minecart.zo - getZ();
    if (xDiff * xDiff + zDiff * zDiff > 0.001D) {
      setYRot((float)(Mth.atan2(zDiff, xDiff) * 180.0D / Math.PI));
      if (this.minecart.isFlipped())
        setYRot(getYRot() + 180.0F); 
    } 
    double rotDiff = (double)Mth.wrapDegrees(getYRot() - this.minecart.yRotO);
    if (rotDiff < -170.0D || rotDiff >= 170.0D) {
      setYRot(getYRot() + 180.0F);
      this.minecart.setFlipped(!this.minecart.isFlipped());
    } 
    setXRot(getXRot() % 360.0F);
    setYRot(getYRot() % 360.0F);
    pushAndPickupEntities();
  }
  
  public void moveAlongTrack(ServerLevel level) {
    Vec3 moveIntent;
    double progress;
    BlockPos pos = this.minecart.getCurrentBlockPosOrRailBelow();
    BlockState state = level().getBlockState(pos);
    this.minecart.resetFallDistance();
    double x = this.minecart.getX();
    double y = this.minecart.getY();
    double z = this.minecart.getZ();
    Vec3 oldPos = getPos(x, y, z);
    y = (double)pos.getY();
    boolean powerTrack = false;
    boolean haltTrack = false;
    if (state.is(Blocks.POWERED_RAIL)) {
      powerTrack = (Boolean)state.getValue(PoweredRailBlock.POWERED);
      haltTrack = !powerTrack;
    } 
    double slideSpeed = 0.0078125D;
    if (this.minecart.isInWater())
      slideSpeed *= 0.2D; 
    Vec3 movement = getDeltaMovement();
    RailShape shape = (RailShape)state.getValue(((BaseRailBlock)state.getBlock()).getShapeProperty());
    switch (shape) {
      case ASCENDING_EAST:
        setDeltaMovement(movement.add(-slideSpeed, 0.0D, 0.0D));
        y++;
        break;
      case ASCENDING_WEST:
        setDeltaMovement(movement.add(slideSpeed, 0.0D, 0.0D));
        y++;
        break;
      case ASCENDING_NORTH:
        setDeltaMovement(movement.add(0.0D, 0.0D, slideSpeed));
        y++;
        break;
      case ASCENDING_SOUTH:
        setDeltaMovement(movement.add(0.0D, 0.0D, -slideSpeed));
        y++;
        break;
    } 
    movement = getDeltaMovement();
    Pair<Vec3i, Vec3i> exits = AbstractMinecart.exits(shape);
    Vec3i exit0 = (Vec3i)exits.getFirst();
    Vec3i exit1 = (Vec3i)exits.getSecond();
    double xD = (double)(exit1.getX() - exit0.getX());
    double zD = (double)(exit1.getZ() - exit0.getZ());
    double length = Math.sqrt(xD * xD + zD * zD);
    double flip = movement.x * xD + movement.z * zD;
    if (flip < 0.0D) {
      xD = -xD;
      zD = -zD;
    } 
    double pow = Math.min(2.0D, movement.horizontalDistance());
    movement = new Vec3(pow * xD / length, movement.y, pow * zD / length);
    setDeltaMovement(movement);
    Entity controllingPassenger = this.minecart.getFirstPassenger();
    Entity entity1 = this.minecart.getFirstPassenger();
    if (entity1 instanceof ServerPlayer) {
      ServerPlayer player = (ServerPlayer)entity1;
      moveIntent = player.getLastClientMoveIntent();
    } else {
      moveIntent = Vec3.ZERO;
    } 
    if (controllingPassenger instanceof net.minecraft.world.entity.player.Player && moveIntent.lengthSqr() > 0.0D) {
      Vec3 riderMovement = moveIntent.normalize();
      double ownDist = getDeltaMovement().horizontalDistanceSqr();
      if (riderMovement.lengthSqr() > 0.0D && ownDist < 0.01D) {
        setDeltaMovement(getDeltaMovement().add(moveIntent.x * 0.001D, 0.0D, moveIntent.z * 0.001D));
        haltTrack = false;
      } 
    } 
    if (haltTrack) {
      double speedLength = getDeltaMovement().horizontalDistance();
      if (speedLength < 0.03D) {
        setDeltaMovement(Vec3.ZERO);
      } else {
        setDeltaMovement(getDeltaMovement().multiply(0.5D, 0.0D, 0.5D));
      } 
    } 
    double x0 = (double)pos.getX() + 0.5D + (double)exit0.getX() * 0.5D;
    double z0 = (double)pos.getZ() + 0.5D + (double)exit0.getZ() * 0.5D;
    double x1 = (double)pos.getX() + 0.5D + (double)exit1.getX() * 0.5D;
    double z1 = (double)pos.getZ() + 0.5D + (double)exit1.getZ() * 0.5D;
    xD = x1 - x0;
    zD = z1 - z0;
    if (xD == 0.0D) {
      progress = z - (double)pos.getZ();
    } else if (zD == 0.0D) {
      progress = x - (double)pos.getX();
    } else {
      double xx = x - x0;
      double zz = z - z0;
      progress = (xx * xD + zz * zD) * 2.0D;
    } 
    x = x0 + xD * progress;
    z = z0 + zD * progress;
    setPos(x, y, z);
    double scale = this.minecart.isVehicle() ? 0.75D : 1.0D;
    double maxSpeed = this.minecart.getMaxSpeed(level);
    movement = getDeltaMovement();
    this.minecart.move(MoverType.SELF, new Vec3(
          Mth.clamp(scale * movement.x, -maxSpeed, maxSpeed), 0.0D, 
          
          Mth.clamp(scale * movement.z, -maxSpeed, maxSpeed)));
    if (exit0.getY() != 0 && Mth.floor(this.minecart.getX()) - pos.getX() == exit0.getX() && Mth.floor(this.minecart.getZ()) - pos.getZ() == exit0.getZ()) {
      setPos(this.minecart.getX(), this.minecart.getY() + (double)exit0.getY(), this.minecart.getZ());
    } else if (exit1.getY() != 0 && Mth.floor(this.minecart.getX()) - pos.getX() == exit1.getX() && Mth.floor(this.minecart.getZ()) - pos.getZ() == exit1.getZ()) {
      setPos(this.minecart.getX(), this.minecart.getY() + (double)exit1.getY(), this.minecart.getZ());
    } 
    setDeltaMovement(this.minecart.applyNaturalSlowdown(getDeltaMovement()));
    Vec3 newPos = getPos(this.minecart.getX(), this.minecart.getY(), this.minecart.getZ());
    if (newPos != null && oldPos != null) {
      double speed = (oldPos.y - newPos.y) * 0.05D;
      Vec3 vec3 = getDeltaMovement();
      double otherPow = vec3.horizontalDistance();
      if (otherPow > 0.0D)
        setDeltaMovement(vec3.multiply((otherPow + speed) / otherPow, 1.0D, (otherPow + speed) / otherPow)); 
      setPos(this.minecart.getX(), newPos.y, this.minecart.getZ());
    } 
    int xn = Mth.floor(this.minecart.getX());
    int zn = Mth.floor(this.minecart.getZ());
    if (xn != pos.getX() || zn != pos.getZ()) {
      Vec3 vec3 = getDeltaMovement();
      double otherPow = vec3.horizontalDistance();
      setDeltaMovement(otherPow * 
          (double)(xn - pos.getX()), vec3.y, otherPow * 
          
          (double)(zn - pos.getZ()));
    } 
    if (powerTrack) {
      Vec3 vec3 = getDeltaMovement();
      double speedLength = vec3.horizontalDistance();
      if (speedLength > 0.01D) {
        double speed = 0.06D;
        setDeltaMovement(vec3.add(vec3.x / speedLength * 0.06D, 0.0D, vec3.z / speedLength * 0.06D));
      } else {
        Vec3 deltaMovement = getDeltaMovement();
        double dx = deltaMovement.x;
        double dz = deltaMovement.z;
        if (shape == RailShape.EAST_WEST) {
          if (this.minecart.isRedstoneConductor(pos.west())) {
            dx = 0.02D;
          } else if (this.minecart.isRedstoneConductor(pos.east())) {
            dx = -0.02D;
          } 
        } else if (shape == RailShape.NORTH_SOUTH) {
          if (this.minecart.isRedstoneConductor(pos.north())) {
            dz = 0.02D;
          } else if (this.minecart.isRedstoneConductor(pos.south())) {
            dz = -0.02D;
          } 
        } else {
          return;
        } 
        setDeltaMovement(dx, deltaMovement.y, dz);
      } 
    } 
  }
  
  public Vec3 getPosOffs(double x, double y, double z, double offs) {
    int xt = Mth.floor(x);
    int yt = Mth.floor(y);
    int zt = Mth.floor(z);
    if (level().getBlockState(new BlockPos(xt, yt - 1, zt)).is(BlockTags.RAILS))
      yt--; 
    BlockState state = level().getBlockState(new BlockPos(xt, yt, zt));
    if (BaseRailBlock.isRail(state)) {
      RailShape shape = (RailShape)state.getValue(((BaseRailBlock)state.getBlock()).getShapeProperty());
      y = (double)yt;
      if (shape.isSlope())
        y = (double)(yt + 1); 
      Pair<Vec3i, Vec3i> exits = AbstractMinecart.exits(shape);
      Vec3i exit0 = (Vec3i)exits.getFirst();
      Vec3i exit1 = (Vec3i)exits.getSecond();
      double xD = (double)(exit1.getX() - exit0.getX());
      double zD = (double)(exit1.getZ() - exit0.getZ());
      double dd = Math.sqrt(xD * xD + zD * zD);
      xD /= dd;
      zD /= dd;
      x += xD * offs;
      z += zD * offs;
      if (exit0.getY() != 0 && Mth.floor(x) - xt == exit0.getX() && Mth.floor(z) - zt == exit0.getZ()) {
        y += (double)exit0.getY();
      } else if (exit1.getY() != 0 && Mth.floor(x) - xt == exit1.getX() && Mth.floor(z) - zt == exit1.getZ()) {
        y += (double)exit1.getY();
      } 
      return getPos(x, y, z);
    } 
    return null;
  }
  
  public Vec3 getPos(double x, double y, double z) {
    int xt = Mth.floor(x);
    int yt = Mth.floor(y);
    int zt = Mth.floor(z);
    if (level().getBlockState(new BlockPos(xt, yt - 1, zt)).is(BlockTags.RAILS))
      yt--; 
    BlockState state = level().getBlockState(new BlockPos(xt, yt, zt));
    if (BaseRailBlock.isRail(state)) {
      double progress;
      RailShape shape = (RailShape)state.getValue(((BaseRailBlock)state.getBlock()).getShapeProperty());
      Pair<Vec3i, Vec3i> exits = AbstractMinecart.exits(shape);
      Vec3i exit0 = (Vec3i)exits.getFirst();
      Vec3i exit1 = (Vec3i)exits.getSecond();
      double x0 = (double)xt + 0.5D + (double)exit0.getX() * 0.5D;
      double y0 = (double)yt + 0.0625D + (double)exit0.getY() * 0.5D;
      double z0 = (double)zt + 0.5D + (double)exit0.getZ() * 0.5D;
      double x1 = (double)xt + 0.5D + (double)exit1.getX() * 0.5D;
      double y1 = (double)yt + 0.0625D + (double)exit1.getY() * 0.5D;
      double z1 = (double)zt + 0.5D + (double)exit1.getZ() * 0.5D;
      double xD = x1 - x0;
      double yD = (y1 - y0) * 2.0D;
      double zD = z1 - z0;
      if (xD == 0.0D) {
        progress = z - (double)zt;
      } else if (zD == 0.0D) {
        progress = x - (double)xt;
      } else {
        double xx = x - x0;
        double zz = z - z0;
        progress = (xx * xD + zz * zD) * 2.0D;
      } 
      x = x0 + xD * progress;
      y = y0 + yD * progress;
      z = z0 + zD * progress;
      if (yD < 0.0D) {
        y++;
      } else if (yD > 0.0D) {
        y += 0.5D;
      } 
      return new Vec3(x, y, z);
    } 
    return null;
  }
  
  public double stepAlongTrack(BlockPos pos, RailShape shape, double movementLeft) {
    return 0.0D;
  }
  
  public boolean pushAndPickupEntities() {
    AABB hitbox = this.minecart.getBoundingBox().inflate(0.20000000298023224D, 0.0D, 0.20000000298023224D);
    if (this.minecart.isRideable() && getDeltaMovement().horizontalDistanceSqr() >= 0.01D) {
      List<Entity> entities = level().getEntities(this.minecart, hitbox, EntitySelector.pushableBy(this.minecart));
      if (!entities.isEmpty())
        for (Entity entity : entities) {
          if (entity instanceof net.minecraft.world.entity.player.Player || entity instanceof net.minecraft.world.entity.animal.golem.IronGolem || entity instanceof AbstractMinecart || this.minecart.isVehicle() || entity.isPassenger()) {
            entity.push(this.minecart);
            continue;
          } 
          entity.startRiding(this.minecart);
        }  
    } else {
      for (Entity entity : level().getEntities(this.minecart, hitbox)) {
        if (!this.minecart.hasPassenger(entity) && entity.isPushable() && entity instanceof AbstractMinecart)
          entity.push(this.minecart); 
      } 
    } 
    return false;
  }
  
  public Direction getMotionDirection() {
    return this.minecart.isFlipped() ? this.minecart.getDirection().getOpposite().getClockWise() : this.minecart.getDirection().getClockWise();
  }
  
  public Vec3 getKnownMovement(Vec3 knownMovement) {
    if (Double.isNaN(knownMovement.x) || Double.isNaN(knownMovement.y) || Double.isNaN(knownMovement.z))
      return Vec3.ZERO; 
    return new Vec3(
        Mth.clamp(knownMovement.x, -0.4D, 0.4D), knownMovement.y, 
        
        Mth.clamp(knownMovement.z, -0.4D, 0.4D));
  }
  
  public double getMaxSpeed(ServerLevel level) {
    return this.minecart.isInWater() ? 0.2D : 0.4D;
  }
  
  public double getSlowdownFactor() {
    return this.minecart.isVehicle() ? 0.997D : 0.96D;
  }
}
