package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FarmlandBlock extends Block {
  public static final MapCodec<FarmlandBlock> CODEC = simpleCodec(FarmlandBlock::new);
  
  public MapCodec<FarmlandBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty MOISTURE = BlockStateProperties.MOISTURE;
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 15.0D);
  
  public static final int MAX_MOISTURE = 7;
  
  protected FarmlandBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(MOISTURE, Integer.valueOf(0)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.UP && !state.canSurvive(level, pos))
      ticks.scheduleTick(pos, this, 1); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState aboveState = level.getBlockState(pos.above());
    return (!aboveState.isSolid() || shouldMaintainFarmland(level, pos));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    if (!defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos()))
      return Blocks.DIRT.defaultBlockState(); 
    return super.getStateForPlacement(context);
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!state.canSurvive(level, pos))
      turnToDirt(null, state, level, pos); 
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    int moisture = (Integer)state.getValue(MOISTURE);
    if (isNearWater(level, pos) || level.isRainingAt(pos.above())) {
      if (moisture < 7)
        level.setBlock(pos, state.setValue(MOISTURE, Integer.valueOf(7)), 2); 
    } else if (moisture > 0) {
      level.setBlock(pos, state.setValue(MOISTURE, Integer.valueOf(moisture - 1)), 2);
    } else if (!shouldMaintainFarmland(level, pos)) {
      turnToDirt(null, state, level, pos);
    } 
  }
  
  public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if ((double)level.getRandom().nextFloat() < fallDistance - 0.5D && entity instanceof net.minecraft.world.entity.LivingEntity && (
        entity instanceof net.minecraft.world.entity.player.Player || serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)))
        if (entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() > 0.512F)
          turnToDirt(entity, state, level, pos);  
    } 
    super.fallOn(level, state, pos, entity, fallDistance);
  }
  
  public static void turnToDirt(Entity sourceEntity, BlockState state, Level level, BlockPos pos) {
    BlockState newState = pushEntitiesUp(state, Blocks.DIRT.defaultBlockState(), level, pos);
    level.setBlockAndUpdate(pos, newState);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(sourceEntity, newState));
  }
  
  private static boolean shouldMaintainFarmland(BlockGetter level, BlockPos pos) {
    return level.getBlockState(pos.above()).is(BlockTags.MAINTAINS_FARMLAND);
  }
  
  private static boolean isNearWater(LevelReader level, BlockPos pos) {
    for (BlockPos blockPos : BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 1, 4))) {
      if (level.getFluidState(blockPos).is(FluidTags.WATER))
        return true; 
    } 
    return false;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(MOISTURE);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
