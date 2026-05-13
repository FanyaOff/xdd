package net.minecraft.world.item;

import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;

public interface ItemInstance extends TypedInstance<Item>, DataComponentGetter {
  public static final String FIELD_ID = "id";
  
  public static final String FIELD_COUNT = "count";
  
  public static final String FIELD_COMPONENTS = "components";
  
  int count();
  
  default int getMaxStackSize() {
    return getOrDefault(DataComponents.MAX_STACK_SIZE, Integer.valueOf(1));
  }
}
