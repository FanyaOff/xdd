package net.minecraft.client.input;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public interface InputWithModifiers {
  public static final int NOT_DIGIT = -1;
  
  int input();
  
  int modifiers();
  
  default boolean isSelection() {
    return (input() == 257 || 
      input() == 32 || 
      input() == 335);
  }
  
  default boolean isConfirmation() {
    return (input() == 257 || 
      input() == 335);
  }
  
  default boolean isEscape() {
    return (input() == 256);
  }
  
  default boolean isLeft() {
    return (input() == 263);
  }
  
  default boolean isRight() {
    return (input() == 262);
  }
  
  default boolean isUp() {
    return (input() == 265);
  }
  
  default boolean isDown() {
    return (input() == 264);
  }
  
  default boolean isCycleFocus() {
    return (input() == 258);
  }
  
  default int getDigit() {
    int value = input() - 48;
    if (value >= 0 && value <= 9)
      return value; 
    return -1;
  }
  
  default boolean hasAltDown() {
    return ((modifiers() & 0x4) != 0);
  }
  
  default boolean hasShiftDown() {
    return ((modifiers() & 0x1) != 0);
  }
  
  default boolean hasControlDown() {
    return ((modifiers() & 0x2) != 0);
  }
  
  default boolean hasControlDownWithQuirk() {
    return ((modifiers() & InputQuirks.EDIT_SHORTCUT_KEY_MODIFIER) != 0);
  }
  
  default boolean isSelectAll() {
    return (input() == 65 && hasControlDownWithQuirk() && !hasShiftDown() && !hasAltDown());
  }
  
  default boolean isCopy() {
    return (input() == 67 && hasControlDownWithQuirk() && !hasShiftDown() && !hasAltDown());
  }
  
  default boolean isPaste() {
    return (input() == 86 && hasControlDownWithQuirk() && !hasShiftDown() && !hasAltDown());
  }
  
  default boolean isCut() {
    return (input() == 88 && hasControlDownWithQuirk() && !hasShiftDown() && !hasAltDown());
  }
  
  @Retention(RetentionPolicy.CLASS)
  @Target({ElementType.TYPE_USE})
  public static @interface Modifiers {}
}
