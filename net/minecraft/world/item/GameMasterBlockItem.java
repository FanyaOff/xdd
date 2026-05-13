package net.minecraft.world.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class GameMasterBlockItem extends BlockItem {
  public GameMasterBlockItem(Block block, Item.Properties properties) {
    super(block, properties);
  }
  
  protected BlockState getPlacementState(BlockPlaceContext context) {
    Player player = context.getPlayer();
    return (player == null || player.canUseGameMasterBlocks()) ? super.getPlacementState(context) : null;
  }
}
