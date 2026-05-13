package net.minecraft.data.tags;

import java.util.Arrays;
import java.util.Collection;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.references.BlockItemId;
import net.minecraft.tags.BlockItemTagId;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public abstract class BlockItemTagsProvider {
  private final Function<BlockItemTagId, CombinedAppender> tagSupplier;
  
  protected BlockItemTagsProvider(Function<BlockItemTagId, CombinedAppender> tagSupplier) {
    this.tagSupplier = tagSupplier;
  }
  
  protected CombinedAppender tag(BlockItemTagId tag) {
    return this.tagSupplier.apply(tag);
  }
  
  protected abstract void run();
  
  public static CombinedAppender wrapForBlocks(final TagAppender<Block> appender) {
    return new CombinedAppender() {
        public BlockItemTagsProvider.CombinedAppender addAll(Stream<BlockItemId> ids) {
          appender.addAll(ids.map(BlockItemId::block));
          return this;
        }
        
        public BlockItemTagsProvider.CombinedAppender addTag(BlockItemTagId id) {
          appender.addTag(id.block());
          return this;
        }
      };
  }
  
  public static CombinedAppender wrapForItems(final TagAppender<Item> appender) {
    return new CombinedAppender() {
        public BlockItemTagsProvider.CombinedAppender addAll(Stream<BlockItemId> ids) {
          appender.addAll(ids.map(BlockItemId::item));
          return this;
        }
        
        public BlockItemTagsProvider.CombinedAppender addTag(BlockItemTagId id) {
          appender.addTag(id.item());
          return this;
        }
      };
  }
  
  public static interface CombinedAppender {
    CombinedAppender addAll(Stream<BlockItemId> param1Stream);
    
    CombinedAppender addTag(BlockItemTagId param1BlockItemTagId);
    
    default CombinedAppender add(BlockItemId... ids) {
      addAll(Arrays.stream(ids));
      return this;
    }
    
    default CombinedAppender addAll(Collection<BlockItemId> ids) {
      addAll(ids.stream());
      return this;
    }
  }
}
