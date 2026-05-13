package net.minecraft.data.tags;

import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagKey;

public interface TagAppender<T> {
  TagAppender<T> add(ResourceKey<T> paramResourceKey);
  
  default TagAppender<T> add(ResourceKey<T>... elements) {
    return addAll(Arrays.stream(elements));
  }
  
  default TagAppender<T> addAll(Collection<ResourceKey<T>> elements) {
    elements.forEach(this::add);
    return this;
  }
  
  default TagAppender<T> addAll(Stream<ResourceKey<T>> elements) {
    elements.forEach(this::add);
    return this;
  }
  
  TagAppender<T> addOptional(ResourceKey<T> paramResourceKey);
  
  TagAppender<T> addTag(TagKey<T> paramTagKey);
  
  TagAppender<T> addOptionalTag(TagKey<T> paramTagKey);
  
  static <T> TagAppender<T> forBuilder(final TagBuilder builder) {
    return new TagAppender<>() {
        public TagAppender<T> add(ResourceKey<T> element) {
          builder.addElement(element.identifier());
          return this;
        }
        
        public TagAppender<T> addOptional(ResourceKey<T> element) {
          builder.addOptionalElement(element.identifier());
          return this;
        }
        
        public TagAppender<T> addTag(TagKey<T> tag) {
          builder.addTag(tag.location());
          return this;
        }
        
        public TagAppender<T> addOptionalTag(TagKey<T> tag) {
          builder.addOptionalTag(tag.location());
          return this;
        }
      };
  }
}
