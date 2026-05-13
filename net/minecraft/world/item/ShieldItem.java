package net.minecraft.world.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;

public class ShieldItem extends Item {
  public ShieldItem(Item.Properties properties) {
    super(properties);
  }
  
  public Component getName(ItemStack itemStack) {
    DyeColor baseColor = itemStack.<DyeColor>get(DataComponents.BASE_COLOR);
    if (baseColor != null)
      return Component.translatable(this.descriptionId + "." + this.descriptionId); 
    return super.getName(itemStack);
  }
}
