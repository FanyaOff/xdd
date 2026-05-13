package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LilyPadBlock extends VegetationBlock {
  public static final MapCodec<LilyPadBlock> CODEC = simpleCodec(LilyPadBlock::new);
  
  public MapCodec<LilyPadBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(14.0D, 0.0D, 1.5D);
  
  protected LilyPadBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
    if (level instanceof net.minecraft.server.level.ServerLevel && entity instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat)
      level.destroyBlock(new BlockPos(pos), true, entity); 
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    FluidState fluidState = level.getFluidState(pos);
    FluidState fluidAbove = level.getFluidState(pos.above());
    return ((fluidState.is(FluidTags.SUPPORTS_LILY_PAD) || state.is(BlockTags.SUPPORTS_LILY_PAD)) && fluidAbove.is(Fluids.EMPTY));
  }
}
