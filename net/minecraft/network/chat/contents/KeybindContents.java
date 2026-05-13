package net.minecraft.network.chat.contents;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

public class KeybindContents implements ComponentContents {
  public static final MapCodec<KeybindContents> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.STRING.fieldOf("keybind").forGetter(o -> o.name))
      .apply((Applicative)i, KeybindContents::new));
  
  private final String name;
  
  private Supplier<Component> nameResolver;
  
  public KeybindContents(String name) {
    this.name = name;
  }
  
  private Component getNestedComponent() {
    if (this.nameResolver == null)
      this.nameResolver = KeybindResolver.keyResolver.apply(this.name); 
    return this.nameResolver.get();
  }
  
  public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
    return getNestedComponent().visit(output);
  }
  
  public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style currentStyle) {
    return getNestedComponent().visit(output, currentStyle);
  }
  
  public boolean equals(Object o) {
    assert false : "Decompilation failed at line #47 -> offsets [0]";
    assert false : "Decompilation failed at line #48 -> offsets [5]";
    assert false : "Decompilation failed at line #50 -> offsets [14, 38]";
    assert false : "Decompilation failed at line #51 -> offsets [7, 27]";
  }
  
  public int hashCode() {
    return this.name.hashCode();
  }
  
  public String toString() {
    return "keybind{" + this.name + "}";
  }
  
  public String getName() {
    return this.name;
  }
  
  public MapCodec<KeybindContents> codec() {
    return MAP_CODEC;
  }
}
