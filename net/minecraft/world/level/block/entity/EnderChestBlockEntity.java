package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class EnderChestBlockEntity extends BlockEntity implements LidBlockEntity {
  private final ChestLidController chestLidController = new ChestLidController();
  
  private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
      protected void onOpen(Level level, BlockPos pos, BlockState blockState) {
        level.playSound(null, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.ENDER_CHEST_OPEN, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
      }
      
      protected void onClose(Level level, BlockPos pos, BlockState blockState) {
        level.playSound(null, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.ENDER_CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
      }
      
      protected void openerCountChanged(Level level, BlockPos pos, BlockState blockState, int previous, int current) {
        level.blockEvent(EnderChestBlockEntity.this.worldPosition, Blocks.ENDER_CHEST, 1, current);
      }
      
      public boolean isOwnContainer(Player player) {
        return player.getEnderChestInventory().isActiveChest(EnderChestBlockEntity.this);
      }
    };
  
  public EnderChestBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.ENDER_CHEST, worldPosition, blockState);
  }
  
  public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, EnderChestBlockEntity entity) {
    entity.chestLidController.tickLid();
  }
  
  public boolean triggerEvent(int b0, int b1) {
    if (b0 == 1) {
      this.chestLidController.shouldBeOpen((b1 > 0));
      return true;
    } 
    return super.triggerEvent(b0, b1);
  }
  
  public void startOpen(ContainerUser containerUser) {
    if (!this.remove && !containerUser.getLivingEntity().isSpectator())
      this.openersCounter.incrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(), containerUser.getContainerInteractionRange()); 
  }
  
  public void stopOpen(ContainerUser containerUser) {
    if (!this.remove && !containerUser.getLivingEntity().isSpectator())
      this.openersCounter.decrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState()); 
  }
  
  public boolean stillValid(Player player) {
    return Container.stillValidBlockEntity(this, player);
  }
  
  public void recheckOpen() {
    if (!this.remove)
      this.openersCounter.recheckOpeners(getLevel(), getBlockPos(), getBlockState()); 
  }
  
  public float getOpenNess(float a) {
    return this.chestLidController.getOpenness(a);
  }
}
