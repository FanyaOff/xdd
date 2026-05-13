package net.minecraft.client.renderer.entity.state;

import net.minecraft.world.entity.animal.pig.PigVariant;
import net.minecraft.world.item.ItemStack;

public class PigRenderState extends LivingEntityRenderState {
  public ItemStack saddle = ItemStack.EMPTY;
  
  public PigVariant variant;
}
