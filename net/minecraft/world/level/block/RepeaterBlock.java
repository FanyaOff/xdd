package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class RepeaterBlock extends DiodeBlock {
  public static final MapCodec<RepeaterBlock> CODEC = simpleCodec(RepeaterBlock::new);
  
  public MapCodec<RepeaterBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty LOCKED = BlockStateProperties.LOCKED;
  
  public static final IntegerProperty DELAY = BlockStateProperties.DELAY;
  
  protected RepeaterBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DELAY, Integer.valueOf(1)).setValue(LOCKED, Boolean.valueOf(false)).setValue(POWERED, Boolean.valueOf(false)));
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!(player.getAbilities()).mayBuild)
      return InteractionResult.PASS; 
    level.setBlock(pos, state.cycle(DELAY), 3);
    return InteractionResult.SUCCESS;
  }
  
  protected int getDelay(BlockState state) {
    return (Integer)state.getValue(DELAY) * 2;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = super.getStateForPlacement(context);
    return state.setValue(LOCKED, Boolean.valueOf(isLocked(context.getLevel(), context.getClickedPos(), state)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN && !canSurviveOn(level, neighbourPos, neighbourState))
      return Blocks.AIR.defaultBlockState(); 
    if (!level.isClientSide() && directionToNeighbour.getAxis() != ((Direction)state.getValue(FACING)).getAxis())
      return state.setValue(LOCKED, Boolean.valueOf(isLocked(level, pos, state))); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public boolean isLocked(LevelReader level, BlockPos pos, BlockState state) {
    return (getAlternateSignal(level, pos, state) > 0);
  }
  
  protected boolean sideInputDiodesOnly() {
    return true;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(POWERED)))
      return; 
    Direction direction = (Direction)state.getValue(FACING);
    double x = (double)pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D;
    double y = (double)pos.getY() + 0.4D + (random.nextDouble() - 0.5D) * 0.2D;
    double z = (double)pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.2D;
    float offset = -5.0F;
    if (random.nextBoolean())
      offset = (float)((Integer)state.getValue(DELAY) * 2 - 1); 
    offset /= 16.0F;
    double xo = (double)(offset * (float)direction.getStepX());
    double zo = (double)(offset * (float)direction.getStepZ());
    level.addParticle(DustParticleOptions.REDSTONE, x + xo, y, z + zo, 0.0D, 0.0D, 0.0D);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, DELAY, LOCKED, POWERED);
  }
}
