package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SoulSandBlock extends Block {
  public static final MapCodec<SoulSandBlock> CODEC = simpleCodec(SoulSandBlock::new);
  
  public MapCodec<SoulSandBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 14.0D);
  
  public SoulSandBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    return Shapes.block();
  }
  
  protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return Shapes.block();
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
    return 0.2F;
  }
}
