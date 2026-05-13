package net.minecraft.world.level.block;

import com.google.common.collect.Maps;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FenceGateBlock extends HorizontalDirectionalBlock {
  public static final MapCodec<FenceGateBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WoodType.CODEC.fieldOf("wood_type").forGetter(b -> b.type), 
        (App)propertiesCodec())
      .apply((Applicative)i, FenceGateBlock::new));
  
  public MapCodec<FenceGateBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final BooleanProperty IN_WALL = BlockStateProperties.IN_WALL;
  
  private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateHorizontalAxis(Block.cube(16.0D, 16.0D, 4.0D));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPES_WALL = Maps.newEnumMap(Util.mapValues(SHAPES, v -> Shapes.join(v, Block.column(16.0D, 13.0D, 16.0D), BooleanOp.ONLY_FIRST)));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPE_COLLISION = Shapes.rotateHorizontalAxis(Block.column(16.0D, 4.0D, 0.0D, 24.0D));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPE_SUPPORT = Shapes.rotateHorizontalAxis(Block.column(16.0D, 4.0D, 5.0D, 24.0D));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPE_OCCLUSION = Shapes.rotateHorizontalAxis(Shapes.or(
        Block.box(0.0D, 5.0D, 7.0D, 2.0D, 16.0D, 9.0D), 
        Block.box(14.0D, 5.0D, 7.0D, 16.0D, 16.0D, 9.0D)));
  
  private static final Map<Direction.Axis, VoxelShape> SHAPE_OCCLUSION_WALL = Maps.newEnumMap(Util.mapValues(SHAPE_OCCLUSION, v -> v.move(0.0D, -0.1875D, 0.0D).optimize()));
  
  private final WoodType type;
  
  public FenceGateBlock(WoodType type, BlockBehaviour.Properties properties) {
    super(properties.sound(type.soundType()));
    this.type = type;
    registerDefaultState(this.stateDefinition.any().setValue(OPEN, Boolean.valueOf(false)).setValue(POWERED, Boolean.valueOf(false)).setValue(IN_WALL, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    Direction.Axis axis = ((Direction)state.getValue(FACING)).getAxis();
    return ((Boolean)state.getValue(IN_WALL) ? SHAPES_WALL : SHAPES).get(axis);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    Direction.Axis axis = directionToNeighbour.getAxis();
    if (((Direction)state.getValue(FACING)).getClockWise().getAxis() == axis) {
      boolean inWall = (isWall(neighbourState) || isWall(level.getBlockState(pos.relative(directionToNeighbour.getOpposite()))));
      return state.setValue(IN_WALL, Boolean.valueOf(inWall));
    } 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    Direction.Axis axis = ((Direction)state.getValue(FACING)).getAxis();
    return (Boolean)state.getValue(OPEN) ? Shapes.empty() : SHAPE_SUPPORT.get(axis);
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    Direction.Axis axis = ((Direction)state.getValue(FACING)).getAxis();
    return (Boolean)state.getValue(OPEN) ? Shapes.empty() : SHAPE_COLLISION.get(axis);
  }
  
  protected VoxelShape getOcclusionShape(BlockState state) {
    Direction.Axis axis = ((Direction)state.getValue(FACING)).getAxis();
    return ((Boolean)state.getValue(IN_WALL) ? SHAPE_OCCLUSION_WALL : SHAPE_OCCLUSION).get(axis);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    switch (type) {
      case LAND:
      
      case WATER:
      
      case AIR:
      
      default:
        break;
    } 
    return 


      
      false;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    boolean isOpen = level.hasNeighborSignal(pos);
    Direction direction = context.getHorizontalDirection();
    Direction.Axis axis = direction.getAxis();
    boolean inWall = ((axis == Direction.Axis.Z && (isWall(level.getBlockState(pos.west())) || isWall(level.getBlockState(pos.east())))) || (axis == Direction.Axis.X && (
      isWall(level.getBlockState(pos.north())) || isWall(level.getBlockState(pos.south())))));
    return defaultBlockState().setValue(FACING, direction).setValue(OPEN, Boolean.valueOf(isOpen)).setValue(POWERED, Boolean.valueOf(isOpen)).setValue(IN_WALL, Boolean.valueOf(inWall));
  }
  
  private boolean isWall(BlockState state) {
    return state.is(BlockTags.WALLS);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if ((Boolean)state.getValue(OPEN)) {
      state = state.setValue(OPEN, Boolean.valueOf(false));
      level.setBlock(pos, state, 10);
    } else {
      Direction direction = player.getDirection();
      if (state.getValue(FACING) == direction.getOpposite())
        state = state.setValue(FACING, direction); 
      state = state.setValue(OPEN, Boolean.valueOf(true));
      level.setBlock(pos, state, 10);
    } 
    boolean opens = (Boolean)state.getValue(OPEN);
    level.playSound(player, pos, opens ? this.type.fenceGateOpen() : this.type.fenceGateClose(), SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
    level.gameEvent(player, opens ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
    return InteractionResult.SUCCESS;
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks() && !((Boolean)state.getValue(POWERED))) {
      boolean open = (Boolean)state.getValue(OPEN);
      level.setBlockAndUpdate(pos, state.setValue(OPEN, Boolean.valueOf(!open)));
      level.playSound(null, pos, open ? this.type.fenceGateClose() : this.type.fenceGateOpen(), SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
      level.gameEvent(open ? GameEvent.BLOCK_CLOSE : GameEvent.BLOCK_OPEN, pos, GameEvent.Context.of(state));
    } 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide())
      return; 
    boolean hasPower = level.hasNeighborSignal(pos);
    if ((Boolean)state.getValue(POWERED) != hasPower) {
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(hasPower)).setValue(OPEN, Boolean.valueOf(hasPower)), 2);
      if ((Boolean)state.getValue(OPEN) != hasPower) {
        level.playSound(null, pos, hasPower ? this.type.fenceGateOpen() : this.type.fenceGateClose(), SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(null, hasPower ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
      } 
    } 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, OPEN, POWERED, IN_WALL);
  }
  
  public static boolean connectsToDirection(BlockState state, Direction direction) {
    return (((Direction)state.getValue(FACING)).getAxis() == direction.getClockWise().getAxis());
  }
}
