package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BeetrootBlock extends CropBlock {
  public static final MapCodec<BeetrootBlock> CODEC = simpleCodec(BeetrootBlock::new);
  
  public static final int MAX_AGE = 3;
  
  public MapCodec<BeetrootBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
  
  private static final VoxelShape[] SHAPES = Block.boxes(3, age -> Block.column(16.0D, 0.0D, (double)(2 + age * 2)));
  
  public BeetrootBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected IntegerProperty getAgeProperty() {
    return AGE;
  }
  
  public int getMaxAge() {
    return 3;
  }
  
  protected ItemLike getBaseSeedId() {
    return Items.BEETROOT_SEEDS;
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (random.nextInt(3) != 0)
      super.randomTick(state, level, pos, random); 
  }
  
  protected int getBonemealAgeIncrease(Level level) {
    return super.getBonemealAgeIncrease(level) / 3;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AGE);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[getAge(state)];
  }
}
