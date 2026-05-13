package net.minecraft.world.entity.vehicle.boat;

import com.google.common.collect.Lists;
import com.google.common.collect.UnmodifiableIterator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ServerboundPaddleBoatPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.BlockUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class AbstractBoat extends VehicleEntity implements Leashable {
  private static final EntityDataAccessor<Boolean> DATA_ID_PADDLE_LEFT = SynchedEntityData.defineId(AbstractBoat.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_ID_PADDLE_RIGHT = SynchedEntityData.defineId(AbstractBoat.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Integer> DATA_ID_BUBBLE_TIME = SynchedEntityData.defineId(AbstractBoat.class, EntityDataSerializers.INT);
  
  public static final int PADDLE_LEFT = 0;
  
  public static final int PADDLE_RIGHT = 1;
  
  private static final int TIME_TO_EJECT = 60;
  
  private static final float PADDLE_SPEED = 0.3926991F;
  
  public static final double PADDLE_SOUND_TIME = 0.7853981852531433D;
  
  public static final int BUBBLE_TIME = 60;
  
  private final float[] paddlePositions = new float[2];
  
  private float outOfControlTicks;
  
  private float deltaRotation;
  
  private final InterpolationHandler interpolation = new InterpolationHandler(this, 3);
  
  private boolean inputLeft;
  
  private boolean inputRight;
  
  private boolean inputUp;
  
  private boolean inputDown;
  
  private double waterLevel;
  
  private float landFriction;
  
  private Status status;
  
  private Status oldStatus;
  
  private double lastYd;
  
  private boolean isAboveBubbleColumn;
  
  private boolean bubbleColumnDirectionIsDown;
  
  private float bubbleMultiplier;
  
  private float bubbleAngle;
  
  private float bubbleAngleO;
  
  private Leashable.LeashData leashData;
  
  private final Supplier<Item> dropItem;
  
  public AbstractBoat(EntityType<? extends AbstractBoat> type, Level level, Supplier<Item> dropItem) {
    super(type, level);
    this.dropItem = dropItem;
    this.blocksBuilding = true;
  }
  
  public void setInitialPos(double x, double y, double z) {
    setPos(x, y, z);
    this.xo = x;
    this.yo = y;
    this.zo = z;
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.EVENTS;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ID_PADDLE_LEFT, Boolean.valueOf(false));
    entityData.define(DATA_ID_PADDLE_RIGHT, Boolean.valueOf(false));
    entityData.define(DATA_ID_BUBBLE_TIME, Integer.valueOf(0));
  }
  
  public boolean canCollideWith(Entity entity) {
    return canVehicleCollide(this, entity);
  }
  
  public static boolean canVehicleCollide(Entity vehicle, Entity entity) {
    return ((entity.canBeCollidedWith(vehicle) || entity.isPushable()) && !vehicle.isPassengerOfSameVehicle(entity));
  }
  
  public boolean canBeCollidedWith(Entity other) {
    return true;
  }
  
  public boolean isPushable() {
    return true;
  }
  
  public Vec3 getRelativePortalPosition(Direction.Axis axis, BlockUtil.FoundRectangle portalArea) {
    return LivingEntity.resetForwardDirectionOfRelativePortalPosition(super.getRelativePortalPosition(axis, portalArea));
  }
  
  protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
    float offset = getSinglePassengerXOffset();
    if (getPassengers().size() > 1) {
      int index = getPassengers().indexOf(passenger);
      if (index == 0) {
        offset = 0.2F;
      } else {
        offset = -0.6F;
      } 
      if (passenger instanceof Animal)
        offset += 0.2F; 
    } 
    return new Vec3(0.0D, rideHeight(dimensions), (double)offset).yRot(-getYRot() * 0.017453292F);
  }
  
  public void onAboveBubbleColumn(boolean dragDown, BlockPos pos) {
    if (level() instanceof net.minecraft.server.level.ServerLevel) {
      this.isAboveBubbleColumn = true;
      this.bubbleColumnDirectionIsDown = dragDown;
      if (getBubbleTime() == 0)
        setBubbleTime(60); 
    } 
    if (!isUnderWater() && this.random.nextInt(100) == 0) {
      level().playLocalSound(getX(), getY(), getZ(), getSwimSplashSound(), getSoundSource(), 1.0F, 0.8F + 0.4F * this.random.nextFloat(), false);
      level().addParticle(ParticleTypes.SPLASH, getX() + (double)this.random.nextFloat(), getY() + 0.7D, getZ() + (double)this.random.nextFloat(), 0.0D, 0.0D, 0.0D);
      gameEvent(GameEvent.SPLASH, getControllingPassenger());
    } 
  }
  
  public void push(Entity entity) {
    if (entity instanceof AbstractBoat) {
      if ((entity.getBoundingBox()).minY < (getBoundingBox()).maxY)
        super.push(entity); 
    } else if ((entity.getBoundingBox()).minY <= (getBoundingBox()).minY) {
      super.push(entity);
    } 
  }
  
  public void animateHurt(float yaw) {
    setHurtDir(-getHurtDir());
    setHurtTime(10);
    setDamage(getDamage() * 11.0F);
  }
  
  public boolean isPickable() {
    return !isRemoved();
  }
  
  public InterpolationHandler getInterpolation() {
    return this.interpolation;
  }
  
  public Direction getMotionDirection() {
    return getDirection().getClockWise();
  }
  
  public void tick() {
    this.oldStatus = this.status;
    this.status = getStatus();
    if (this.status == Status.UNDER_WATER || this.status == Status.UNDER_FLOWING_WATER) {
      this.outOfControlTicks++;
    } else {
      this.outOfControlTicks = 0.0F;
    } 
    if (!level().isClientSide() && this.outOfControlTicks >= 60.0F)
      ejectPassengers(); 
    if (getHurtTime() > 0)
      setHurtTime(getHurtTime() - 1); 
    if (getDamage() > 0.0F)
      setDamage(getDamage() - 1.0F); 
    super.tick();
    this.interpolation.interpolate();
    if (isLocalInstanceAuthoritative()) {
      if (!(getFirstPassenger() instanceof Player))
        setPaddleState(false, false); 
      floatBoat();
      if (level().isClientSide()) {
        controlBoat();
        level().sendPacketToServer(new ServerboundPaddleBoatPacket(getPaddleState(0), getPaddleState(1)));
      } 
      move(MoverType.SELF, getDeltaMovement());
    } else {
      setDeltaMovement(Vec3.ZERO);
    } 
    applyEffectsFromBlocks();
    applyEffectsFromBlocks();
    tickBubbleColumn();
    for (int i = 0; i <= 1; i++) {
      if (getPaddleState(i)) {
        if (!isSilent() && (double)(this.paddlePositions[i] % 6.2831855F) <= 0.7853981852531433D && (double)((this.paddlePositions[i] + 0.3926991F) % 6.2831855F) >= 0.7853981852531433D) {
          SoundEvent sound = getPaddleSound();
          if (sound != null) {
            Vec3 viewVector = getViewVector(1.0F);
            double dx = (i == 1) ? -viewVector.z : viewVector.z;
            double dz = (i == 1) ? viewVector.x : -viewVector.x;
            level().playSound(null, getX() + dx, getY(), getZ() + dz, sound, getSoundSource(), 1.0F, 0.8F + 0.4F * this.random.nextFloat());
          } 
        } 
        this.paddlePositions[i] = this.paddlePositions[i] + 0.3926991F;
      } else {
        this.paddlePositions[i] = 0.0F;
      } 
    } 
    List<Entity> entities = level().getEntities(this, getBoundingBox().inflate(0.20000000298023224D, -0.009999999776482582D, 0.20000000298023224D), EntitySelector.pushableBy(this));
    if (!entities.isEmpty()) {
      boolean addNewPassengers = (!level().isClientSide() && !(getControllingPassenger() instanceof Player));
      for (Entity entity : entities) {
        if (entity.hasPassenger(this))
          continue; 
        if (addNewPassengers && 
          getPassengers().size() < getMaxPassengers() && 
          !entity.isPassenger() && 
          hasEnoughSpaceFor(entity) && entity instanceof LivingEntity && 
          
          !entity.is(EntityTypeTags.CANNOT_BE_PUSHED_ONTO_BOATS)) {
          entity.startRiding(this);
          continue;
        } 
        push(entity);
      } 
    } 
  }
  
  private void tickBubbleColumn() {
    if (level().isClientSide()) {
      int clientBubbleTime = getBubbleTime();
      if (clientBubbleTime > 0) {
        this.bubbleMultiplier += 0.05F;
      } else {
        this.bubbleMultiplier -= 0.1F;
      } 
      this.bubbleMultiplier = Mth.clamp(this.bubbleMultiplier, 0.0F, 1.0F);
      this.bubbleAngleO = this.bubbleAngle;
      this.bubbleAngle = 10.0F * (float)Math.sin(0.5D * (double)this.tickCount) * this.bubbleMultiplier;
    } else {
      if (!this.isAboveBubbleColumn)
        setBubbleTime(0); 
      int bubbleTime = getBubbleTime();
      if (bubbleTime > 0) {
        bubbleTime--;
        setBubbleTime(bubbleTime);
        int diff = 60 - bubbleTime - 1;
        if (diff > 0 && 
          bubbleTime == 0) {
          setBubbleTime(0);
          Vec3 movement = getDeltaMovement();
          if (this.bubbleColumnDirectionIsDown) {
            setDeltaMovement(movement.add(0.0D, -0.7D, 0.0D));
            ejectPassengers();
          } else {
            setDeltaMovement(movement.x, hasPassenger((Predicate<Entity>)(e -> e instanceof Player)) ? 2.7D : 0.6D, movement.z);
          } 
        } 
        this.isAboveBubbleColumn = false;
      } 
    } 
  }
  
  protected SoundEvent getPaddleSound() {
    switch (getStatus().ordinal()) {
      case 0:
      case 1:
      case 2:
      
      case 3:
      
      default:
        break;
    } 
    return 

      
      null;
  }
  
  public void setPaddleState(boolean left, boolean right) {
    this.entityData.set(DATA_ID_PADDLE_LEFT, Boolean.valueOf(left));
    this.entityData.set(DATA_ID_PADDLE_RIGHT, Boolean.valueOf(right));
  }
  
  public float getRowingTime(int side, float a) {
    if (getPaddleState(side))
      return Mth.clampedLerp(a, this.paddlePositions[side] - 0.3926991F, this.paddlePositions[side]); 
    return 0.0F;
  }
  
  public Leashable.LeashData getLeashData() {
    return this.leashData;
  }
  
  public void setLeashData(Leashable.LeashData leashData) {
    this.leashData = leashData;
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.88F * getBbHeight()), (double)(0.64F * getBbWidth()));
  }
  
  public boolean supportQuadLeash() {
    return true;
  }
  
  public Vec3[] getQuadLeashOffsets() {
    return Leashable.createQuadLeashOffsets(this, 0.0D, 0.64D, 0.382D, 0.88D);
  }
  
  public enum Status {
    IN_WATER, UNDER_WATER, UNDER_FLOWING_WATER, ON_LAND, IN_AIR;
  }
  
  private Status getStatus() {
    Status waterStatus = isUnderwater();
    if (waterStatus != null) {
      this.waterLevel = (getBoundingBox()).maxY;
      return waterStatus;
    } 
    if (checkInWater())
      return Status.IN_WATER; 
    float friction = getGroundFriction();
    if (friction > 0.0F) {
      this.landFriction = friction;
      return Status.ON_LAND;
    } 
    return Status.IN_AIR;
  }
  
  public float getWaterLevelAbove() {
    AABB aabb = getBoundingBox();
    int minX = Mth.floor(aabb.minX);
    int maxX = Mth.ceil(aabb.maxX);
    int minY = Mth.floor(aabb.maxY);
    int maxY = Mth.ceil(aabb.maxY - this.lastYd);
    int minZ = Mth.floor(aabb.minZ);
    int maxZ = Mth.ceil(aabb.maxZ);
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    int y;
    label24: for (y = minY; y < maxY; y++) {
      float blockHeight = 0.0F;
      for (int x = minX; x < maxX; x++) {
        for (int z = minZ; z < maxZ; z++) {
          pos.set(x, y, z);
          FluidState fluidState = level().getFluidState(pos);
          if (fluidState.is(FluidTags.WATER))
            blockHeight = Math.max(blockHeight, fluidState.getHeight(level(), pos)); 
          if (blockHeight >= 1.0F)
            continue label24; 
        } 
      } 
      if (blockHeight < 1.0F)
        return (float)pos.getY() + blockHeight; 
    } 
    return (float)(maxY + 1);
  }
  
  public float getGroundFriction() {
    AABB bb = getBoundingBox();
    AABB box = new AABB(bb.minX, bb.minY - 0.001D, bb.minZ, bb.maxX, bb.minY, bb.maxZ);
    int x0 = Mth.floor(box.minX) - 1;
    int x1 = Mth.ceil(box.maxX) + 1;
    int y0 = Mth.floor(box.minY) - 1;
    int y1 = Mth.ceil(box.maxY) + 1;
    int z0 = Mth.floor(box.minZ) - 1;
    int z1 = Mth.ceil(box.maxZ) + 1;
    VoxelShape boatShape = Shapes.create(box);
    float friction = 0.0F;
    int count = 0;
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    for (int x = x0; x < x1; x++) {
      for (int z = z0; z < z1; z++) {
        int edges = ((x == x0 || x == x1 - 1) ? 1 : 0) + ((z == z0 || z == z1 - 1) ? 1 : 0);
        if (edges != 2)
          for (int y = y0; y < y1; y++) {
            if (edges <= 0 || (y != y0 && y != y1 - 1)) {
              blockPos.set(x, y, z);
              BlockState blockState = level().getBlockState(blockPos);
              if (!(blockState.getBlock() instanceof net.minecraft.world.level.block.LilyPadBlock))
                if (Shapes.joinIsNotEmpty(blockState.getCollisionShape(level(), blockPos).move(blockPos), boatShape, BooleanOp.AND)) {
                  friction += blockState.getBlock().getFriction();
                  count++;
                }  
            } 
          }  
      } 
    } 
    return friction / (float)count;
  }
  
  private boolean checkInWater() {
    AABB bb = getBoundingBox();
    int minX = Mth.floor(bb.minX);
    int maxX = Mth.ceil(bb.maxX);
    int minY = Mth.floor(bb.minY);
    int maxY = Mth.ceil(bb.minY + 0.001D);
    int minZ = Mth.floor(bb.minZ);
    int maxZ = Mth.ceil(bb.maxZ);
    boolean inWater = false;
    this.waterLevel = -1.7976931348623157E308D;
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int x = minX; x < maxX; x++) {
      for (int y = minY; y < maxY; y++) {
        for (int z = minZ; z < maxZ; z++) {
          pos.set(x, y, z);
          FluidState fluidState = level().getFluidState(pos);
          if (fluidState.is(FluidTags.WATER)) {
            float height = (float)y + fluidState.getHeight(level(), pos);
            this.waterLevel = Math.max((double)height, this.waterLevel);
            inWater |= (bb.minY < (double)height) ? true : false;
          } 
        } 
      } 
    } 
    return inWater;
  }
  
  private Status isUnderwater() {
    AABB aabb = getBoundingBox();
    double maxY = aabb.maxY + 0.001D;
    int x0 = Mth.floor(aabb.minX);
    int x1 = Mth.ceil(aabb.maxX);
    int y0 = Mth.floor(aabb.maxY);
    int y1 = Mth.ceil(maxY);
    int z0 = Mth.floor(aabb.minZ);
    int z1 = Mth.ceil(aabb.maxZ);
    boolean underWater = false;
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int x = x0; x < x1; x++) {
      for (int y = y0; y < y1; y++) {
        for (int z = z0; z < z1; z++) {
          pos.set(x, y, z);
          FluidState fluidState = level().getFluidState(pos);
          if (fluidState.is(FluidTags.WATER) && 
            maxY < (double)((float)pos.getY() + fluidState.getHeight(level(), pos)))
            if (fluidState.isSource()) {
              underWater = true;
            } else {
              return Status.UNDER_FLOWING_WATER;
            }  
        } 
      } 
    } 
    return underWater ? Status.UNDER_WATER : null;
  }
  
  protected double getDefaultGravity() {
    return 0.04D;
  }
  
  private void floatBoat() {
    double vspeed = -getGravity();
    double buoyancy = 0.0D;
    float invFriction = 0.05F;
    if (this.oldStatus == Status.IN_AIR && this.status != Status.IN_AIR && this.status != Status.ON_LAND) {
      this.waterLevel = getY(1.0D);
      double targetY = (double)(getWaterLevelAbove() - getBbHeight()) + 0.101D;
      if (level().noCollision(this, getBoundingBox().move(0.0D, targetY - getY(), 0.0D))) {
        setPos(getX(), targetY, getZ());
        setDeltaMovement(getDeltaMovement().multiply(1.0D, 0.0D, 1.0D));
        this.lastYd = 0.0D;
      } 
      this.status = Status.IN_WATER;
    } else {
      if (this.status == Status.IN_WATER) {
        buoyancy = (this.waterLevel - getY()) / (double)getBbHeight();
        invFriction = 0.9F;
      } else if (this.status == Status.UNDER_FLOWING_WATER) {
        vspeed = -7.0E-4D;
        invFriction = 0.9F;
      } else if (this.status == Status.UNDER_WATER) {
        buoyancy = 0.009999999776482582D;
        invFriction = 0.45F;
      } else if (this.status == Status.IN_AIR) {
        invFriction = 0.9F;
      } else if (this.status == Status.ON_LAND) {
        invFriction = this.landFriction;
        if (getControllingPassenger() instanceof Player)
          this.landFriction /= 2.0F; 
      } 
      Vec3 movement = getDeltaMovement();
      setDeltaMovement(movement.x * (double)invFriction, movement.y + vspeed, movement.z * (double)invFriction);
      this.deltaRotation *= invFriction;
      if (buoyancy > 0.0D) {
        Vec3 deltaMovement = getDeltaMovement();
        setDeltaMovement(deltaMovement.x, (deltaMovement.y + buoyancy * 
            
            getDefaultGravity() / 0.65D) * 0.75D, deltaMovement.z);
      } 
    } 
  }
  
  protected float getAirDrag() {
    return 1.0F;
  }
  
  private void controlBoat() {
    if (!isVehicle())
      return; 
    float acceleration = 0.0F;
    if (this.inputLeft)
      this.deltaRotation--; 
    if (this.inputRight)
      this.deltaRotation++; 
    if (this.inputRight != this.inputLeft && !this.inputUp && !this.inputDown)
      acceleration += 0.005F; 
    setYRot(getYRot() + this.deltaRotation);
    if (this.inputUp)
      acceleration += 0.04F; 
    if (this.inputDown)
      acceleration -= 0.005F; 
    setDeltaMovement(getDeltaMovement().add(
          (double)(Mth.sin((double)(-getYRot() * 0.017453292F)) * acceleration), 0.0D, 
          
          (double)(Mth.cos((double)(getYRot() * 0.017453292F)) * acceleration)));
    setPaddleState(((this.inputRight && !this.inputLeft) || this.inputUp), ((this.inputLeft && !this.inputRight) || this.inputUp));
  }
  
  protected float getSinglePassengerXOffset() {
    return 0.0F;
  }
  
  public boolean hasEnoughSpaceFor(Entity entity) {
    return (entity.getBbWidth() < getBbWidth());
  }
  
  protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
    super.positionRider(passenger, moveFunction);
    if (passenger.is(EntityTypeTags.CAN_TURN_IN_BOATS))
      return; 
    passenger.setYRot(passenger.getYRot() + this.deltaRotation);
    passenger.setYHeadRot(passenger.getYHeadRot() + this.deltaRotation);
    clampRotation(passenger);
    if (passenger instanceof Animal) {
      Animal animal = (Animal)passenger;
      if (getPassengers().size() == getMaxPassengers()) {
        int rotationOffset = (passenger.getId() % 2 == 0) ? 90 : 270;
        passenger.setYBodyRot(animal.yBodyRot + (float)rotationOffset);
        passenger.setYHeadRot(passenger.getYHeadRot() + (float)rotationOffset);
      } 
    } 
  }
  
  public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    Vec3 direction = getCollisionHorizontalEscapeVector((double)(getBbWidth() * Mth.SQRT_OF_TWO), (double)passenger.getBbWidth(), passenger.getYRot());
    double targetX = getX() + direction.x;
    double targetZ = getZ() + direction.z;
    BlockPos targetBlockPos = BlockPos.containing(targetX, (getBoundingBox()).maxY, targetZ);
    BlockPos belowBlockPos = targetBlockPos.below();
    if (!level().isWaterAt(belowBlockPos)) {
      List<Vec3> targets = Lists.newArrayList();
      double targetFloor = level().getBlockFloorHeight(targetBlockPos);
      if (DismountHelper.isBlockFloorValid(targetFloor))
        targets.add(new Vec3(targetX, (double)targetBlockPos.getY() + targetFloor, targetZ)); 
      double belowFloor = level().getBlockFloorHeight(belowBlockPos);
      if (DismountHelper.isBlockFloorValid(belowFloor))
        targets.add(new Vec3(targetX, (double)belowBlockPos.getY() + belowFloor, targetZ)); 
      for (UnmodifiableIterator<Pose> unmodifiableIterator = passenger.getDismountPoses().iterator(); unmodifiableIterator.hasNext(); ) {
        Pose dismountPose = unmodifiableIterator.next();
        for (Vec3 target : targets) {
          if (DismountHelper.canDismountTo(level(), target, passenger, dismountPose)) {
            passenger.setPose(dismountPose);
            return target;
          } 
        } 
      } 
    } 
    return super.getDismountLocationForPassenger(passenger);
  }
  
  protected void clampRotation(Entity passenger) {
    passenger.setYBodyRot(getYRot());
    float delta = Mth.wrapDegrees(passenger.getYRot() - getYRot());
    float targetDelta = Mth.clamp(delta, -105.0F, 105.0F);
    passenger.yRotO += targetDelta - delta;
    passenger.setYRot(passenger.getYRot() + targetDelta - delta);
    passenger.setYHeadRot(passenger.getYRot());
  }
  
  public void onPassengerTurned(Entity passenger) {
    clampRotation(passenger);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    writeLeashData(output, this.leashData);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    readLeashData(input);
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    InteractionResult superInteraction = super.interact(player, hand, location);
    if (superInteraction != InteractionResult.PASS)
      return superInteraction; 
    if (!player.isSecondaryUseActive() && this.outOfControlTicks < 60.0F && (level().isClientSide() || player.startRiding(this)))
      return InteractionResult.SUCCESS; 
    return InteractionResult.PASS;
  }
  
  public void remove(Entity.RemovalReason reason) {
    if (!level().isClientSide() && reason.shouldDestroy() && isLeashed())
      dropLeash(); 
    super.remove(reason);
  }
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {
    this.lastYd = (getDeltaMovement()).y;
    if (isPassenger())
      return; 
    if (onGround) {
      resetFallDistance();
    } else if (!level().getFluidState(blockPosition().below()).is(FluidTags.WATER) && 
      ya < 0.0D) {
      this.fallDistance -= (double)(float)ya;
    } 
  }
  
  public boolean getPaddleState(int side) {
    return ((Boolean)this.entityData.get((side == 0) ? DATA_ID_PADDLE_LEFT : DATA_ID_PADDLE_RIGHT) && getControllingPassenger() != null);
  }
  
  private void setBubbleTime(int val) {
    this.entityData.set(DATA_ID_BUBBLE_TIME, Integer.valueOf(val));
  }
  
  private int getBubbleTime() {
    return this.entityData.get(DATA_ID_BUBBLE_TIME);
  }
  
  public float getBubbleAngle(float a) {
    return Mth.lerp(a, this.bubbleAngleO, this.bubbleAngle);
  }
  
  protected boolean canAddPassenger(Entity passenger) {
    return (getPassengers().size() < getMaxPassengers() && !isEyeInFluid(FluidTags.WATER));
  }
  
  protected int getMaxPassengers() {
    return 2;
  }
  
  public LivingEntity getControllingPassenger() {
    Entity entity = getFirstPassenger();
    LivingEntity passenger = (LivingEntity)entity;
    return (entity instanceof LivingEntity) ? passenger : super.getControllingPassenger();
  }
  
  public void setInput(boolean left, boolean right, boolean up, boolean down) {
    this.inputLeft = left;
    this.inputRight = right;
    this.inputUp = up;
    this.inputDown = down;
  }
  
  public boolean isUnderWater() {
    return (this.status == Status.UNDER_WATER || this.status == Status.UNDER_FLOWING_WATER);
  }
  
  protected final Item getDropItem() {
    return this.dropItem.get();
  }
  
  public final ItemStack getPickResult() {
    return new ItemStack(this.dropItem.get());
  }
  
  protected AABB modifyPassengerFluidInteractionBox(AABB passengerBox) {
    if (isUnderWater())
      return passengerBox; 
    AABB boatBox = getBoundingBox();
    if (boatBox.maxY >= passengerBox.maxY)
      return null; 
    double minY = Math.max(passengerBox.minY, boatBox.maxY);
    return new AABB(passengerBox.minX, minY, passengerBox.minZ, passengerBox.maxX, passengerBox.maxY, passengerBox.maxZ);
  }
  
  protected abstract double rideHeight(EntityDimensions paramEntityDimensions);
}
