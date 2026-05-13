package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.TestBlockMode;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

public class TestBlock extends BaseEntityBlock implements GameMasterBlock {
  public static final MapCodec<TestBlock> CODEC = simpleCodec(TestBlock::new);
  
  public static final EnumProperty<TestBlockMode> MODE = BlockStateProperties.TEST_BLOCK_MODE;
  
  public TestBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new TestBlockEntity(worldPosition, blockState);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockItemStateProperties stateProperties = context.getItemInHand().<BlockItemStateProperties>get(DataComponents.BLOCK_STATE);
    BlockState toPlace = defaultBlockState();
    if (stateProperties != null) {
      TestBlockMode mode = stateProperties.<TestBlockMode>get(MODE);
      if (mode != null)
        toPlace = toPlace.setValue(MODE, mode); 
    } 
    return toPlace;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(new Property[] { MODE });
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    TestBlockEntity testBlockEntity;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof TestBlockEntity) {
      testBlockEntity = (TestBlockEntity)blockEntity;
    } else {
      return InteractionResult.PASS;
    } 
    if (!player.canUseGameMasterBlocks())
      return InteractionResult.PASS; 
    if (level.isClientSide())
      player.openTestBlock(testBlockEntity); 
    return InteractionResult.SUCCESS;
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    TestBlockEntity testBlock = getServerTestBlockEntity(level, pos);
    if (testBlock == null)
      return; 
    testBlock.reset();
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    TestBlockEntity testBlock = getServerTestBlockEntity(level, pos);
    if (testBlock == null)
      return; 
    if (testBlock.getMode() == TestBlockMode.START)
      return; 
    boolean shouldTrigger = level.hasNeighborSignal(pos);
    boolean isPowered = testBlock.isPowered();
    if (shouldTrigger && !isPowered) {
      testBlock.setPowered(true);
      testBlock.trigger();
    } else if (!shouldTrigger && isPowered) {
      testBlock.setPowered(false);
    } 
  }
  
  private static TestBlockEntity getServerTestBlockEntity(Level level, BlockPos pos) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      BlockEntity blockEntity = serverLevel.getBlockEntity(pos);
      if (blockEntity instanceof TestBlockEntity) {
        TestBlockEntity testBlockEntity = (TestBlockEntity)blockEntity;
        return testBlockEntity;
      } 
    } 
    return null;
  }
  
  public int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    if (state.getValue(MODE) != TestBlockMode.START)
      return 0; 
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof TestBlockEntity) {
      TestBlockEntity testBlock = (TestBlockEntity)blockEntity;
      return testBlock.isPowered() ? 15 : 0;
    } 
    return 0;
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    ItemStack itemStack = super.getCloneItemStack(level, pos, state, includeData);
    return setModeOnStack(itemStack, (TestBlockMode)state.getValue(MODE));
  }
  
  public static ItemStack setModeOnStack(ItemStack itemStack, TestBlockMode mode) {
    itemStack.set(DataComponents.BLOCK_STATE, itemStack.<BlockItemStateProperties>getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).with(MODE, mode));
    return itemStack;
  }
  
  protected MapCodec<TestBlock> codec() {
    return CODEC;
  }
}
