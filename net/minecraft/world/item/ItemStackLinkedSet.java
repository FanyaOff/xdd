package net.minecraft.world.item;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenCustomHashSet;
import java.util.Set;

public class ItemStackLinkedSet {
  private static final Hash.Strategy<? super ItemStack> TYPE_AND_TAG = new Hash.Strategy<>() {
      public int hashCode(ItemStack item) {
        return ItemStack.hashItemAndComponents(item);
      }
      
      public boolean equals(ItemStack a, ItemStack b) {
        return (a == b || (a != null && b != null && a.isEmpty() == b.isEmpty() && ItemStack.isSameItemSameComponents(a, b)));
      }
    };
  
  public static Set<ItemStack> createTypeAndComponentsSet() {
    return new ObjectLinkedOpenCustomHashSet(TYPE_AND_TAG);
  }
}
