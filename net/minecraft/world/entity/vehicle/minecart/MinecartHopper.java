package net.minecraft.world.entity.vehicle.minecart;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class MinecartHopper extends AbstractMinecartContainer implements Hopper {
  private static final boolean DEFAULT_ENABLED = true;
  
  private boolean enabled = true;
  
  private boolean consumedItemThisFrame = false;
  
  public MinecartHopper(EntityType<? extends MinecartHopper> type, Level level) {
    super(type, level);
  }
  
  public BlockState getDefaultDisplayBlockState() {
    return Blocks.HOPPER.defaultBlockState();
  }
  
  public int getDefaultDisplayOffset() {
    return 1;
  }
  
  public int getContainerSize() {
    return 5;
  }
  
  public void activateMinecart(ServerLevel level, int xt, int yt, int zt, boolean state) {
    boolean newEnabled = !state;
    if (newEnabled != isEnabled())
      setEnabled(newEnabled); 
  }
  
  public boolean isEnabled() {
    return this.enabled;
  }
  
  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }
  
  public double getLevelX() {
    return getX();
  }
  
  public double getLevelY() {
    return getY() + 0.5D;
  }
  
  public double getLevelZ() {
    return getZ();
  }
  
  public boolean isGridAligned() {
    return false;
  }
  
  public void tick() {
    this.consumedItemThisFrame = false;
    super.tick();
    tryConsumeItems();
  }
  
  protected double makeStepAlongTrack(BlockPos pos, RailShape shape, double movementLeft) {
    double left = super.makeStepAlongTrack(pos, shape, movementLeft);
    tryConsumeItems();
    return left;
  }
  
  private void tryConsumeItems() {
    if (!level().isClientSide() && isAlive() && isEnabled() && !this.consumedItemThisFrame && 
      suckInItems()) {
      this.consumedItemThisFrame = true;
      setChanged();
    } 
  }
  
  public boolean suckInItems() {
    if (HopperBlockEntity.suckInItems(level(), this))
      return true; 
    List<ItemEntity> entities = (List)level().getEntitiesOfClass((Class)ItemEntity.class, getBoundingBox().inflate(0.25D, 0.0D, 0.25D), EntitySelector.ENTITY_STILL_ALIVE);
    for (ItemEntity entity : entities) {
      if (HopperBlockEntity.addItem(this, entity))
        return true; 
    } 
    return false;
  }
  
  protected Item getDropItem() {
    return Items.HOPPER_MINECART;
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.HOPPER_MINECART);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("Enabled", this.enabled);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.enabled = input.getBooleanOr("Enabled", true);
  }
  
  public AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return new HopperMenu(containerId, inventory, this);
  }
}
