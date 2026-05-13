package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class MagmaBlock extends Block {
  public static final MapCodec<MagmaBlock> CODEC = simpleCodec(MagmaBlock::new);
  
  public MapCodec<MagmaBlock> codec() {
    return CODEC;
  }
  
  public MagmaBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
    if (!entity.isSteppingCarefully() && entity instanceof net.minecraft.world.entity.LivingEntity)
      entity.hurt(level.damageSources().hotFloor(), 1.0F); 
    super.stepOn(level, pos, onState, entity);
  }
}
