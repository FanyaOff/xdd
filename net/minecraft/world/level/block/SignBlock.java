package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SignApplicator;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class SignBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE = Block.column(8.0D, 0.0D, 16.0D);
  
  private final WoodType type;
  
  protected SignBlock(WoodType type, BlockBehaviour.Properties properties) {
    super(properties);
    this.type = type;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  public boolean isPossibleToRespawnInThis(BlockState state) {
    return true;
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new SignBlockEntity(worldPosition, blockState);
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    SignBlockEntity sign;
    ServerLevel serverLevel;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof SignBlockEntity) {
      sign = (SignBlockEntity)blockEntity;
    } else {
      return InteractionResult.PASS;
    } 
    Item item = itemStack.getItem();
    SignApplicator applicator = (SignApplicator)item, signApplicator = (item instanceof SignApplicator) ? applicator : null;
    boolean hasApplicatorToUse = (signApplicator != null && player.mayBuild());
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return (hasApplicatorToUse || sign.isWaxed()) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    } 
    if (!hasApplicatorToUse || sign.isWaxed() || otherPlayerIsEditingSign(player, sign))
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    boolean isFrontText = sign.isFacingFrontText(player);
    if (signApplicator.canApplyToSign(sign.getText(isFrontText), itemStack, player) && signApplicator.tryApplyToSign(serverLevel, sign, isFrontText, itemStack, player)) {
      sign.executeClickCommandsIfPresent(serverLevel, player, pos, isFrontText);
      player.awardStat(Stats.ITEM_USED.get(itemStack.getItem()));
      serverLevel.gameEvent(GameEvent.BLOCK_CHANGE, sign.getBlockPos(), GameEvent.Context.of(player, sign.getBlockState()));
      itemStack.consume(1, player);
      return InteractionResult.SUCCESS;
    } 
    return InteractionResult.TRY_WITH_EMPTY_HAND;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    SignBlockEntity sign;
    ServerLevel serverLevel;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof SignBlockEntity) {
      sign = (SignBlockEntity)blockEntity;
    } else {
      return InteractionResult.PASS;
    } 
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      Util.pauseInIde(new IllegalStateException("Expected to only call this on server"));
      return InteractionResult.CONSUME;
    } 
    boolean isFrontText = sign.isFacingFrontText(player);
    boolean executedClickCommand = sign.executeClickCommandsIfPresent(serverLevel, player, pos, isFrontText);
    if (sign.isWaxed()) {
      serverLevel.playSound(null, sign.getBlockPos(), sign.getSignInteractionFailedSoundEvent(), SoundSource.BLOCKS);
      return InteractionResult.SUCCESS_SERVER;
    } 
    if (executedClickCommand)
      return InteractionResult.SUCCESS_SERVER; 
    if (!otherPlayerIsEditingSign(player, sign) && player.mayBuild() && hasEditableText(player, sign, isFrontText)) {
      openTextEdit(player, sign, isFrontText);
      return InteractionResult.SUCCESS_SERVER;
    } 
    return InteractionResult.PASS;
  }
  
  private boolean hasEditableText(Player player, SignBlockEntity sign, boolean isFrontText) {
    SignText text = sign.getText(isFrontText);
    return Arrays.<Component>stream(text.getMessages(player.isTextFilteringEnabled()))
      .allMatch(message -> (message.equals(CommonComponents.EMPTY) || message.getContents() instanceof net.minecraft.network.chat.contents.PlainTextContents));
  }
  
  public Vec3 getSignHitboxCenterPosition(BlockState state) {
    return new Vec3(0.5D, 0.5D, 0.5D);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  public WoodType type() {
    return this.type;
  }
  
  public static WoodType getWoodType(Block block) {
    SignBlock signBlock = (SignBlock)block;
    return (block instanceof SignBlock) ? signBlock.type() : WoodType.OAK;
  }
  
  public void openTextEdit(Player player, SignBlockEntity sign, boolean isFrontText) {
    sign.setAllowedPlayerEditor(player.getUUID());
    player.openTextEdit(sign, isFrontText);
  }
  
  private boolean otherPlayerIsEditingSign(Player player, SignBlockEntity sign) {
    UUID playerWhoMayEdit = sign.getPlayerWhoMayEdit();
    return (playerWhoMayEdit != null && !playerWhoMayEdit.equals(player.getUUID()));
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.SIGN, SignBlockEntity::tick);
  }
  
  protected abstract MapCodec<? extends SignBlock> codec();
  
  public abstract float getYRotationDegrees(BlockState paramBlockState);
}
