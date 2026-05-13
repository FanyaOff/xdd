package net.minecraft.network.chat;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.Unit;

public interface FormattedText {
  public static final Optional<Unit> STOP_ITERATION = Optional.of(Unit.INSTANCE);
  
  public static final FormattedText EMPTY = new FormattedText() {
      public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
        return Optional.empty();
      }
      
      public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style parentStyle) {
        return Optional.empty();
      }
    };
  
  <T> Optional<T> visit(ContentConsumer<T> paramContentConsumer);
  
  <T> Optional<T> visit(StyledContentConsumer<T> paramStyledContentConsumer, Style paramStyle);
  
  static FormattedText of(final String text) {
    return new FormattedText() {
        public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
          return output.accept(text);
        }
        
        public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style parentStyle) {
          return output.accept(parentStyle, text);
        }
      };
  }
  
  static FormattedText of(final String text, final Style style) {
    return new FormattedText() {
        public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
          return output.accept(text);
        }
        
        public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style parentStyle) {
          return output.accept(style.applyTo(parentStyle), text);
        }
      };
  }
  
  static FormattedText composite(FormattedText... parts) {
    return composite((List<? extends FormattedText>)ImmutableList.copyOf(parts));
  }
  
  static FormattedText composite(final List<? extends FormattedText> parts) {
    return new FormattedText() {
        public <T> Optional<T> visit(FormattedText.ContentConsumer<T> output) {
          for (FormattedText part : (Iterable<FormattedText>)parts) {
            Optional<T> result = part.visit(output);
            if (result.isPresent())
              return result; 
          } 
          return Optional.empty();
        }
        
        public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> output, Style parentStyle) {
          for (FormattedText part : (Iterable<FormattedText>)parts) {
            Optional<T> result = part.visit(output, parentStyle);
            if (result.isPresent())
              return result; 
          } 
          return Optional.empty();
        }
      };
  }
  
  default String getString() {
    StringBuilder builder = new StringBuilder();
    visit(contents -> {
          builder.append(contents);
          return Optional.empty();
        });
    return builder.toString();
  }
  
  public static interface ContentConsumer<T> {
    Optional<T> accept(String param1String);
  }
  
  public static interface StyledContentConsumer<T> {
    Optional<T> accept(Style param1Style, String param1String);
  }
}
