package net.minecraft.world.entity.decoration;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.Validate;

public abstract class HangingEntity extends BlockAttachedEntity {
  private static final EntityDataAccessor<Direction> DATA_DIRECTION = SynchedEntityData.defineId(HangingEntity.class, EntityDataSerializers.DIRECTION);
  
  private static final Direction DEFAULT_DIRECTION = Direction.SOUTH;
  
  protected HangingEntity(EntityType<? extends HangingEntity> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected HangingEntity(EntityType<? extends HangingEntity> type, Level level, BlockPos pos) {
    this(type, level);
    this.pos = pos;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_DIRECTION, DEFAULT_DIRECTION);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (accessor.equals(DATA_DIRECTION))
      setDirection(getDirection()); 
  }
  
  public Direction getDirection() {
    return this.entityData.<Direction>get(DATA_DIRECTION);
  }
  
  protected void setDirectionRaw(Direction direction) {
    this.entityData.set(DATA_DIRECTION, direction);
  }
  
  protected void setDirection(Direction direction) {
    Objects.requireNonNull(direction);
    Validate.isTrue(direction.getAxis().isHorizontal());
    setDirectionRaw(direction);
    setYRot((float)(direction.get2DDataValue() * 90));
    this.yRotO = getYRot();
    recalculateBoundingBox();
  }
  
  protected void recalculateBoundingBox() {
    if (getDirection() == null)
      return; 
    AABB aabb = calculateBoundingBox(this.pos, getDirection());
    Vec3 center = aabb.getCenter();
    setPosRaw(center.x, center.y, center.z);
    setBoundingBox(aabb);
  }
  
  public boolean survives() {
    if (hasLevelCollision(getPopBox()))
      return false; 
    boolean isSupported = BlockPos.betweenClosedStream(calculateSupportBox()).allMatch(pos -> {
          BlockState state = level().getBlockState(pos);
          return (state.isSolid() || DiodeBlock.isDiode(state));
        });
    return (isSupported && canCoexist(false));
  }
  
  protected AABB calculateSupportBox() {
    return getBoundingBox().move(getDirection().step().mul(-0.5F)).deflate(1.0E-7D);
  }
  
  protected boolean canCoexist(boolean allowIntersectingSameType) {
    Predicate<HangingEntity> nonIntersectable = hangingEntity -> {
        boolean intersectsSameType = (!allowIntersectingSameType && hangingEntity.getType() == getType());
        boolean isSameDirection = (hangingEntity.getDirection() == getDirection());
        return (hangingEntity != this && (intersectsSameType || isSameDirection));
      };
    return !level().hasEntities(EntityTypeTest.forClass(HangingEntity.class), getPopBox(), nonIntersectable);
  }
  
  protected boolean hasLevelCollision(AABB popBox) {
    Level level = level();
    return (!level.noBlockCollision(this, popBox) || !level.noBorderCollision(this, popBox));
  }
  
  protected AABB getPopBox() {
    return getBoundingBox();
  }
  
  public ItemEntity spawnAtLocation(ServerLevel level, ItemStack itemStack, float yOffs) {
    ItemEntity entity = new ItemEntity(level(), getX() + (double)((float)getDirection().getStepX() * 0.15F), getY() + (double)yOffs, getZ() + (double)((float)getDirection().getStepZ() * 0.15F), itemStack);
    entity.setDefaultPickUpDelay();
    level().addFreshEntity(entity);
    return entity;
  }
  
  public float rotate(Rotation rotation) {
    Direction direction = getDirection();
    if (direction.getAxis() != Direction.Axis.Y) {
      switch (rotation) {
        case CLOCKWISE_180:
          direction = direction.getOpposite();
          break;
        case COUNTERCLOCKWISE_90:
          direction = direction.getCounterClockWise();
          break;
        case CLOCKWISE_90:
          direction = direction.getClockWise();
          break;
      } 
      setDirection(direction);
    } 
    float angle = Mth.wrapDegrees(getYRot());
    switch (rotation) {
      case CLOCKWISE_180:
      
      case COUNTERCLOCKWISE_90:
      
      case CLOCKWISE_90:
      
      default:
        break;
    } 
    return 


      
      angle;
  }
  
  public float mirror(Mirror mirror) {
    return rotate(mirror.getRotation(getDirection()));
  }
  
  protected abstract AABB calculateBoundingBox(BlockPos paramBlockPos, Direction paramDirection);
  
  public abstract void playPlacementSound();
}
