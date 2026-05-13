package net.minecraft.util;

import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import java.util.List;
import net.minecraft.network.chat.Style;

@FunctionalInterface
public interface FormattedCharSequence {
  public static final FormattedCharSequence EMPTY = output -> true;
  
  static FormattedCharSequence codepoint(int codepoint, Style style) {
    return output -> output.accept(0, style, codepoint);
  }
  
  static FormattedCharSequence forward(String plainText, Style style) {
    if (plainText.isEmpty())
      return EMPTY; 
    return output -> StringDecomposer.iterate(plainText, style, output);
  }
  
  static FormattedCharSequence forward(String plainText, Style style, Int2IntFunction modifier) {
    if (plainText.isEmpty())
      return EMPTY; 
    return output -> StringDecomposer.iterate(plainText, style, decorateOutput(output, modifier));
  }
  
  static FormattedCharSequence backward(String plainText, Style style) {
    if (plainText.isEmpty())
      return EMPTY; 
    return output -> StringDecomposer.iterateBackwards(plainText, style, output);
  }
  
  static FormattedCharSequence backward(String plainText, Style style, Int2IntFunction modifier) {
    if (plainText.isEmpty())
      return EMPTY; 
    return output -> StringDecomposer.iterateBackwards(plainText, style, decorateOutput(output, modifier));
  }
  
  static FormattedCharSink decorateOutput(FormattedCharSink output, Int2IntFunction modifier) {
    return (p, s, ch) -> output.accept(p, s, ((Integer)modifier.apply(Integer.valueOf(ch))).intValue());
  }
  
  static FormattedCharSequence composite() {
    return EMPTY;
  }
  
  static FormattedCharSequence composite(FormattedCharSequence part) {
    return part;
  }
  
  static FormattedCharSequence composite(FormattedCharSequence first, FormattedCharSequence second) {
    return fromPair(first, second);
  }
  
  static FormattedCharSequence composite(FormattedCharSequence... parts) {
    return fromList((List<FormattedCharSequence>)ImmutableList.copyOf(parts));
  }
  
  static FormattedCharSequence composite(List<FormattedCharSequence> parts) {
    int size = parts.size();
    switch (size) {
      case 0:
      
      case 1:
      
      case 2:
      
      default:
        break;
    } 
    return 


      
      fromList((List<FormattedCharSequence>)ImmutableList.copyOf(parts));
  }
  
  static FormattedCharSequence fromPair(FormattedCharSequence first, FormattedCharSequence second) {
    return output -> (first.accept(output) && second.accept(output));
  }
  
  static FormattedCharSequence fromList(List<FormattedCharSequence> partCopy) {
    return output -> {
        for (FormattedCharSequence part : (Iterable<FormattedCharSequence>)partCopy) {
          if (!part.accept(output))
            return false; 
        } 
        return true;
      };
  }
  
  boolean accept(FormattedCharSink paramFormattedCharSink);
}
