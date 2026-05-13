package net.minecraft.util;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.network.chat.Component;

public class CompilableString<T> {
  private final String source;
  
  private final T compiled;
  
  private CompilableString(String source, T compiled) {
    this.source = source;
    this.compiled = compiled;
  }
  
  public static <T> Codec<CompilableString<T>> codec(Function<String, DataResult<T>> compiler) {
    return Codec.STRING.comapFlatMap(s -> 
        compiler.apply(s).map(compiled -> new CompilableString(s, compiled)), CompilableString::source);
  }
  
  public String source() {
    return this.source;
  }
  
  public T compiled() {
    return this.compiled;
  }
  
  public boolean equals(Object o) {
    if (o instanceof CompilableString) {
      CompilableString<?> that = (CompilableString)o;
      if (Objects.equals(this.source, that.source))
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return this.source.hashCode();
  }
  
  public String toString() {
    return this.source;
  }
  
  public static abstract class CommandParserHelper<T> implements Function<String, DataResult<T>> {
    private static final DynamicCommandExceptionType TRAILING_DATA = new DynamicCommandExceptionType(commandAndRemainder -> Component.translatableEscape("command.trailing_data", new Object[] { commandAndRemainder }));
    
    public final DataResult<T> apply(String contents) {
      StringReader reader = new StringReader(contents);
      try {
        T result = parse(reader);
        if (reader.canRead()) {
          String parsed = reader.getString().substring(0, reader.getCursor());
          String leftovers = reader.getString().substring(reader.getCursor());
          throw TRAILING_DATA.create(parsed + "[" + parsed + "]");
        } 
        return DataResult.success(result);
      } catch (CommandSyntaxException ex) {
        return DataResult.error(() -> errorMessage(contents, ex));
      } 
    }
    
    protected abstract T parse(StringReader param1StringReader) throws CommandSyntaxException;
    
    protected abstract String errorMessage(String param1String, CommandSyntaxException param1CommandSyntaxException);
  }
}
