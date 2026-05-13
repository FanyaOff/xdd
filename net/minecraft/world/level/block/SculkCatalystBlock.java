package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SculkCatalystBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class SculkCatalystBlock extends BaseEntityBlock {
  public static final MapCodec<SculkCatalystBlock> CODEC = simpleCodec(SculkCatalystBlock::new);
  
  public MapCodec<SculkCatalystBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty PULSE = BlockStateProperties.BLOOM;
  
  private final IntProvider xpRange = ConstantInt.of(5);
  
  public SculkCatalystBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(PULSE, Boolean.valueOf(false)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(PULSE);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if ((Boolean)state.getValue(PULSE))
      level.setBlock(pos, state.setValue(PULSE, Boolean.valueOf(false)), 3); 
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new SculkCatalystBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    if (level.isClientSide())
      return null; 
    return createTickerHelper(type, BlockEntityTypes.SCULK_CATALYST, SculkCatalystBlockEntity::serverTick);
  }
  
  protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
    super.spawnAfterBreak(state, level, pos, tool, dropExperience);
    if (dropExperience)
      tryDropExperience(level, pos, tool, this.xpRange); 
  }
}
