package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.redstone.Orientation;

public class SpongeBlock extends Block {
  public static final MapCodec<SpongeBlock> CODEC = simpleCodec(SpongeBlock::new);
  
  public static final int MAX_DEPTH = 6;
  
  public static final int MAX_COUNT = 64;
  
  public MapCodec<SpongeBlock> codec() {
    return CODEC;
  }
  
  private static final Direction[] ALL_DIRECTIONS = Direction.values();
  
  protected SpongeBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.is(state.getBlock()))
      return; 
    tryAbsorbWater(level, pos);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    tryAbsorbWater(level, pos);
    super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
  }
  
  protected void tryAbsorbWater(Level level, BlockPos pos) {
    if (removeWaterBreadthFirstSearch(level, pos)) {
      level.setBlock(pos, Blocks.WET_SPONGE.defaultBlockState(), 2);
      level.playSound(null, pos, SoundEvents.SPONGE_ABSORB, SoundSource.BLOCKS, 1.0F, 1.0F);
    } 
  }
  
  private boolean removeWaterBreadthFirstSearch(Level level, BlockPos startPos) {
    return (BlockPos.breadthFirstTraversal(startPos, 6, 65, (pos, consumer) -> {
          for (Direction direction : ALL_DIRECTIONS)
            consumer.accept(pos.relative(direction)); 
        }, pos -> {
          if (pos.equals(startPos))
            return BlockPos.TraversalNodeStatus.ACCEPT; 
          BlockState state = level.getBlockState(pos);
          FluidState fluidState = level.getFluidState(pos);
          if (!fluidState.is(FluidTags.WATER))
            return BlockPos.TraversalNodeStatus.SKIP; 
          Block patt0$temp = state.getBlock();
          if (patt0$temp instanceof BucketPickup) {
            BucketPickup bucketPickup = (BucketPickup)patt0$temp;
            if (!bucketPickup.pickupBlock(null, level, pos, state).isEmpty())
              return BlockPos.TraversalNodeStatus.ACCEPT; 
          } 
          if (state.getBlock() instanceof LiquidBlock) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
          } else if (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)) {
            BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            dropResources(state, level, pos, blockEntity);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
          } else {
            return BlockPos.TraversalNodeStatus.SKIP;
          } 
          return BlockPos.TraversalNodeStatus.ACCEPT;
        }) > 1);
  }
}
