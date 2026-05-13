package net.minecraft.world.entity.vehicle.minecart;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class MinecartFurnace extends AbstractMinecart {
  private static final EntityDataAccessor<Boolean> DATA_ID_FUEL = SynchedEntityData.defineId(MinecartFurnace.class, EntityDataSerializers.BOOLEAN);
  
  private static final int FUEL_TICKS_PER_ITEM = 3600;
  
  private static final int MAX_FUEL_TICKS = 32000;
  
  private static final short DEFAULT_FUEL = 0;
  
  private static final Vec3 DEFAULT_PUSH = Vec3.ZERO;
  
  private int fuel = 0;
  
  public Vec3 push = DEFAULT_PUSH;
  
  public MinecartFurnace(EntityType<? extends MinecartFurnace> type, Level level) {
    super(type, level);
  }
  
  public boolean isFurnace() {
    return true;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ID_FUEL, Boolean.valueOf(false));
  }
  
  public void tick() {
    super.tick();
    if (!level().isClientSide()) {
      if (this.fuel > 0)
        this.fuel--; 
      if (this.fuel <= 0)
        this.push = Vec3.ZERO; 
      setHasFuel((this.fuel > 0));
    } 
    if (hasFuel() && this.random.nextInt(4) == 0)
      level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8D, getZ(), 0.0D, 0.0D, 0.0D); 
  }
  
  protected double getMaxSpeed(ServerLevel level) {
    return isInWater() ? (super.getMaxSpeed(level) * 0.75D) : (super.getMaxSpeed(level) * 0.5D);
  }
  
  protected Item getDropItem() {
    return Items.FURNACE_MINECART;
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.FURNACE_MINECART);
  }
  
  protected Vec3 applyNaturalSlowdown(Vec3 deltaMovement) {
    Vec3 newDeltaMovement;
    if (this.push.lengthSqr() > 1.0E-7D) {
      this.push = calculateNewPushAlong(deltaMovement);
      newDeltaMovement = deltaMovement.multiply(0.8D, 0.0D, 0.8D).add(this.push);
      if (isInWater())
        newDeltaMovement = newDeltaMovement.scale(0.1D); 
    } else {
      newDeltaMovement = deltaMovement.multiply(0.98D, 0.0D, 0.98D);
    } 
    return super.applyNaturalSlowdown(newDeltaMovement);
  }
  
  private Vec3 calculateNewPushAlong(Vec3 deltaMovement) {
    double epsilonPushCheck = 1.0E-4D;
    double epsilonMovementCheck = 0.001D;
    if (this.push.horizontalDistanceSqr() > 1.0E-4D && deltaMovement.horizontalDistanceSqr() > 0.001D)
      return this.push.projectedOn(deltaMovement).normalize().scale(this.push.length()); 
    return this.push;
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (addFuel(player.position(), itemStack))
      itemStack.consume(1, player); 
    return InteractionResult.SUCCESS;
  }
  
  public boolean addFuel(Vec3 interactingPos, ItemStack itemStack) {
    if (itemStack.is(ItemTags.FURNACE_MINECART_FUEL) && this.fuel + 3600 <= 32000) {
      this.fuel += 3600;
    } else {
      return false;
    } 
    if (this.fuel > 0)
      this.push = position().subtract(interactingPos).horizontal(); 
    return true;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putDouble("PushX", this.push.x);
    output.putDouble("PushZ", this.push.z);
    output.putShort("Fuel", (short)this.fuel);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    double xPush = input.getDoubleOr("PushX", DEFAULT_PUSH.x);
    double zPush = input.getDoubleOr("PushZ", DEFAULT_PUSH.z);
    this.push = new Vec3(xPush, 0.0D, zPush);
    this.fuel = input.getShortOr("Fuel", (short)0);
  }
  
  protected boolean hasFuel() {
    return this.entityData.get(DATA_ID_FUEL);
  }
  
  protected void setHasFuel(boolean fuel) {
    this.entityData.set(DATA_ID_FUEL, Boolean.valueOf(fuel));
  }
  
  public BlockState getDefaultDisplayBlockState() {
    return Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH).setValue(FurnaceBlock.LIT, Boolean.valueOf(hasFuel()));
  }
}
