package net.minecraft.world.entity;

import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Objects;
import net.minecraft.world.item.slot.SlotCollection;

public interface SlotProvider {
  SlotAccess getSlot(int paramInt);
  
  default SlotCollection getSlotsFromRange(IntList slots) {
    List<SlotAccess> slotList = slots.intStream()
      .<SlotAccess>mapToObj(this::getSlot)
      .filter(Objects::nonNull)
      .toList();
    return SlotCollection.of(slotList);
  }
}
