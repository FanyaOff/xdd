package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CarrotBlock extends CropBlock {
  public static final MapCodec<CarrotBlock> CODEC = simpleCodec(CarrotBlock::new);
  
  public MapCodec<CarrotBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape[] SHAPES = Block.boxes(7, age -> Block.column(16.0D, 0.0D, (double)(2 + age)));
  
  public CarrotBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected ItemLike getBaseSeedId() {
    return Items.CARROT;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[getAge(state)];
  }
}
