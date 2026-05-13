package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TripWireBlock extends Block {
  public static final MapCodec<TripWireBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("hook").forGetter(b -> b.hook), 
        (App)propertiesCodec())
      .apply((Applicative)i, TripWireBlock::new));
  
  public MapCodec<TripWireBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final BooleanProperty ATTACHED = BlockStateProperties.ATTACHED;
  
  public static final BooleanProperty DISARMED = BlockStateProperties.DISARMED;
  
  public static final BooleanProperty NORTH = PipeBlock.NORTH;
  
  public static final BooleanProperty EAST = PipeBlock.EAST;
  
  public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
  
  public static final BooleanProperty WEST = PipeBlock.WEST;
  
  private static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = CrossCollisionBlock.PROPERTY_BY_DIRECTION;
  
  private static final VoxelShape SHAPE_ATTACHED = Block.column(16.0D, 1.0D, 2.5D);
  
  private static final VoxelShape SHAPE_NOT_ATTACHED = Block.column(16.0D, 0.0D, 8.0D);
  
  private static final int RECHECK_PERIOD = 10;
  
  private final Block hook;
  
  public TripWireBlock(Block hook, BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(POWERED, Boolean.valueOf(false)).setValue(ATTACHED, Boolean.valueOf(false)).setValue(DISARMED, Boolean.valueOf(false)).setValue(NORTH, Boolean.valueOf(false)).setValue(EAST, Boolean.valueOf(false)).setValue(SOUTH, Boolean.valueOf(false)).setValue(WEST, Boolean.valueOf(false)));
    this.hook = hook;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (Boolean)state.getValue(ATTACHED) ? SHAPE_ATTACHED : SHAPE_NOT_ATTACHED;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockGetter level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    return defaultBlockState()
      .setValue(NORTH, Boolean.valueOf(shouldConnectTo(level.getBlockState(pos.north()), Direction.NORTH)))
      .setValue(EAST, Boolean.valueOf(shouldConnectTo(level.getBlockState(pos.east()), Direction.EAST)))
      .setValue(SOUTH, Boolean.valueOf(shouldConnectTo(level.getBlockState(pos.south()), Direction.SOUTH)))
      .setValue(WEST, Boolean.valueOf(shouldConnectTo(level.getBlockState(pos.west()), Direction.WEST)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour.getAxis().isHorizontal())
      return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), Boolean.valueOf(shouldConnectTo(neighbourState, directionToNeighbour))); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.is(state.getBlock()))
      return; 
    updateSource(level, pos, state);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (!movedByPiston)
      updateSource(level, pos, state.setValue(POWERED, Boolean.valueOf(true))); 
  }
  
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (!level.isClientSide() && !player.getMainHandItem().isEmpty() && player.getMainHandItem().is(Items.SHEARS)) {
      level.setBlock(pos, state.setValue(DISARMED, Boolean.valueOf(true)), 260);
      level.gameEvent(player, GameEvent.SHEAR, pos);
    } 
    return super.playerWillDestroy(level, pos, state, player);
  }
  
  private void updateSource(Level level, BlockPos pos, BlockState state) {
    for (Direction direction : new Direction[] { Direction.SOUTH, Direction.WEST }) {
      for (int i = 1; i < 42; i++) {
        BlockPos testPos = pos.relative(direction, i);
        BlockState block = level.getBlockState(testPos);
        if (block.is(this.hook)) {
          if (block.getValue(TripWireHookBlock.FACING) == direction.getOpposite()) {
            TripWireHookBlock.calculateState(level, testPos, block, false, true, i, state);
            break;
          } 
          break;
        } 
        if (!block.is(this))
          break; 
      } 
    } 
  }
  
  protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    return state.getShape(level, pos);
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (level.isClientSide())
      return; 
    if ((Boolean)state.getValue(POWERED))
      return; 
    checkPressed(level, pos, List.of(entity));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!((Boolean)level.getBlockState(pos).getValue(POWERED)))
      return; 
    checkPressed(level, pos);
  }
  
  private void checkPressed(Level level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    List<? extends Entity> entities = level.getEntities(null, state.getShape(level, pos).bounds().move(pos));
    checkPressed(level, pos, entities);
  }
  
  private void checkPressed(Level level, BlockPos pos, List<? extends Entity> entities) {
    BlockState state = level.getBlockState(pos);
    boolean wasPressed = (Boolean)state.getValue(POWERED);
    boolean shouldBePressed = false;
    if (!entities.isEmpty())
      for (Entity entity : entities) {
        if (!entity.isIgnoringBlockTriggers()) {
          shouldBePressed = true;
          break;
        } 
      }  
    if (shouldBePressed != wasPressed) {
      state = state.setValue(POWERED, Boolean.valueOf(shouldBePressed));
      level.setBlock(pos, state, 3);
      updateSource(level, pos, state);
    } 
    if (shouldBePressed)
      level.scheduleTick(new BlockPos(pos), this, 10); 
  }
  
  public boolean shouldConnectTo(BlockState blockState, Direction direction) {
    if (blockState.is(this.hook))
      return (blockState.getValue(TripWireHookBlock.FACING) == direction.getOpposite()); 
    return blockState.is(this);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    switch (rotation) {
      case CLOCKWISE_180:
      
      case COUNTERCLOCKWISE_90:
      
      case CLOCKWISE_90:
      
      default:
        break;
    } 
    return 


      
      state;
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    switch (mirror) {
      case LEFT_RIGHT:
        return state.setValue(NORTH, state.getValue(SOUTH)).setValue(SOUTH, state.getValue(NORTH));
      case FRONT_BACK:
        return state.setValue(EAST, state.getValue(WEST)).setValue(WEST, state.getValue(EAST));
    } 
    return super.mirror(state, mirror);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(POWERED, ATTACHED, DISARMED, NORTH, EAST, WEST, SOUTH);
  }
}
