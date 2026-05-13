package net.minecraft.client.renderer.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

public class MovingBlockRenderState implements BlockAndTintGetter {
  public BlockPos randomSeedPos = BlockPos.ZERO;
  
  public BlockPos blockPos = BlockPos.ZERO;
  
  public BlockState blockState = Blocks.AIR.defaultBlockState();
  
  public Holder<Biome> biome;
  
  public CardinalLighting cardinalLighting = CardinalLighting.DEFAULT;
  
  public LevelLightEngine lightEngine = LevelLightEngine.EMPTY;
  
  public CardinalLighting cardinalLighting() {
    return this.cardinalLighting;
  }
  
  public LevelLightEngine getLightEngine() {
    return this.lightEngine;
  }
  
  public int getBlockTint(BlockPos pos, ColorResolver color) {
    if (this.biome == null)
      return -1; 
    return color.getColor(this.biome.value(), (double)pos.getX(), (double)pos.getZ());
  }
  
  public BlockEntity getBlockEntity(BlockPos pos) {
    return null;
  }
  
  public BlockState getBlockState(BlockPos pos) {
    if (pos.equals(this.blockPos))
      return this.blockState; 
    return Blocks.AIR.defaultBlockState();
  }
  
  public FluidState getFluidState(BlockPos pos) {
    return getBlockState(pos).getFluidState();
  }
  
  public int getHeight() {
    return 1;
  }
  
  public int getMinY() {
    return this.blockPos.getY();
  }
}
