package net.minecraft.world.entity.vehicle.minecart;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class MinecartSpawner extends AbstractMinecart {
  private final BaseSpawner spawner = new BaseSpawner() {
      public void broadcastEvent(Level level, BlockPos pos, int id) {
        level.broadcastEntityEvent(MinecartSpawner.this, (byte)id);
      }
    };
  
  private final Runnable ticker;
  
  public MinecartSpawner(EntityType<? extends MinecartSpawner> type, Level level) {
    super(type, level);
    this.ticker = createTicker(level);
  }
  
  protected Item getDropItem() {
    return Items.MINECART;
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.MINECART);
  }
  
  private Runnable createTicker(Level level) {
    ServerLevel serverLevel = (ServerLevel)level;
    return (level instanceof ServerLevel) ? (() -> 
      this.spawner.serverTick(serverLevel, blockPosition())) : (() -> 
      this.spawner.clientTick(level, blockPosition()));
  }
  
  public BlockState getDefaultDisplayBlockState() {
    return Blocks.SPAWNER.defaultBlockState();
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.spawner.load(level(), blockPosition(), input);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    this.spawner.save(output);
  }
  
  public void handleEntityEvent(byte id) {
    this.spawner.onEventTriggered(level(), id);
  }
  
  public void tick() {
    super.tick();
    this.ticker.run();
  }
  
  public BaseSpawner getSpawner() {
    return this.spawner;
  }
}
