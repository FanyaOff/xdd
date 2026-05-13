package net.minecraft.network.chat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.BitSet;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import org.apache.commons.lang3.StringUtils;

public class FilterMask {
  public static final Codec<FilterMask> CODEC = StringRepresentable.fromEnum(Type::values).dispatch(FilterMask::type, Type::codec);
  
  public static final FilterMask FULLY_FILTERED = new FilterMask(new BitSet(0), Type.FULLY_FILTERED);
  
  public static final FilterMask PASS_THROUGH = new FilterMask(new BitSet(0), Type.PASS_THROUGH);
  
  public static final Style FILTERED_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_GRAY).withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.filtered")));
  
  private static final MapCodec<FilterMask> PASS_THROUGH_CODEC = MapCodec.unit(PASS_THROUGH);
  
  private static final MapCodec<FilterMask> FULLY_FILTERED_CODEC = MapCodec.unit(FULLY_FILTERED);
  
  private static final MapCodec<FilterMask> PARTIALLY_FILTERED_CODEC = ExtraCodecs.BIT_SET.xmap(FilterMask::new, FilterMask::mask).fieldOf("value");
  
  private static final char HASH = '#';
  
  private final BitSet mask;
  
  private final Type type;
  
  private FilterMask(BitSet mask, Type type) {
    this.mask = mask;
    this.type = type;
  }
  
  private FilterMask(BitSet mask) {
    this.mask = mask;
    this.type = Type.PARTIALLY_FILTERED;
  }
  
  public FilterMask(int length) {
    this(new BitSet(length), Type.PARTIALLY_FILTERED);
  }
  
  private Type type() {
    return this.type;
  }
  
  private BitSet mask() {
    return this.mask;
  }
  
  public static FilterMask read(FriendlyByteBuf input) {
    Type type = input.<Type>readEnum(Type.class);
    switch (type.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
      
      case 2:
        break;
    } 
    return 

      
      new FilterMask(input.readBitSet(), Type.PARTIALLY_FILTERED);
  }
  
  public static void write(FriendlyByteBuf output, FilterMask mask) {
    output.writeEnum(mask.type);
    if (mask.type == Type.PARTIALLY_FILTERED)
      output.writeBitSet(mask.mask); 
  }
  
  public void setFiltered(int index) {
    this.mask.set(index);
  }
  
  public String apply(String text) {
    char[] chars;
    int i;
    switch (this.type.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 1:
      
      case 0:
      
      case 2:
        chars = text.toCharArray();
        for (i = 0; i < chars.length && i < this.mask.length(); i++) {
          if (this.mask.get(i))
            chars[i] = '#'; 
        } 
    } 
    return new String(chars);
  }
  
  public Component applyWithFormatting(String text) {
    MutableComponent result;
    int previousIndex;
    boolean filtered;
    switch (this.type.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 1:
      
      case 0:
      
      case 2:
        result = Component.empty();
        previousIndex = 0;
        filtered = this.mask.get(0);
        while (true) {
          int nextIndex = filtered ? this.mask.nextClearBit(previousIndex) : this.mask.nextSetBit(previousIndex);
          nextIndex = (nextIndex < 0) ? text.length() : nextIndex;
          if (nextIndex == previousIndex)
            break; 
          if (filtered) {
            result.append(Component.literal(StringUtils.repeat('#', nextIndex - previousIndex)).withStyle(FILTERED_STYLE));
          } else {
            result.append(text.substring(previousIndex, nextIndex));
          } 
          filtered = !filtered;
          previousIndex = nextIndex;
        } 
    } 
    return result;
  }
  
  public boolean isEmpty() {
    return (this.type == Type.PASS_THROUGH);
  }
  
  public boolean isFullyFiltered() {
    return (this.type == Type.FULLY_FILTERED);
  }
  
  public boolean equals(Object o) {
    if (this == o)
      return true; 
    if (o == null || getClass() != o.getClass())
      return false; 
    FilterMask that = (FilterMask)o;
    return (this.mask.equals(that.mask) && this.type == that.type);
  }
  
  public int hashCode() {
    int result = this.mask.hashCode();
    result = 31 * result + this.type.hashCode();
    return result;
  }
  
  private enum Type implements StringRepresentable {
    PASS_THROUGH("pass_through", () -> FilterMask.PASS_THROUGH_CODEC),
    FULLY_FILTERED("fully_filtered", () -> FilterMask.FULLY_FILTERED_CODEC),
    PARTIALLY_FILTERED("partially_filtered", () -> FilterMask.PARTIALLY_FILTERED_CODEC);
    
    private final String serializedName;
    
    private final Supplier<MapCodec<FilterMask>> codec;
    
    Type(String serializedName, Supplier<MapCodec<FilterMask>> codec) {
      this.serializedName = serializedName;
      this.codec = codec;
    }
    
    public String getSerializedName() {
      return this.serializedName;
    }
    
    private MapCodec<FilterMask> codec() {
      return this.codec.get();
    }
  }
}
