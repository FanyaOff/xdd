package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

public class StructureBlock extends BaseEntityBlock implements GameMasterBlock {
  public static final MapCodec<StructureBlock> CODEC = simpleCodec(StructureBlock::new);
  
  public MapCodec<StructureBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<StructureMode> MODE = BlockStateProperties.STRUCTUREBLOCK_MODE;
  
  protected StructureBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(MODE, StructureMode.LOAD));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new StructureBlockEntity(worldPosition, blockState);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof StructureBlockEntity) {
      StructureBlockEntity structureBlockEntity = (StructureBlockEntity)blockEntity;
      return structureBlockEntity.usedBy(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    } 
    return InteractionResult.PASS;
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    if (level.isClientSide())
      return; 
    if (by != null) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof StructureBlockEntity) {
        StructureBlockEntity structureBlockEntity = (StructureBlockEntity)blockEntity;
        structureBlockEntity.createdBy(by);
      } 
    } 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(MODE);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    ServerLevel serverLevel;
    StructureBlockEntity structureBlock;
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return;
    } 
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof StructureBlockEntity) {
      structureBlock = (StructureBlockEntity)blockEntity;
    } else {
      return;
    } 
    boolean shouldTrigger = level.hasNeighborSignal(pos);
    boolean isPowered = structureBlock.isPowered();
    if (shouldTrigger && !isPowered) {
      structureBlock.setPowered(true);
      trigger(serverLevel, structureBlock);
    } else if (!shouldTrigger && isPowered) {
      structureBlock.setPowered(false);
    } 
  }
  
  private void trigger(ServerLevel level, StructureBlockEntity structureBlock) {
    switch (structureBlock.getMode()) {
      case SAVE:
        structureBlock.saveStructure(false);
        break;
      case LOAD:
        structureBlock.placeStructure(level);
        break;
      case CORNER:
        structureBlock.unloadStructure();
        break;
    } 
  }
}
