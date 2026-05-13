package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;

public class FrostedIceBlock extends IceBlock {
  public static final MapCodec<FrostedIceBlock> CODEC = simpleCodec(FrostedIceBlock::new);
  
  public static final int MAX_AGE = 3;
  
  public MapCodec<FrostedIceBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
  
  private static final int NEIGHBORS_TO_AGE = 4;
  
  private static final int NEIGHBORS_TO_MELT = 2;
  
  public FrostedIceBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(AGE, Integer.valueOf(0)));
  }
  
  public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    level.scheduleTick(pos, this, Mth.nextInt(level.getRandom(), 60, 120));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (random.nextInt(3) == 0 || fewerNeigboursThan(level, pos, 4)) {
      int brightness = (level.dimension() == Level.END) ? level.getBrightness(LightLayer.BLOCK, pos) : level.getMaxLocalRawBrightness(pos);
      if (brightness > 11 - (Integer)state.getValue(AGE) - state.getLightDampening() && slightlyMelt(state, level, pos)) {
        BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.values()) {
          neighborPos.setWithOffset(pos, direction);
          BlockState neighbour = level.getBlockState(neighborPos);
          if (neighbour.is(this) && !slightlyMelt(neighbour, level, neighborPos))
            level.scheduleTick(neighborPos, this, Mth.nextInt(random, 20, 40)); 
        } 
        return;
      } 
    } 
    level.scheduleTick(pos, this, Mth.nextInt(random, 20, 40));
  }
  
  private boolean slightlyMelt(BlockState state, Level level, BlockPos pos) {
    int age = (Integer)state.getValue(AGE);
    if (age < 3) {
      level.setBlock(pos, state.setValue(AGE, Integer.valueOf(age + 1)), 2);
      return false;
    } 
    melt(state, level, pos);
    return true;
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (block.defaultBlockState().is(this) && 
      fewerNeigboursThan(level, pos, 2))
      melt(state, level, pos); 
    super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
  }
  
  private boolean fewerNeigboursThan(BlockGetter level, BlockPos pos, int limit) {
    int result = 0;
    BlockPos.MutableBlockPos neighborPos = new BlockPos.MutableBlockPos();
    for (Direction direction : Direction.values()) {
      neighborPos.setWithOffset(pos, direction);
      if (level.getBlockState(neighborPos).is(this)) {
        result++;
        if (result >= limit)
          return false; 
      } 
    } 
    return true;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AGE);
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return ItemStack.EMPTY;
  }
}
