package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class TestInstanceBlock extends BaseEntityBlock implements GameMasterBlock {
  public static final MapCodec<TestInstanceBlock> CODEC = simpleCodec(TestInstanceBlock::new);
  
  public TestInstanceBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new TestInstanceBlockEntity(worldPosition, blockState);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    TestInstanceBlockEntity testInstance;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof TestInstanceBlockEntity) {
      testInstance = (TestInstanceBlockEntity)blockEntity;
    } else {
      return InteractionResult.PASS;
    } 
    if (!player.canUseGameMasterBlocks())
      return InteractionResult.PASS; 
    if (player.level().isClientSide())
      player.openTestInstanceBlock(testInstance); 
    return InteractionResult.SUCCESS;
  }
  
  protected MapCodec<TestInstanceBlock> codec() {
    return CODEC;
  }
}
