package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CandleBlock extends AbstractCandleBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<CandleBlock> CODEC = simpleCodec(CandleBlock::new);
  
  public static final int MIN_CANDLES = 1;
  
  public static final int MAX_CANDLES = 4;
  
  public MapCodec<CandleBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty CANDLES = BlockStateProperties.CANDLES;
  
  public static final BooleanProperty LIT = AbstractCandleBlock.LIT;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final ToIntFunction<BlockState> LIGHT_EMISSION = state -> (Boolean)state.getValue(LIT) ? (3 * (Integer)state.getValue(CANDLES)) : 0;
  
  private static final Int2ObjectMap<List<Vec3>> PARTICLE_OFFSETS = (Int2ObjectMap<List<Vec3>>)Util.make(new Int2ObjectOpenHashMap(4), map -> {
        float s = 0.0625F;
        map.put(1, List.of(new Vec3(8.0D, 8.0D, 8.0D).scale(0.0625D)));
        map.put(2, List.of(new Vec3(6.0D, 7.0D, 8.0D).scale(0.0625D), new Vec3(10.0D, 8.0D, 7.0D).scale(0.0625D)));
        map.put(3, List.of(new Vec3(8.0D, 5.0D, 10.0D).scale(0.0625D), new Vec3(6.0D, 7.0D, 8.0D).scale(0.0625D), new Vec3(9.0D, 8.0D, 7.0D).scale(0.0625D)));
        map.put(4, List.of(new Vec3(7.0D, 5.0D, 9.0D).scale(0.0625D), new Vec3(10.0D, 7.0D, 9.0D).scale(0.0625D), new Vec3(6.0D, 7.0D, 6.0D).scale(0.0625D), new Vec3(9.0D, 8.0D, 6.0D).scale(0.0625D)));
      });
  
  private static final VoxelShape[] SHAPES = new VoxelShape[] { Block.column(2.0D, 0.0D, 6.0D), 
      Block.box(5.0D, 0.0D, 6.0D, 11.0D, 6.0D, 9.0D), 
      Block.box(5.0D, 0.0D, 6.0D, 10.0D, 6.0D, 11.0D), 
      Block.box(5.0D, 0.0D, 5.0D, 11.0D, 6.0D, 10.0D) };
  
  public CandleBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(CANDLES, Integer.valueOf(1)).setValue(LIT, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (itemStack.isEmpty() && (player.getAbilities()).mayBuild && (Boolean)state.getValue(LIT)) {
      extinguish(player, state, level, pos);
      return InteractionResult.SUCCESS;
    } 
    return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().getItem() == asItem() && (Integer)state.getValue(CANDLES) < 4)
      return true; 
    return super.canBeReplaced(state, context);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = context.getLevel().getBlockState(context.getClickedPos());
    if (state.is(this))
      return state.cycle(CANDLES); 
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean isWaterSource = replacedFluidState.is(Fluids.WATER);
    return super.getStateForPlacement(context).setValue(WATERLOGGED, Boolean.valueOf(isWaterSource));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[(Integer)state.getValue(CANDLES) - 1];
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(CANDLES, LIT, WATERLOGGED);
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    if ((Boolean)state.getValue(WATERLOGGED) || !fluidState.is(Fluids.WATER))
      return false; 
    BlockState newState = state.setValue(WATERLOGGED, Boolean.valueOf(true));
    if ((Boolean)state.getValue(LIT)) {
      extinguish(null, newState, level, pos);
    } else {
      level.setBlock(pos, newState, 3);
    } 
    level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
    return true;
  }
  
  public static boolean canLight(BlockState state) {
    return (state.is(BlockTags.CANDLES, s -> (s.hasProperty(LIT) && s.hasProperty(WATERLOGGED))) && !((Boolean)state.getValue(LIT)) && !((Boolean)state.getValue(WATERLOGGED)));
  }
  
  protected Iterable<Vec3> getParticleOffsets(BlockState state) {
    return (Iterable<Vec3>)PARTICLE_OFFSETS.get(((Integer)state.getValue(CANDLES)).intValue());
  }
  
  protected boolean canBeLit(BlockState state) {
    return (!((Boolean)state.getValue(WATERLOGGED)) && super.canBeLit(state));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return Block.canSupportCenter(level, pos.below(), Direction.UP);
  }
}
