package net.minecraft.world.level.block.entity;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class BarrelBlockEntity extends RandomizableContainerBlockEntity {
  private static final Component DEFAULT_NAME = Component.translatable("container.barrel");
  
  private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
  
  private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
      protected void onOpen(Level level, BlockPos pos, BlockState state) {
        BarrelBlockEntity.this.playSound(state, SoundEvents.BARREL_OPEN);
        BarrelBlockEntity.this.updateBlockState(state, true);
      }
      
      protected void onClose(Level level, BlockPos pos, BlockState state) {
        BarrelBlockEntity.this.playSound(state, SoundEvents.BARREL_CLOSE);
        BarrelBlockEntity.this.updateBlockState(state, false);
      }
      
      protected void openerCountChanged(Level level, BlockPos pos, BlockState blockState, int previous, int current) {}
      
      public boolean isOwnContainer(Player player) {
        if (player.containerMenu instanceof ChestMenu) {
          Container container = ((ChestMenu)player.containerMenu).getContainer();
          return (container == BarrelBlockEntity.this);
        } 
        return false;
      }
    };
  
  public BarrelBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.BARREL, worldPosition, blockState);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!trySaveLootTable(output))
      ContainerHelper.saveAllItems(output, this.items); 
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    if (!tryLoadLootTable(input))
      ContainerHelper.loadAllItems(input, this.items); 
  }
  
  public int getContainerSize() {
    return 27;
  }
  
  protected NonNullList<ItemStack> getItems() {
    return this.items;
  }
  
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }
  
  protected Component getDefaultName() {
    return DEFAULT_NAME;
  }
  
  protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return ChestMenu.threeRows(containerId, inventory, this);
  }
  
  public void startOpen(ContainerUser containerUser) {
    if (!this.remove && !containerUser.getLivingEntity().isSpectator())
      this.openersCounter.incrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(), containerUser.getContainerInteractionRange()); 
  }
  
  public void stopOpen(ContainerUser containerUser) {
    if (!this.remove && !containerUser.getLivingEntity().isSpectator())
      this.openersCounter.decrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState()); 
  }
  
  public List<ContainerUser> getEntitiesWithContainerOpen() {
    return this.openersCounter.getEntitiesWithContainerOpen(getLevel(), getBlockPos());
  }
  
  public void recheckOpen() {
    if (!this.remove)
      this.openersCounter.recheckOpeners(getLevel(), getBlockPos(), getBlockState()); 
  }
  
  private void updateBlockState(BlockState state, boolean isOpen) {
    this.level.setBlock(getBlockPos(), state.setValue(BarrelBlock.OPEN, Boolean.valueOf(isOpen)), 3);
  }
  
  private void playSound(BlockState state, SoundEvent event) {
    Vec3i direction = ((Direction)state.getValue(BarrelBlock.FACING)).getUnitVec3i();
    double x = (double)this.worldPosition.getX() + 0.5D + (double)direction.getX() / 2.0D;
    double y = (double)this.worldPosition.getY() + 0.5D + (double)direction.getY() / 2.0D;
    double z = (double)this.worldPosition.getZ() + 0.5D + (double)direction.getZ() / 2.0D;
    this.level.playSound(null, x, y, z, event, SoundSource.BLOCKS, 0.5F, this.level.getRandom().nextFloat() * 0.1F + 0.9F);
  }
}
