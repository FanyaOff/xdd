package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class JukeboxBlock extends BaseEntityBlock {
  public static final MapCodec<JukeboxBlock> CODEC = simpleCodec(JukeboxBlock::new);
  
  public MapCodec<JukeboxBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty HAS_RECORD = BlockStateProperties.HAS_RECORD;
  
  protected JukeboxBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(HAS_RECORD, Boolean.valueOf(false)));
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    super.setPlacedBy(level, pos, state, by, itemStack);
    TypedEntityData<BlockEntityType<?>> blockEntityData = itemStack.<TypedEntityData<BlockEntityType<?>>>get(DataComponents.BLOCK_ENTITY_DATA);
    if (blockEntityData != null && blockEntityData.contains("RecordItem"))
      level.setBlock(pos, state.setValue(HAS_RECORD, Boolean.valueOf(true)), 2); 
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if ((Boolean)state.getValue(HAS_RECORD)) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof JukeboxBlockEntity) {
        JukeboxBlockEntity jukebox = (JukeboxBlockEntity)blockEntity;
        jukebox.popOutTheItem();
        return InteractionResult.SUCCESS;
      } 
    } 
    return InteractionResult.PASS;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if ((Boolean)state.getValue(HAS_RECORD))
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    ItemStack toInsert = player.getItemInHand(hand);
    InteractionResult result = JukeboxPlayable.tryInsertIntoJukebox(level, pos, toInsert, player);
    if (!result.consumesAction())
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    return result;
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new JukeboxBlockEntity(worldPosition, blockState);
  }
  
  public boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof JukeboxBlockEntity) {
      JukeboxBlockEntity jukebox = (JukeboxBlockEntity)blockEntity;
      if (jukebox.getSongPlayer().isPlaying())
        return 15; 
    } 
    return 0;
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof JukeboxBlockEntity) {
      JukeboxBlockEntity jukebox = (JukeboxBlockEntity)blockEntity;
      return jukebox.getComparatorOutput();
    } 
    return 0;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HAS_RECORD);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    if ((Boolean)blockState.getValue(HAS_RECORD))
      return createTickerHelper(type, BlockEntityTypes.JUKEBOX, JukeboxBlockEntity::tick); 
    return null;
  }
}
