package net.minecraft.util;

import net.minecraft.network.chat.Style;

@FunctionalInterface
public interface FormattedCharSink {
  boolean accept(int paramInt1, Style paramStyle, int paramInt2);
}
