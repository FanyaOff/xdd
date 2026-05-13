package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LavaCauldronBlock extends AbstractCauldronBlock {
  public static final MapCodec<LavaCauldronBlock> CODEC = simpleCodec(LavaCauldronBlock::new);
  
  private static final VoxelShape SHAPE_INSIDE = Block.column(12.0D, 4.0D, 15.0D);
  
  private static final VoxelShape FILLED_SHAPE = Shapes.or(AbstractCauldronBlock.SHAPE, SHAPE_INSIDE);
  
  public MapCodec<LavaCauldronBlock> codec() {
    return CODEC;
  }
  
  public LavaCauldronBlock(BlockBehaviour.Properties properties) {
    super(properties, CauldronInteractions.LAVA);
  }
  
  protected double getContentHeight(BlockState state) {
    return 0.9375D;
  }
  
  public boolean isFull(BlockState state) {
    return true;
  }
  
  protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    return FILLED_SHAPE;
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    effectApplier.apply(InsideBlockEffectType.CLEAR_FREEZE);
    effectApplier.apply(InsideBlockEffectType.LAVA_IGNITE);
    effectApplier.runAfter(InsideBlockEffectType.LAVA_IGNITE, Entity::lavaHurt);
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return 3;
  }
}
