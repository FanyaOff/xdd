package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class VaultBlock extends BaseEntityBlock {
  public static final MapCodec<VaultBlock> CODEC = simpleCodec(VaultBlock::new);
  
  public static final Property<VaultState> STATE = BlockStateProperties.VAULT_STATE;
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty OMINOUS = BlockStateProperties.OMINOUS;
  
  public MapCodec<VaultBlock> codec() {
    return CODEC;
  }
  
  public VaultBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STATE, VaultState.INACTIVE).setValue(OMINOUS, Boolean.valueOf(false)));
  }
  
  public InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (itemStack.isEmpty() || state.getValue(STATE) != VaultState.ACTIVE)
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    if (level instanceof ServerLevel) {
      VaultBlockEntity vault;
      ServerLevel serverLevel = (ServerLevel)level;
      BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
      if (blockEntity instanceof VaultBlockEntity) {
        vault = (VaultBlockEntity)blockEntity;
      } else {
        return InteractionResult.TRY_WITH_EMPTY_HAND;
      } 
      VaultBlockEntity.Server.tryInsertKey(serverLevel, pos, state, vault.getConfig(), vault.getServerData(), vault.getSharedData(), player, itemStack);
    } 
    return InteractionResult.SUCCESS_SERVER;
  }
  
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new VaultBlockEntity(pos, state);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, STATE, OMINOUS);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    ServerLevel serverLevel = (ServerLevel)level;
    return (level instanceof ServerLevel) ? 
      VaultBlock.<VaultBlockEntity, T>createTickerHelper(type, BlockEntityTypes.VAULT, (innerLevel, pos, state, entity) -> VaultBlockEntity.Server.tick(serverLevel, pos, state, entity.getConfig(), entity.getServerData(), entity.getSharedData())) : 
      VaultBlock.<VaultBlockEntity, T>createTickerHelper(type, BlockEntityTypes.VAULT, (innerLevel, pos, state, entity) -> VaultBlockEntity.Client.tick(innerLevel, pos, state, entity.getClientData(), entity.getSharedData()));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }
  
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
}
