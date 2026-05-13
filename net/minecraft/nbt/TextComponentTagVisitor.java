package net.minecraft.nbt;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.slf4j.Logger;

public class TextComponentTagVisitor implements TagVisitor {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int INLINE_LIST_THRESHOLD = 8;
  
  private static final int MAX_DEPTH = 64;
  
  private static final int MAX_LENGTH = 128;
  
  private static final Pattern SIMPLE_VALUE = Pattern.compile("[A-Za-z0-9._+-]+");
  
  private static final Component NEWLINE = Component.literal("\n");
  
  private static final Component ELEMENT_SPACING = Component.literal(" ");
  
  private final String indentation;
  
  private final Styling styling;
  
  private final boolean sortKeys;
  
  private int indentDepth;
  
  private int depth;
  
  private final MutableComponent result = Component.empty();
  
  public TextComponentTagVisitor(String indentation) {
    this(indentation, RichStyling.INSTANCE);
  }
  
  public TextComponentTagVisitor(String indentation, Styling styling) {
    this(indentation, styling, LOGGER.isDebugEnabled());
  }
  
  public TextComponentTagVisitor(String indentation, Styling styling, boolean sortKeys) {
    this.indentation = indentation;
    this.styling = styling;
    this.sortKeys = sortKeys;
  }
  
  public Component visit(Tag tag) {
    tag.accept(this);
    return this.result;
  }
  
  private TextComponentTagVisitor append(String string, Style style) {
    this.result.append(Component.literal(string).withStyle(style));
    return this;
  }
  
  private TextComponentTagVisitor append(Component component) {
    this.result.append(component);
    return this;
  }
  
  private TextComponentTagVisitor append(Token token) {
    this.result.append(this.styling.token(token));
    return this;
  }
  
  public void visitString(StringTag tag) {
    String quoted = StringTag.quoteAndEscape(tag.value());
    Component quote = Component.literal(quoted.substring(0, 1));
    append(quote).append(quoted.substring(1, quoted.length() - 1), this.styling.stringStyle()).append(quote);
  }
  
  public void visitByte(ByteTag tag) {
    append(String.valueOf(tag.value()), this.styling.numberStyle()).append(Token.BYTE_SUFFIX);
  }
  
  public void visitShort(ShortTag tag) {
    append(String.valueOf(tag.value()), this.styling.numberStyle()).append(Token.SHORT_SUFFIX);
  }
  
  public void visitInt(IntTag tag) {
    append(String.valueOf(tag.value()), this.styling.numberStyle());
  }
  
  public void visitLong(LongTag tag) {
    append(String.valueOf(tag.value()), this.styling.numberStyle()).append(Token.LONG_SUFFIX);
  }
  
  public void visitFloat(FloatTag tag) {
    append(String.valueOf(tag.value()), this.styling.numberStyle()).append(Token.FLOAT_SUFFIX);
  }
  
  public void visitDouble(DoubleTag tag) {
    append(String.valueOf(tag.value()), this.styling.numberStyle()).append(Token.DOUBLE_SUFFIX);
  }
  
  public void visitByteArray(ByteArrayTag tag) {
    append(Token.LIST_OPEN).append(Token.BYTE_ARRAY_PREFIX).append(Token.LIST_TYPE_SEPARATOR);
    byte[] data = tag.getAsByteArray();
    for (int i = 0; i < data.length && i < 128; i++) {
      append(ELEMENT_SPACING).append(String.valueOf(data[i]), this.styling.numberStyle()).append(Token.BYTE_SUFFIX);
      if (i != data.length - 1)
        append(Token.ELEMENT_SEPARATOR); 
    } 
    if (data.length > 128)
      append(Token.FOLDED); 
    append(Token.LIST_CLOSE);
  }
  
  public void visitIntArray(IntArrayTag tag) {
    append(Token.LIST_OPEN).append(Token.INT_ARRAY_PREFIX).append(Token.LIST_TYPE_SEPARATOR);
    int[] data = tag.getAsIntArray();
    for (int i = 0; i < data.length && i < 128; i++) {
      append(ELEMENT_SPACING).append(String.valueOf(data[i]), this.styling.numberStyle());
      if (i != data.length - 1)
        append(Token.ELEMENT_SEPARATOR); 
    } 
    if (data.length > 128)
      append(Token.FOLDED); 
    append(Token.LIST_CLOSE);
  }
  
