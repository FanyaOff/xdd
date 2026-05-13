package net.minecraft.network.chat.contents;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ResolutionContext;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ExtraCodecs;

public class TranslatableContents implements ComponentContents {
  public static final Object[] NO_ARGS = new Object[0];
  
  private static final Codec<Object> PRIMITIVE_ARG_CODEC = ExtraCodecs.JAVA.validate(TranslatableContents::filterAllowedArguments);
  
  private static DataResult<Object> filterAllowedArguments(Object result) {
    if (!isAllowedPrimitiveArgument(result))
      return DataResult.error(() -> "This value needs to be parsed as component"); 
    return DataResult.success(result);
  }
  
  public static boolean isAllowedPrimitiveArgument(Object object) {
    return (object instanceof Number || object instanceof Boolean || object instanceof String);
  }
  
  private static final Codec<Object> ARG_CODEC = Codec.either(PRIMITIVE_ARG_CODEC, ComponentSerialization.CODEC)
    .xmap(e -> 
      e.map(o -> 
        o, component -> 
        Objects.requireNonNullElse(component.tryCollapseToString(), component)), o -> {
        Component c = (Component)o;
        return (o instanceof Component) ? Either.right(c) : Either.left(o);
      });
  
  public static final MapCodec<TranslatableContents> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.STRING.fieldOf("translate").forGetter(o -> o.key), (App)
        Codec.STRING.lenientOptionalFieldOf("fallback").forGetter(o -> Optional.ofNullable(o.fallback)), (App)
        ARG_CODEC.listOf().optionalFieldOf("with").forGetter(o -> adjustArgs(o.args)))
      .apply((Applicative)i, TranslatableContents::create));
  
  private static Optional<List<Object>> adjustArgs(Object[] args) {
    return (args.length == 0) ? Optional.<List<Object>>empty() : Optional.<List<Object>>of(Arrays.asList(args));
  }
  
  private static Object[] adjustArgs(Optional<List<Object>> args) {
    return args.map(a -> a.isEmpty() ? NO_ARGS : a.toArray()).orElse(NO_ARGS);
  }
  
  private static TranslatableContents create(String key, Optional<String> fallback, Optional<List<Object>> args) {
    return new TranslatableContents(key, fallback.orElse(null), adjustArgs(args));
  }
  
  private static final FormattedText TEXT_PERCENT = FormattedText.of("%");
  
  private static final FormattedText TEXT_NULL = FormattedText.of("null");
  
  private final String key;
  
  private final String fallback;
  
  private final Object[] args;
  
  private Language decomposedWith;
  
  private List<FormattedText> decomposedParts = (List<FormattedText>)ImmutableList.of();
  
  private static final Pattern FORMAT_PATTERN = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");
  
  public TranslatableContents(String key, String fallback, Object[] args) {
    this.key = key;
    this.fallback = fallback;
    this.args = args;
  }
  
  public MapCodec<TranslatableContents> codec() {
    return MAP_CODEC;
  }
  
  private void decompose() {
    Language currentLanguage = Language.getInstance();
    if (currentLanguage == this.decomposedWith)
      return; 
    this.decomposedWith = currentLanguage;
    String format = (this.fallback != null) ? currentLanguage.getOrDefault(this.key, this.fallback) : currentLanguage.getOrDefault(this.key);
    try {
      ImmutableList.Builder<FormattedText> parts = ImmutableList.builder();
      Objects.requireNonNull(parts);
      decomposeTemplate(format, parts::add);
      this.decomposedParts = (List<FormattedText>)parts.build();
    } catch (TranslatableFormatException e) {
      this.decomposedParts = (List<FormattedText>)ImmutableList.of(FormattedText.of(format));
    } 
  }
  
  private void decomposeTemplate(String template, Consumer<FormattedText> decomposedParts) {
    Matcher matcher = FORMAT_PATTERN.matcher(template);
    try {
      int replacementIndex = 0;
      int current = 0;
      while (matcher.find(current)) {
        int start = matcher.start();
        int end = matcher.end();
        if (start > current) {
          String prefix = template.substring(current, start);
          if (prefix.indexOf('%') != -1)
            throw new IllegalArgumentException(); 
          decomposedParts.accept(FormattedText.of(prefix));
        } 
        String formatType = matcher.group(2);
        String formatString = template.substring(start, end);
        if ("%".equals(formatType) && "%%".equals(formatString)) {
          decomposedParts.accept(TEXT_PERCENT);
        } else if ("s".equals(formatType)) {
          String possiblePositionIndex = matcher.group(1);
          int index = (possiblePositionIndex != null) ? (Integer.parseInt(possiblePositionIndex) - 1) : replacementIndex++;
          decomposedParts.accept(getArgument(index));
        } else {
          throw new TranslatableFormatException(this, "Unsupported format: '" + formatString + "'");
        } 
        current = end;
      } 
      if (current < template.length()) {
        String tail = template.substring(current);
        if (tail.indexOf('%') != -1)
          throw new IllegalArgumentException(); 
        decomposedParts.accept(FormattedText.of(tail));
      } 
    } catch (IllegalArgumentException e) {
      throw new TranslatableFormatException(this, e);
    } 
  }
  
  private FormattedText getArgument(int index) {
    if (index < 0 || index >= this.args.length)
      throw new TranslatableFormatException(this, index); 
    Object arg = this.args[index];
    if (arg instanceof Component) {
      Component componentArg = (Component)arg;
      return componentArg;
    } 
    return (arg == null) ? TEXT_NULL : FormattedText.of(arg.toString());
  }
  
  public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style currentStyle) {
    decompose();
    for (FormattedText part : this.decomposedParts) {
      Optional<T> result = part.visit(output, currentStyle);
      if (result.isPresent())
        return result; 
    } 
    return Optional.empty();
  }
  
  public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
    decompose();
    for (FormattedText part : this.decomposedParts) {
      Optional<T> result = part.visit(output);
      if (result.isPresent())
        return result; 
    } 
    return Optional.empty();
  }
  
  public MutableComponent resolve(ResolutionContext context, int recursionDepth) throws CommandSyntaxException {
    Object[] argsCopy = new Object[this.args.length];
    for (int i = 0; i < argsCopy.length; i++) {
      Object param = this.args[i];
      if (param instanceof Component) {
        Component component = (Component)param;
        argsCopy[i] = ComponentUtils.resolve(context, component, recursionDepth);
      } else {
        argsCopy[i] = param;
      } 
    } 
    return MutableComponent.create(new TranslatableContents(this.key, this.fallback, argsCopy));
  }
  
  public boolean equals(Object o) {
    assert false : "Decompilation failed at line #220 -> offsets [0]";
    assert false : "Decompilation failed at line #221 -> offsets [5]";
    assert false : "Decompilation failed at line #224 -> offsets [14, 66]";
    assert false : "Decompilation failed at line #225 -> offsets [27]";
    assert false : "Decompilation failed at line #226 -> offsets [41]";
    assert false : "Decompilation failed at line #227 -> offsets [7, 55]";
  }
  
  public int hashCode() {
    int result = Objects.hashCode(this.key);
    result = 31 * result + Objects.hashCode(this.fallback);
    result = 31 * result + Arrays.hashCode(this.args);
    return result;
  }
  
  public String toString() {
    return "translation{key='" + this.key + "'" + (
      
      (this.fallback != null) ? (", fallback='" + this.fallback + "'") : "") + ", args=" + 
      Arrays.toString(this.args) + "}";
  }
  
  public String getKey() {
    return this.key;
  }
  
  public String getFallback() {
    return this.fallback;
  }
  
  public Object[] getArgs() {
    return this.args;
  }
}
