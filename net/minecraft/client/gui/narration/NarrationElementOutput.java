package net.minecraft.client.gui.narration;

import com.google.common.collect.ImmutableList;
import java.util.List;
import net.minecraft.network.chat.Component;

public interface NarrationElementOutput {
  default void add(NarratedElementType type, Component contents) {
    add(type, NarrationThunk.from(contents.getString()));
  }
  
  default void add(NarratedElementType type, String contents) {
    add(type, NarrationThunk.from(contents));
  }
  
  default void add(NarratedElementType type, Component... contents) {
    add(type, NarrationThunk.from((List<Component>)ImmutableList.copyOf(contents)));
  }
  
  void add(NarratedElementType paramNarratedElementType, NarrationThunk<?> paramNarrationThunk);
  
  NarrationElementOutput nest();
}
