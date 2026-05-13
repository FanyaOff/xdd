package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class SpawnerBlock extends BaseEntityBlock {
  public static final MapCodec<SpawnerBlock> CODEC = simpleCodec(SpawnerBlock::new);
  
  public MapCodec<SpawnerBlock> codec() {
    return CODEC;
  }
  
  protected SpawnerBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new SpawnerBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.MOB_SPAWNER, level.isClientSide() ? SpawnerBlockEntity::clientTick : SpawnerBlockEntity::serverTick);
  }
  
  protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
    super.spawnAfterBreak(state, level, pos, tool, dropExperience);
    if (dropExperience) {
      RandomSource random = level.getRandom();
      int magicCount = 15 + random.nextInt(15) + random.nextInt(15);
      popExperience(level, pos, magicCount);
    } 
  }
}