  public void visitLongArray(LongArrayTag tag) {
    append(Token.LIST_OPEN).append(Token.LONG_ARRAY_PREFIX).append(Token.LIST_TYPE_SEPARATOR);
    long[] data = tag.getAsLongArray();
    for (int i = 0; i < data.length && i < 128; i++) {
      append(ELEMENT_SPACING).append(String.valueOf(data[i]), this.styling.numberStyle()).append(Token.LONG_SUFFIX);
      if (i != data.length - 1)
        append(Token.ELEMENT_SEPARATOR); 
    } 
    if (data.length > 128)
      append(Token.FOLDED); 
    append(Token.LIST_CLOSE);
  }
  
  private static boolean shouldWrapListElements(ListTag list) {
    if (list.size() >= 8)
      return false; 
    for (Tag element : (Iterable<Tag>)list) {
      if (!(element instanceof NumericTag))
        return true; 
    } 
    return false;
  }
  
  public void visitList(ListTag tag) {
    if (tag.isEmpty()) {
      append(Token.LIST_OPEN).append(Token.LIST_CLOSE);
      return;
    } 
    if (this.depth >= 64) {
      append(Token.LIST_OPEN).append(Token.FOLDED).append(Token.LIST_CLOSE);
      return;
    } 
    if (!shouldWrapListElements(tag)) {
      append(Token.LIST_OPEN);
      for (int j = 0; j < tag.size(); j++) {
        if (j != 0)
          append(Token.ELEMENT_SEPARATOR).append(ELEMENT_SPACING); 
        appendSubTag(tag.get(j), false);
      } 
      append(Token.LIST_CLOSE);
      return;
    } 
    append(Token.LIST_OPEN);
    if (!this.indentation.isEmpty())
      append(NEWLINE); 
    Component entryIndent = Component.literal(this.indentation.repeat(this.indentDepth + 1));
    Component elementSpacing = this.indentation.isEmpty() ? ELEMENT_SPACING : NEWLINE;
    for (int i = 0; i < tag.size() && i < 128; i++) {
      append(entryIndent);
      appendSubTag(tag.get(i), true);
      if (i != tag.size() - 1)
        append(Token.ELEMENT_SEPARATOR).append(elementSpacing); 
    } 
    if (tag.size() > 128)
      append(entryIndent).append(Token.FOLDED); 
    if (!this.indentation.isEmpty())
      append(NEWLINE).append(Component.literal(this.indentation.repeat(this.indentDepth))); 
    append(Token.LIST_CLOSE);
  }
  
  public void visitCompound(CompoundTag tag) {
    Collection<String> keys;
    if (tag.isEmpty()) {
      append(Token.STRUCT_OPEN).append(Token.STRUCT_CLOSE);
      return;
    } 
    if (this.depth >= 64) {
      append(Token.STRUCT_OPEN).append(Token.FOLDED).append(Token.STRUCT_CLOSE);
      return;
    } 
    append(Token.STRUCT_OPEN);
    if (this.sortKeys) {
      List<String> keyCopy = new ArrayList<>(tag.keySet());
      Collections.sort(keyCopy);
      keys = keyCopy;
    } else {
      keys = tag.keySet();
    } 
    if (!this.indentation.isEmpty())
      append(NEWLINE); 
    Component entryIndent = Component.literal(this.indentation.repeat(this.indentDepth + 1));
    Component elementSpacing = this.indentation.isEmpty() ? ELEMENT_SPACING : NEWLINE;
    for (Iterator<String> iterator = keys.iterator(); iterator.hasNext(); ) {
      String key = iterator.next();
      append(entryIndent)
        .append(handleEscapePretty(key))
        .append(Token.NAME_VALUE_SEPARATOR)
        .append(ELEMENT_SPACING);
      appendSubTag(tag.get(key), true);
      if (iterator.hasNext())
        append(Token.ELEMENT_SEPARATOR).append(elementSpacing); 
    } 
    if (!this.indentation.isEmpty())
      append(NEWLINE).append(Component.literal(this.indentation.repeat(this.indentDepth))); 
    append(Token.STRUCT_CLOSE);
  }
  
  private void appendSubTag(Tag tag, boolean indent) {
    if (indent)
      this.indentDepth++; 
    this.depth++;
    try {
      tag.accept(this);
    } finally {
      if (indent)
        this.indentDepth--; 
      this.depth--;
    } 
  }
  
