package net.minecraft.world.level.block;

import com.google.common.collect.Lists;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;

public class RedstoneTorchBlock extends BaseTorchBlock {
  public static final MapCodec<RedstoneTorchBlock> CODEC = simpleCodec(RedstoneTorchBlock::new);
  
  public MapCodec<? extends RedstoneTorchBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty LIT = BlockStateProperties.LIT;
  
  private static final Map<BlockGetter, List<Toggle>> RECENT_TOGGLES = new WeakHashMap<>();
  
  public static final int RECENT_TOGGLE_TIMER = 60;
  
  public static final int MAX_RECENT_TOGGLES = 8;
  
  public static final int RESTART_DELAY = 160;
  
  private static final int TOGGLE_DELAY = 2;
  
  protected RedstoneTorchBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(LIT, Boolean.valueOf(true)));
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    notifyNeighbors(level, pos, state);
  }
  
  private void notifyNeighbors(Level level, BlockPos pos, BlockState state) {
    Orientation orientation = randomOrientation(level, state);
    for (Direction direction : Direction.values())
      level.updateNeighborsAt(pos.relative(direction), this, ExperimentalRedstoneUtils.withFront(orientation, direction)); 
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (!movedByPiston)
      notifyNeighbors(level, pos, state); 
  }
  
  protected boolean hasNeighborSignal(Level level, BlockPos pos, BlockState state) {
    return level.hasSignal(pos.below(), Direction.DOWN);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    boolean neighborSignal = hasNeighborSignal(level, pos, state);
    List<Toggle> toggles = RECENT_TOGGLES.get(level);
    while (toggles != null && !toggles.isEmpty() && level.getGameTime() - ((Toggle)toggles.get(0)).when > 60L)
      toggles.remove(0); 
    if ((Boolean)state.getValue(LIT)) {
      if (neighborSignal) {
        level.setBlock(pos, state.setValue(LIT, Boolean.valueOf(false)), 3);
        if (isToggledTooFrequently(level, pos, true)) {
          level.levelEvent(1502, pos, 0);
          level.scheduleTick(pos, level.getBlockState(pos).getBlock(), 160);
        } 
      } 
    } else if (!neighborSignal && !isToggledTooFrequently(level, pos, false)) {
      level.setBlock(pos, state.setValue(LIT, Boolean.valueOf(true)), 3);
    } 
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if ((Boolean)state.getValue(LIT) == hasNeighborSignal(level, pos, state) && !level.getBlockTicks().willTickThisTick(pos, this))
      level.scheduleTick(pos, this, 2); 
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if (direction == Direction.DOWN)
      return state.getSignal(level, pos, direction); 
    return 0;
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Boolean)state.getValue(LIT) ? 15 : 0;
  }
  
  protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return (Direction.UP != direction) ? ownSignal(state, level, pos) : 0;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(LIT)))
      return; 
    double x = (double)pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D;
    double y = (double)pos.getY() + 0.7D + (random.nextDouble() - 0.5D) * 0.2D;
    double z = (double)pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D;
    level.addParticle(DustParticleOptions.REDSTONE, x, y, z, 0.0D, 0.0D, 0.0D);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT);
  }
  
  public static class Toggle {
    private final BlockPos pos;
    
    private final long when;
    
    public Toggle(BlockPos pos, long when) {
      this.pos = pos;
      this.when = when;
    }
  }
  
  private static boolean isToggledTooFrequently(Level level, BlockPos pos, boolean add) {
    List<Toggle> toggles = RECENT_TOGGLES.computeIfAbsent(level, k -> Lists.newArrayList());
    if (add)
      toggles.add(new Toggle(pos.immutable(), level.getGameTime())); 
    int count = 0;
    for (Toggle toggle : toggles) {
      if (toggle.pos.equals(pos)) {
        count++;
        if (count >= 8)
          return true; 
      } 
    } 
    return false;
  }
  
  protected Orientation randomOrientation(Level level, BlockState state) {
    return ExperimentalRedstoneUtils.initialOrientation(level, null, Direction.UP);
  }
}
