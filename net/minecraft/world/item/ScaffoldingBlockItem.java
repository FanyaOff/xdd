package net.minecraft.world.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ScaffoldingBlockItem extends BlockItem {
  public ScaffoldingBlockItem(Block block, Item.Properties properties) {
    super(block, properties);
  }
  
  public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    Level level = context.getLevel();
    BlockState replacedState = level.getBlockState(pos);
    Block block = getBlock();
    if (replacedState.is(block)) {
      Direction direction;
      if (context.isSecondaryUseActive()) {
        direction = context.isInside() ? context.getClickedFace().getOpposite() : context.getClickedFace();
      } else {
        direction = (context.getClickedFace() == Direction.UP) ? context.getHorizontalDirection() : Direction.UP;
      } 
      int horizontalDistance = 0;
      BlockPos.MutableBlockPos placementPos = pos.mutable().move(direction);
      while (horizontalDistance < 7) {
        if (!level.isClientSide() && !level.isInWorldBounds(placementPos)) {
          Player player = context.getPlayer();
          int maxY = level.getMaxY();
          if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            if (placementPos.getY() > maxY) {
              serverPlayer.sendBuildLimitMessage(true, maxY);
              break;
            } 
            break;
          } 
          break;
        } 
        replacedState = level.getBlockState(placementPos);
        if (!replacedState.is(getBlock())) {
          if (replacedState.canBeReplaced(context))
            return BlockPlaceContext.at(context, placementPos, direction); 
          break;
        } 
        placementPos.move(direction);
        if (direction.getAxis().isHorizontal())
          horizontalDistance++; 
      } 
      return null;
    } 
    if (ScaffoldingBlock.getDistance(level, pos) == 7)
      return null; 
    return context;
  }
  
  protected boolean mustSurvive() {
    return false;
  }
}
