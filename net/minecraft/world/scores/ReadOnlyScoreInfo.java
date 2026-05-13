package net.minecraft.world.scores;

import java.util.Objects;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.NumberFormat;

public interface ReadOnlyScoreInfo {
  int value();
  
  boolean isLocked();
  
  NumberFormat numberFormat();
  
  default MutableComponent formatValue(NumberFormat defaultFormat) {
    return Objects.<NumberFormat>requireNonNullElse(numberFormat(), defaultFormat).format(value());
  }
}
