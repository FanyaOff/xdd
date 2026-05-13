package net.minecraft.world.level;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class SimpleExplosionDamageCalculator extends ExplosionDamageCalculator {
  private final boolean explodesBlocks;
  
  private final boolean damagesEntities;
  
  private final Optional<Float> knockbackMultiplier;
  
  private final Optional<HolderSet<Block>> immuneBlocks;
  
  public SimpleExplosionDamageCalculator(boolean explodesBlocks, boolean damagesEntities, Optional<Float> knockbackMultiplier, Optional<HolderSet<Block>> immuneBlocks) {
    this.explodesBlocks = explodesBlocks;
    this.damagesEntities = damagesEntities;
    this.knockbackMultiplier = knockbackMultiplier;
    this.immuneBlocks = immuneBlocks;
  }
  
  public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, FluidState fluid) {
    if (this.immuneBlocks.isPresent()) {
      if (block.is(this.immuneBlocks.get()))
        return Optional.of(Float.valueOf(3600000.0F)); 
      return Optional.empty();
    } 
    return super.getBlockExplosionResistance(explosion, level, pos, block, fluid);
  }
  
  public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, float power) {
    return this.explodesBlocks;
  }
  
  public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
    return this.damagesEntities;
  }
  
  public float getKnockbackMultiplier(Entity entity) {
    assert false : "Decompilation failed at line #50 -> offsets [0]";
    assert false : "Decompilation failed at line #51 -> offsets [28]";
  }
}
