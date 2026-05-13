package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;

public abstract class AbstractSkullBlock extends BaseEntityBlock {
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  private final SkullBlock.Type type;
  
  public AbstractSkullBlock(SkullBlock.Type type, BlockBehaviour.Properties properties) {
    super(properties);
    this.type = type;
    registerDefaultState(this.stateDefinition.any().setValue(POWERED, Boolean.valueOf(false)));
  }
  
  protected abstract MapCodec<? extends AbstractSkullBlock> codec();
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new SkullBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    if (level.isClientSide()) {
      boolean isAnimated = (blockState.is(Blocks.DRAGON_HEAD) || 
        blockState.is(Blocks.DRAGON_WALL_HEAD) || 
        blockState.is(Blocks.PIGLIN_HEAD) || 
        blockState.is(Blocks.PIGLIN_WALL_HEAD));
      if (isAnimated)
        return createTickerHelper(type, BlockEntityTypes.SKULL, SkullBlockEntity::animation); 
    } 
    return null;
  }
  
  public SkullBlock.Type getType() {
    return this.type;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(POWERED);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState()
      .setValue(POWERED, Boolean.valueOf(context.getLevel().hasNeighborSignal(context.getClickedPos())));
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide())
      return; 
    boolean signal = level.hasNeighborSignal(pos);
    if (signal != (Boolean)state.getValue(POWERED))
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(signal)), 2); 
  }
}
