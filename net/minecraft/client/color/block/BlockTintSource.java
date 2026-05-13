package net.minecraft.client.color.block;

import java.util.Set;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public interface BlockTintSource {
  int color(BlockState paramBlockState);
  
  default int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
    return color(state);
  }
  
  default int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
    return colorInWorld(state, level, pos);
  }
  
  default Set<Property<?>> relevantProperties() {
    return Set.of();
  }
}
