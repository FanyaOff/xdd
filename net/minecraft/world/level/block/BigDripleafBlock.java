package net.minecraft.world.level.block;

import com.google.common.collect.Maps;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.projectile.Projectile;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.Tilt;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BigDripleafBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock, BonemealableBlock {
  public static final MapCodec<BigDripleafBlock> CODEC = simpleCodec(BigDripleafBlock::new);
  
  public MapCodec<BigDripleafBlock> codec() {
    return CODEC;
  }
  
  private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final EnumProperty<Tilt> TILT = BlockStateProperties.TILT;
  
  private static final int NO_TICK = -1;
  
  private static final Object2IntMap<Tilt> DELAY_UNTIL_NEXT_TILT_STATE = (Object2IntMap<Tilt>)Util.make(new Object2IntArrayMap(), map -> {
        map.defaultReturnValue(-1);
        map.put(Tilt.UNSTABLE, 10);
        map.put(Tilt.PARTIAL, 10);
        map.put(Tilt.FULL, 100);
      });
  
  private static final int MAX_GEN_HEIGHT = 5;
  
  private static final int ENTITY_DETECTION_MIN_Y = 11;
  
  private static final int LOWEST_LEAF_TOP = 13;
  
  private static final Map<Tilt, VoxelShape> SHAPE_LEAF = Maps.newEnumMap(Map.of(Tilt.NONE, 
        
        Block.column(16.0D, 11.0D, 15.0D), Tilt.UNSTABLE, 
        Block.column(16.0D, 11.0D, 15.0D), Tilt.PARTIAL, 
        Block.column(16.0D, 11.0D, 13.0D), Tilt.FULL, 
        Shapes.empty()));
  
  private final Function<BlockState, VoxelShape> shapes;
  
  protected BigDripleafBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any()
        .setValue(WATERLOGGED, Boolean.valueOf(false))
        .setValue(FACING, Direction.NORTH)
        .setValue(TILT, Tilt.NONE));
    this.shapes = makeShapes();
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    Map<Direction, VoxelShape> stems = Shapes.rotateHorizontal(Block.column(6.0D, 0.0D, 13.0D).move(0.0D, 0.0D, 0.25D).optimize());
    return getShapeForEachState(state -> Shapes.or(
          SHAPE_LEAF.get(state.getValue(TILT)), (VoxelShape)
          stems.get(state.getValue(FACING))), new Property[] { WATERLOGGED });
  }
  
  public static void placeWithRandomHeight(LevelAccessor level, RandomSource random, BlockPos stemBottomPos, Direction facing) {
    int desiredHeight = Mth.nextInt(random, 2, 5);
    BlockPos.MutableBlockPos pos = stemBottomPos.mutable();
    int height = 0;
    while (height < desiredHeight && canPlaceAt(level, pos)) {
      height++;
      pos.move(Direction.UP);
    } 
    int leafY = stemBottomPos.getY() + height - 1;
    pos.setY(stemBottomPos.getY());
    while (pos.getY() < leafY) {
      BigDripleafStemBlock.place(level, pos, level.getFluidState(pos), facing);
      pos.move(Direction.UP);
    } 
    place(level, pos, level.getFluidState(pos), facing);
  }
  
  private static boolean canReplace(BlockState oldState) {
    return (oldState.isAir() || oldState.is(Blocks.WATER) || oldState.is(Blocks.SMALL_DRIPLEAF));
  }
  
  protected static boolean canPlaceAt(LevelReader level, BlockPos pos) {
    return canGrowInto(level, pos);
  }
  
  protected static boolean canGrowInto(LevelReader level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    return (level.isInsideBuildHeight(pos) && canReplace(state));
  }
  
  protected static boolean place(LevelAccessor level, BlockPos pos, FluidState fluidState, Direction facing) {
    BlockState newState = Blocks.BIG_DRIPLEAF.defaultBlockState()
      .setValue(WATERLOGGED, Boolean.valueOf(fluidState.isSourceOfType(Fluids.WATER)))
      .setValue(FACING, facing);
    return level.setBlock(pos, newState, 3);
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile projectile) {
    setTiltAndScheduleTick(state, level, blockHit.getBlockPos(), Tilt.FULL, SoundEvents.BIG_DRIPLEAF_TILT_DOWN);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos belowPos = pos.below();
    BlockState belowState = level.getBlockState(belowPos);
    return (belowState.is(this) || belowState.is(Blocks.BIG_DRIPLEAF_STEM) || belowState.is(BlockTags.SUPPORTS_BIG_DRIPLEAF));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour == Direction.UP && neighbourState.is(this))
      return Blocks.BIG_DRIPLEAF_STEM.withPropertiesOf(state); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return canGrowInto(level, pos.above());
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    BlockPos abovePos = pos.above();
    if (canPlaceAt(level, abovePos)) {
      Direction facing = (Direction)state.getValue(FACING);
      BigDripleafStemBlock.place(level, pos, state.getFluidState(), facing);
      place(level, abovePos, level.getBlockState(abovePos).getFluidState(), facing);
    } 
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (level.isClientSide())
      return; 
    if (state.getValue(TILT) == Tilt.NONE && canEntityTilt(pos, entity) && !level.hasNeighborSignal(pos))
      setTiltAndScheduleTick(state, level, pos, Tilt.UNSTABLE, null); 
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.hasNeighborSignal(pos)) {
      resetTilt(state, level, pos);
      return;
    } 
    Tilt tilt = (Tilt)state.getValue(TILT);
    if (tilt == Tilt.UNSTABLE) {
      setTiltAndScheduleTick(state, level, pos, Tilt.PARTIAL, SoundEvents.BIG_DRIPLEAF_TILT_DOWN);
    } else if (tilt == Tilt.PARTIAL) {
      setTiltAndScheduleTick(state, level, pos, Tilt.FULL, SoundEvents.BIG_DRIPLEAF_TILT_DOWN);
    } else if (tilt == Tilt.FULL) {
      resetTilt(state, level, pos);
    } 
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.hasNeighborSignal(pos))
      resetTilt(state, level, pos); 
  }
  
  private static void playTiltSound(Level level, BlockPos pos, SoundEvent tiltSound) {
    float pitch = Mth.randomBetween(level.getRandom(), 0.8F, 1.2F);
    level.playSound(null, pos, tiltSound, SoundSource.BLOCKS, 1.0F, pitch);
  }
  
  private static boolean canEntityTilt(BlockPos pos, Entity entity) {
    return (entity.onGround() && (entity.position()).y > (double)((float)pos.getY() + 0.6875F));
  }
  
  private void setTiltAndScheduleTick(BlockState state, Level level, BlockPos pos, Tilt tilt, SoundEvent sound) {
    setTilt(state, level, pos, tilt);
    if (sound != null)
      playTiltSound(level, pos, sound); 
    int tickDelay = DELAY_UNTIL_NEXT_TILT_STATE.getInt(tilt);
    if (tickDelay != -1)
      level.scheduleTick(pos, this, tickDelay); 
  }
  
  private static void resetTilt(BlockState state, Level level, BlockPos pos) {
    setTilt(state, level, pos, Tilt.NONE);
    if (state.getValue(TILT) != Tilt.NONE)
      playTiltSound(level, pos, SoundEvents.BIG_DRIPLEAF_TILT_UP); 
  }
  
  private static void setTilt(BlockState state, Level level, BlockPos pos, Tilt tilt) {
    Tilt previousTilt = (Tilt)state.getValue(TILT);
    level.setBlock(pos, state.setValue(TILT, tilt), 2);
    if (tilt.causesVibration() && tilt != previousTilt)
      level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos); 
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE_LEAF.get(state.getValue(TILT));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState belowState = context.getLevel().getBlockState(context.getClickedPos().below());
    FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean belowIsDripleafPart = (belowState.is(Blocks.BIG_DRIPLEAF) || belowState.is(Blocks.BIG_DRIPLEAF_STEM));
    return defaultBlockState()
      .setValue(WATERLOGGED, Boolean.valueOf(fluidState.isSourceOfType(Fluids.WATER)))
      .setValue(FACING, belowIsDripleafPart ? belowState.getValue(FACING) : context.getHorizontalDirection().getOpposite());
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(WATERLOGGED, FACING, TILT);
  }
}
