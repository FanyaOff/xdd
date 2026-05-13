package net.minecraft.world.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SignItem extends StandingAndWallBlockItem {
  public SignItem(Block sign, Block wallSign, Item.Properties properties) {
    super(sign, wallSign, Direction.DOWN, properties);
  }
  
  public SignItem(Item.Properties properties, Block sign, Block wallSign, Direction direction) {
    super(sign, wallSign, direction, properties);
  }
  
  protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, Player player, ItemStack itemStack, BlockState placedState) {
    boolean success = super.updateCustomBlockEntityTag(pos, level, player, itemStack, placedState);
    if (!level.isClientSide() && !success && player != null) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof SignBlockEntity) {
        SignBlockEntity signEntity = (SignBlockEntity)blockEntity;
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof SignBlock) {
          SignBlock sign = (SignBlock)block;
          sign.openTextEdit(player, signEntity, true);
        } 
      } 
    } 
    return success;
  }
}
