package net.minecraft.server.network;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface TextFilter {
  public static final TextFilter DUMMY = new TextFilter() {
      public CompletableFuture<FilteredText> processStreamMessage(String message) {
        return CompletableFuture.completedFuture(FilteredText.passThrough(message));
      }
      
      public CompletableFuture<List<FilteredText>> processMessageBundle(List<String> messages) {
        return CompletableFuture.completedFuture((List<FilteredText>)messages.stream().map(FilteredText::passThrough).collect(ImmutableList.toImmutableList()));
      }
    };
  
  default void join() {}
  
  default void leave() {}
  
  CompletableFuture<FilteredText> processStreamMessage(String paramString);
  
  CompletableFuture<List<FilteredText>> processMessageBundle(List<String> paramList);
}
