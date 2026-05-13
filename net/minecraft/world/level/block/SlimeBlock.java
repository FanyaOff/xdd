package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class SlimeBlock extends HalfTransparentBlock {
  public static final MapCodec<SlimeBlock> CODEC = simpleCodec(SlimeBlock::new);
  
  public MapCodec<SlimeBlock> codec() {
    return CODEC;
  }
  
  public SlimeBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    if (!entity.isSuppressingBounce())
      entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall()); 
  }
  
  public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
    double absDeltaY = Math.abs((entity.getDeltaMovement()).y);
    if (absDeltaY < 0.1D && !entity.isSteppingCarefully()) {
      double scale = 0.4D + absDeltaY * 0.2D;
      entity.setDeltaMovement(entity.getDeltaMovement().multiply(scale, 1.0D, scale));
    } 
    super.stepOn(level, pos, onState, entity);
  }
}
