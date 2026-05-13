package net.minecraft.client.data.models;

import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.world.item.Item;

public interface ItemModelOutput {
  default void accept(Item item, ItemModel.Unbaked generator) {
    accept(item, generator, ClientItem.Properties.DEFAULT);
  }
  
  void accept(Item paramItem, ItemModel.Unbaked paramUnbaked, ClientItem.Properties paramProperties);
  
  void copy(Item paramItem1, Item paramItem2);
}
