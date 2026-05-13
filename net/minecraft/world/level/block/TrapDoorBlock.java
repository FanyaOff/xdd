package net.minecraft.world.level.block;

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
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TrapDoorBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<TrapDoorBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockSetType.CODEC.fieldOf("block_set_type").forGetter(b -> b.type), 
        (App)propertiesCodec())
      .apply((Applicative)i, TrapDoorBlock::new));
  
  public MapCodec<? extends TrapDoorBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
  
  public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateAll(Block.boxZ(16.0D, 13.0D, 16.0D));
  
  private final BlockSetType type;
  
  protected TrapDoorBlock(BlockSetType type, BlockBehaviour.Properties properties) {
    super(properties.sound(type.soundType()));
    this.type = type;
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, Boolean.valueOf(false)).setValue(HALF, Half.BOTTOM).setValue(POWERED, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get((Boolean)state.getValue(OPEN) ? 
        state.getValue(FACING) : (
        (state.getValue(HALF) == Half.TOP) ? Direction.DOWN : Direction.UP));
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
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!this.type.canOpenByHand())
      return InteractionResult.PASS; 
    toggle(state, level, pos, player);
    return InteractionResult.SUCCESS;
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks() && this.type.canOpenByWindCharge() && !((Boolean)state.getValue(POWERED)))
      toggle(state, level, pos, null); 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  private void toggle(BlockState state, Level level, BlockPos pos, Player player) {
    BlockState updated = state.cycle(OPEN);
    level.setBlock(pos, updated, 2);
    if ((Boolean)updated.getValue(WATERLOGGED))
      level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    playSound(player, level, pos, ((Boolean)updated.getValue(OPEN)).booleanValue());
  }
  
  protected void playSound(Player player, Level level, BlockPos pos, boolean opening) {
    level.playSound(player, pos, opening ? this.type.trapdoorOpen() : this.type.trapdoorClose(), SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
    level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide())
      return; 
    boolean signal = level.hasNeighborSignal(pos);
    if (signal != (Boolean)state.getValue(POWERED)) {
      if ((Boolean)state.getValue(OPEN) != signal) {
        state = state.setValue(OPEN, Boolean.valueOf(signal));
        playSound(null, level, pos, signal);
      } 
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(signal)), 2);
      if ((Boolean)state.getValue(WATERLOGGED))
        level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    } 
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = defaultBlockState();
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    Direction clickedFace = context.getClickedFace();
    if (context.replacingClickedOnBlock() || !clickedFace.getAxis().isHorizontal()) {
      state = state.setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(HALF, (clickedFace == Direction.UP) ? Half.BOTTOM : Half.TOP);
    } else {
      state = state.setValue(FACING, clickedFace).setValue(HALF, ((context.getClickLocation()).y - (double)context.getClickedPos().getY() > 0.5D) ? Half.TOP : Half.BOTTOM);
    } 
    if (context.getLevel().hasNeighborSignal(context.getClickedPos()))
      state = state.setValue(OPEN, Boolean.valueOf(true)).setValue(POWERED, Boolean.valueOf(true)); 
    return state.setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, OPEN, HALF, POWERED, WATERLOGGED);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected BlockSetType getType() {
    return this.type;
  }
}
