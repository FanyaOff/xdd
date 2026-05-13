package net.minecraft.client.renderer.block.model.properties.select;

import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.world.level.block.state.BlockState;

public interface SelectBlockModelProperty<T> {
  T get(BlockState paramBlockState, BlockDisplayContext paramBlockDisplayContext);
}
