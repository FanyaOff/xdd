package net.minecraft.network.chat;

import com.google.common.collect.Lists;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;

public final class MutableComponent implements Component {
  private final ComponentContents contents;
  
  private final List<Component> siblings;
  
  private Style style;
  
  private FormattedCharSequence visualOrderText = FormattedCharSequence.EMPTY;
  
  private Language decomposedWith;
  
  MutableComponent(ComponentContents contents, List<Component> siblings, Style style) {
    this.contents = contents;
    this.siblings = siblings;
    this.style = style;
  }
  
  public static MutableComponent create(ComponentContents contents) {
    return new MutableComponent(contents, Lists.newArrayList(), Style.EMPTY);
  }
  
  public ComponentContents getContents() {
    return this.contents;
  }
  
  public List<Component> getSiblings() {
    return this.siblings;
  }
  
  public MutableComponent setStyle(Style style) {
    this.style = style;
    return this;
  }
  
  public Style getStyle() {
    return this.style;
  }
  
  public MutableComponent append(String text) {
    if (text.isEmpty())
      return this; 
    return append(Component.literal(text));
  }
  
  public MutableComponent append(Component component) {
    this.siblings.add(component);
    return this;
  }
  
  public MutableComponent withStyle(UnaryOperator<Style> updater) {
    setStyle(updater.apply(getStyle()));
    return this;
  }
  
  public MutableComponent withStyle(Style patch) {
    setStyle(patch.applyTo(getStyle()));
    return this;
  }
  
  public MutableComponent withStyle(ChatFormatting... formats) {
    setStyle(getStyle().applyFormats(formats));
    return this;
  }
  
  public MutableComponent withStyle(ChatFormatting format) {
    setStyle(getStyle().applyFormat(format));
    return this;
  }
  
  public MutableComponent withColor(int color) {
    setStyle(getStyle().withColor(color));
    return this;
  }
  
  public MutableComponent withColor(TextColor color) {
    setStyle(getStyle().withColor(color));
    return this;
  }
  
  public MutableComponent withoutShadow() {
    setStyle(getStyle().withoutShadow());
    return this;
  }
  
  public FormattedCharSequence getVisualOrderText() {
    Language currentLanguage = Language.getInstance();
    if (this.decomposedWith != currentLanguage) {
      this.visualOrderText = currentLanguage.getVisualOrder(this);
      this.decomposedWith = currentLanguage;
    } 
    return this.visualOrderText;
  }
  
  public boolean equals(Object o) {
    assert false : "Decompilation failed at line #111 -> offsets [0]";
    assert false : "Decompilation failed at line #112 -> offsets [5]";
    assert false : "Decompilation failed at line #115 -> offsets [14, 70]";
    assert false : "Decompilation failed at line #116 -> offsets [27]";
    assert false : "Decompilation failed at line #117 -> offsets [43]";
    assert false : "Decompilation failed at line #118 -> offsets [7, 57]";
  }
  
  public int hashCode() {
    int result = 1;
    result = 31 * result + this.contents.hashCode();
    result = 31 * result + this.style.hashCode();
    result = 31 * result + this.siblings.hashCode();
    return result;
  }
  
  public String toString() {
    StringBuilder result = new StringBuilder(this.contents.toString());
    boolean hasStyle = !this.style.isEmpty();
    boolean hasSiblings = !this.siblings.isEmpty();
    if (hasStyle || hasSiblings) {
      result.append('[');
      if (hasStyle) {
        result.append("style=");
        result.append(this.style);
      } 
      if (hasStyle && hasSiblings)
        result.append(", "); 
      if (hasSiblings) {
        result.append("siblings=");
        result.append(this.siblings);
      } 
      result.append(']');
    } 
    return result.toString();
  }
}
