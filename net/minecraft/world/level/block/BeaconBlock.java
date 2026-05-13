package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class BeaconBlock extends BaseEntityBlock implements BeaconBeamBlock {
  public static final MapCodec<BeaconBlock> CODEC = simpleCodec(BeaconBlock::new);
  
  public MapCodec<BeaconBlock> codec() {
    return CODEC;
  }
  
  public BeaconBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public DyeColor getColor() {
    return DyeColor.WHITE;
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new BeaconBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.BEACON, BeaconBlockEntity::tick);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!level.isClientSide()) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof BeaconBlockEntity) {
        BeaconBlockEntity beacon = (BeaconBlockEntity)blockEntity;
        player.openMenu(beacon);
        player.awardStat(Stats.INTERACT_WITH_BEACON);
      } 
    } 
    return InteractionResult.SUCCESS;
  }
}
