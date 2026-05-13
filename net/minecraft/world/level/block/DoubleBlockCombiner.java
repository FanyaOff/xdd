package net.minecraft.world.level.block;

import java.util.function.BiPredicate;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class DoubleBlockCombiner {
  public static interface Combiner<S, T> {
    T acceptDouble(S param1S1, S param1S2);
    
    T acceptSingle(S param1S);
    
    T acceptNone();
  }
  
  public enum BlockType {
    SINGLE, FIRST, SECOND;
  }
  
  public static <S extends net.minecraft.world.level.block.entity.BlockEntity> NeighborCombineResult<S> combineWithNeigbour(BlockEntityType<S> entityType, Function<BlockState, BlockType> typeResolver, Function<BlockState, Direction> connectionResolver, Property<Direction> facingProperty, BlockState state, LevelAccessor level, BlockPos pos, BiPredicate<LevelAccessor, BlockPos> blockedChecker) {
    S blockEntity = entityType.getBlockEntity(level, pos);
    if (blockEntity == null)
      return Combiner::acceptNone; 
    if (blockedChecker.test(level, pos))
      return Combiner::acceptNone; 
    BlockType type = typeResolver.apply(state);
    boolean single = (type == BlockType.SINGLE);
    boolean isFirst = (type == BlockType.FIRST);
    if (single)
      return new NeighborCombineResult.Single<>(blockEntity); 
    BlockPos neighborPos = pos.relative(connectionResolver.apply(state));
    BlockState neighbourState = level.getBlockState(neighborPos);
    if (neighbourState.is(state.getBlock())) {
      BlockType neighbourType = typeResolver.apply(neighbourState);
      if (neighbourType != BlockType.SINGLE && type != neighbourType && neighbourState.getValue(facingProperty) == state.getValue(facingProperty)) {
        if (blockedChecker.test(level, neighborPos))
          return Combiner::acceptNone; 
        S neighbour = entityType.getBlockEntity(level, neighborPos);
        if (neighbour != null) {
          S first = isFirst ? blockEntity : neighbour;
          S second = isFirst ? neighbour : blockEntity;
          return new NeighborCombineResult.Double<>(first, second);
        } 
      } 
    } 
    return new NeighborCombineResult.Single<>(blockEntity);
  }
  
  public static interface NeighborCombineResult<S> {
    <T> T apply(DoubleBlockCombiner.Combiner<? super S, T> param1Combiner);
    
    public static final class Double<S> implements NeighborCombineResult<S> {
      private final S first;
      
      private final S second;
      
      public Double(S first, S second) {
        this.first = first;
        this.second = second;
      }
      
      public <T> T apply(DoubleBlockCombiner.Combiner<? super S, T> callback) {
        return callback.acceptDouble(this.first, this.second);
      }
    }
    
    public static final class Single<S> implements NeighborCombineResult<S> {
      private final S single;
      
      public Single(S single) {
        this.single = single;
      }
      
      public <T> T apply(DoubleBlockCombiner.Combiner<? super S, T> callback) {
        return callback.acceptSingle(this.single);
      }
    }
  }
}
