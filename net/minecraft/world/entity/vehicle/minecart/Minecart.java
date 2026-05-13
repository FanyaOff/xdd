package net.minecraft.world.entity.vehicle.minecart;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Minecart extends AbstractMinecart {
  private float rotationOffset;
  
  private float playerRotationOffset;
  
  public Minecart(EntityType<?> type, Level level) {
    super(type, level);
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    if (!player.isSecondaryUseActive() && !isVehicle() && (level().isClientSide() || player.startRiding(this))) {
      this.playerRotationOffset = this.rotationOffset;
      if (!level().isClientSide())
        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS; 
      return InteractionResult.SUCCESS;
    } 
    return InteractionResult.PASS;
  }
  
  protected Item getDropItem() {
    return Items.MINECART;
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.MINECART);
  }
  
  public void activateMinecart(ServerLevel level, int xt, int yt, int zt, boolean state) {
    if (state) {
      if (isVehicle())
        ejectPassengers(); 
      if (getHurtTime() == 0) {
        setHurtDir(-getHurtDir());
        setHurtTime(10);
        setDamage(50.0F);
        markHurt();
      } 
    } 
  }
  
  public boolean isRideable() {
    return true;
  }
  
  public void tick() {
    double lastKnownYRot = (double)getYRot();
    Vec3 lastKnownPos = position();
    super.tick();
    double tickDiff = ((double)getYRot() - lastKnownYRot) % 360.0D;
    if (level().isClientSide() && lastKnownPos.distanceTo(position()) > 0.01D) {
      this.rotationOffset += (float)tickDiff;
      this.rotationOffset %= 360.0F;
    } 
  }
  
  protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
    super.positionRider(passenger, moveFunction);
    if (level().isClientSide() && passenger instanceof Player) {
      Player player = (Player)passenger;
      if (player.shouldRotateWithMinecart() && useExperimentalMovement(level())) {
        float yRot = (float)Mth.rotLerp(0.5D, (double)this.playerRotationOffset, (double)this.rotationOffset);
        player.setYRot(player.getYRot() - (yRot - this.playerRotationOffset));
        this.playerRotationOffset = yRot;
      } 
    } 
  }
}