  private Component handleEscapePretty(String input) {
    if (SIMPLE_VALUE.matcher(input).matches())
      return Component.literal(input).withStyle(this.styling.keyStyle()); 
    String quoted = StringTag.quoteAndEscape(input);
    String quote = quoted.substring(0, 1);
    Component inner = Component.literal(quoted.substring(1, quoted.length() - 1)).withStyle(this.styling.keyStyle());
    return Component.literal(quote).append(inner).append(quote);
  }
  
  public void visitEnd(EndTag tag) {}
  
  public enum Token {
    FOLDED("<...>"),
    ELEMENT_SEPARATOR(","),
    LIST_CLOSE("]"),
    LIST_OPEN("["),
    LIST_TYPE_SEPARATOR(";"),
    STRUCT_CLOSE("}"),
    STRUCT_OPEN("{"),
    NAME_VALUE_SEPARATOR(":"),
    BYTE_SUFFIX("b"),
    BYTE_ARRAY_PREFIX("B"),
    SHORT_SUFFIX("s"),
    INT_ARRAY_PREFIX("I"),
    LONG_SUFFIX("L"),
    LONG_ARRAY_PREFIX("L"),
    FLOAT_SUFFIX("f"),
    DOUBLE_SUFFIX("d");
    
    public final String text;
    
    Token(String text) {
      this.text = text;
    }
  }
  
  public static class RichStyling implements Styling {
    private static final Style SYNTAX_HIGHLIGHTING_NUMBER_TYPE = Style.EMPTY.withColor(ChatFormatting.RED);
    
    public static final TextComponentTagVisitor.Styling INSTANCE = new RichStyling();
    
    private final Map<TextComponentTagVisitor.Token, Component> tokens = new HashMap<>();
    
    private RichStyling() {
      overrideToken(TextComponentTagVisitor.Token.FOLDED, Style.EMPTY.withColor(ChatFormatting.GRAY));
      overrideToken(TextComponentTagVisitor.Token.BYTE_SUFFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.BYTE_ARRAY_PREFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.SHORT_SUFFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.INT_ARRAY_PREFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.LONG_SUFFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.LONG_ARRAY_PREFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.FLOAT_SUFFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      overrideToken(TextComponentTagVisitor.Token.DOUBLE_SUFFIX, SYNTAX_HIGHLIGHTING_NUMBER_TYPE);
      for (TextComponentTagVisitor.Token value : TextComponentTagVisitor.Token.values())
        this.tokens.putIfAbsent(value, Component.literal(value.text)); 
    }
    
    private void overrideToken(TextComponentTagVisitor.Token token, Style style) {
      this.tokens.put(token, Component.literal(token.text).withStyle(style));
    }
    
    private static final Style SYNTAX_HIGHLIGHTING_KEY = Style.EMPTY.withColor(ChatFormatting.AQUA);
    
    private static final Style SYNTAX_HIGHLIGHTING_STRING = Style.EMPTY.withColor(ChatFormatting.GREEN);
    
    private static final Style SYNTAX_HIGHLIGHTING_NUMBER = Style.EMPTY.withColor(ChatFormatting.GOLD);
    
    public Style keyStyle() {
      return SYNTAX_HIGHLIGHTING_KEY;
    }
    
    public Style stringStyle() {
      return SYNTAX_HIGHLIGHTING_STRING;
    }
    
    public Style numberStyle() {
      return SYNTAX_HIGHLIGHTING_NUMBER;
    }
    
    public Component token(TextComponentTagVisitor.Token token) {
      return Objects.<Component>requireNonNull(this.tokens.get(token));
    }
  }
  
  public static class PlainStyling implements Styling {
    public static final TextComponentTagVisitor.Styling INSTANCE = new PlainStyling();
    
    private final Map<TextComponentTagVisitor.Token, Component> tokens = new HashMap<>();
    
    private PlainStyling() {
      for (TextComponentTagVisitor.Token value : TextComponentTagVisitor.Token.values())
        this.tokens.put(value, Component.literal(value.text)); 
    }
    
    public Style keyStyle() {
      return Style.EMPTY;
    }
    
    public Style stringStyle() {
      return Style.EMPTY;
    }
    
    public Style numberStyle() {
      return Style.EMPTY;
    }
    
    public Component token(TextComponentTagVisitor.Token token) {
      return Objects.<Component>requireNonNull(this.tokens.get(token));
    }
  }
  
  public static interface Styling {
    Style keyStyle();
    
    Style stringStyle();
    
    Style numberStyle();
    
    Component token(TextComponentTagVisitor.Token param1Token);
  }
}
