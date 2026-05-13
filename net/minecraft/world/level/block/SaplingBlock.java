package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SaplingBlock extends VegetationBlock implements BonemealableBlock {
  public static final MapCodec<SaplingBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        TreeGrower.CODEC.fieldOf("tree").forGetter(b -> b.treeGrower), 
        (App)propertiesCodec())
      .apply((Applicative)i, SaplingBlock::new));
  
  public MapCodec<? extends SaplingBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
  
  private static final VoxelShape SHAPE = Block.column(12.0D, 0.0D, 12.0D);
  
  protected final TreeGrower treeGrower;
  
  protected SaplingBlock(TreeGrower treeGrower, BlockBehaviour.Properties properties) {
    super(properties);
    this.treeGrower = treeGrower;
    registerDefaultState(this.stateDefinition.any().setValue(STAGE, Integer.valueOf(0)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && 
      random.nextInt(7) == 0)
      advanceTree(level, pos, state, random); 
  }
  
  public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
    if ((Integer)state.getValue(STAGE) == 0) {
      level.setBlock(pos, state.cycle(STAGE), 260);
    } else {
      this.treeGrower.growTree(level, level.getChunkSource().getGenerator(), pos, state, random);
    } 
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    ServerLevel serverLevel;
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return false;
    } 
    int heightOffset = this.treeGrower.getMinimumHeight(serverLevel).orElse(0);
    return level.isInsideBuildHeight(pos.above(heightOffset));
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return ((double)level.getRandom().nextFloat() < 0.45D);
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    advanceTree(level, pos, state, random);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(STAGE);
  }
}
