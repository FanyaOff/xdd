package net.minecraft.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEventListener;

public interface EntityBlock {
  BlockEntity newBlockEntity(BlockPos paramBlockPos, BlockState paramBlockState);
  
  default <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return null;
  }
  
  default <T extends BlockEntity> GameEventListener getListener(ServerLevel level, T blockEntity) {
    if (blockEntity instanceof GameEventListener.Provider) {
      GameEventListener.Provider<?> provider = (GameEventListener.Provider)blockEntity;
      return (GameEventListener)provider.getListener();
    } 
    return null;
  }
}
