package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DriedGhastBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<DriedGhastBlock> CODEC = simpleCodec(DriedGhastBlock::new);
  
  public static final int MAX_HYDRATION_LEVEL = 3;
  
  public MapCodec<DriedGhastBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty HYDRATION_LEVEL = BlockStateProperties.DRIED_GHAST_HYDRATION_LEVELS;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final int HYDRATION_TICK_DELAY = 5000;
  
  private static final VoxelShape SHAPE = Block.column(10.0D, 10.0D, 0.0D, 10.0D);
  
  public DriedGhastBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HYDRATION_LEVEL, Integer.valueOf(0)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, HYDRATION_LEVEL, WATERLOGGED);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  public int getHydrationLevel(BlockState state) {
    return (Integer)state.getValue(HYDRATION_LEVEL);
  }
  
  private boolean isReadyToSpawn(BlockState state) {
    return (getHydrationLevel(state) == 3);
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED)) {
      tickWaterlogged(state, level, position, random);
      return;
    } 
    int hydrationLevel = getHydrationLevel(state);
    if (hydrationLevel > 0) {
      level.setBlock(position, state.setValue(HYDRATION_LEVEL, Integer.valueOf(hydrationLevel - 1)), 2);
      level.gameEvent(GameEvent.BLOCK_CHANGE, position, GameEvent.Context.of(state));
    } 
  }
  
  private void tickWaterlogged(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
    if (!isReadyToSpawn(state)) {
      level.playSound(null, position, SoundEvents.DRIED_GHAST_TRANSITION, SoundSource.BLOCKS, 1.0F, 1.0F);
      level.setBlock(position, state.setValue(HYDRATION_LEVEL, Integer.valueOf(getHydrationLevel(state) + 1)), 2);
      level.gameEvent(GameEvent.BLOCK_CHANGE, position, GameEvent.Context.of(state));
    } else {
      spawnGhastling(level, position, state);
    } 
  }
  
  private void spawnGhastling(ServerLevel level, BlockPos position, BlockState state) {
    level.removeBlock(position, false);
    HappyGhast ghastling = EntityTypes.HAPPY_GHAST.create(level, EntitySpawnReason.BREEDING);
    if (ghastling != null) {
      Vec3 spawnAt = Vec3.atBottomCenterOf(position);
      ghastling.setBaby(true);
      float blockRotation = Direction.getYRot((Direction)state.getValue(FACING));
      ghastling.setYHeadRot(blockRotation);
      ghastling.snapTo(spawnAt.x(), spawnAt.y(), spawnAt.z(), blockRotation, 0.0F);
      level.addFreshEntity(ghastling);
      level.playSound(null, ghastling, SoundEvents.GHASTLING_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
    } 
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    double x = (double)pos.getX() + 0.5D;
    double y = (double)pos.getY() + 0.5D;
    double z = (double)pos.getZ() + 0.5D;
    if (!((Boolean)state.getValue(WATERLOGGED))) {
      if (random.nextInt(40) == 0 && level.getBlockState(pos.below()).is(BlockTags.TRIGGERS_AMBIENT_DRIED_GHAST_BLOCK_SOUNDS))
        level.playLocalSound(x, y, z, SoundEvents.DRIED_GHAST_AMBIENT, SoundSource.BLOCKS, 1.0F, 1.0F, false); 
      if (random.nextInt(6) == 0)
        level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z, 0.0D, 0.02D, 0.0D); 
    } else {
      if (random.nextInt(40) == 0)
        level.playLocalSound(x, y, z, SoundEvents.DRIED_GHAST_AMBIENT_WATER, SoundSource.BLOCKS, 1.0F, 1.0F, false); 
      if (random.nextInt(6) == 0)
        level.addParticle(ParticleTypes.HAPPY_VILLAGER, x + (double)((random.nextFloat() * 2.0F - 1.0F) / 3.0F), y + 0.4D, z + (double)((random.nextFloat() * 2.0F - 1.0F) / 3.0F), 0.0D, (double)random.nextFloat(), 0.0D); 
    } 
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (((Boolean)state.getValue(WATERLOGGED) || (Integer)state.getValue(HYDRATION_LEVEL) > 0) && !level.getBlockTicks().hasScheduledTick(pos, this))
      level.scheduleTick(pos, this, 5000); 
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean isWaterSource = replacedFluidState.is(Fluids.WATER);
    return super.getStateForPlacement(context).setValue(WATERLOGGED, Boolean.valueOf(isWaterSource)).setValue(FACING, context.getHorizontalDirection().getOpposite());
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    if ((Boolean)state.getValue(BlockStateProperties.WATERLOGGED) || !fluidState.is(Fluids.WATER))
      return false; 
    if (!level.isClientSide()) {
      level.setBlock(pos, state.setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(true)), 3);
      level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
      level.playSound(null, pos, SoundEvents.DRIED_GHAST_PLACE_IN_WATER, SoundSource.BLOCKS, 1.0F, 1.0F);
    } 
    return true;
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    super.setPlacedBy(level, pos, state, by, itemStack);
    level.playSound(null, pos, (Boolean)state.getValue(WATERLOGGED) ? SoundEvents.DRIED_GHAST_PLACE_IN_WATER : SoundEvents.DRIED_GHAST_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
  }
  
  public boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
