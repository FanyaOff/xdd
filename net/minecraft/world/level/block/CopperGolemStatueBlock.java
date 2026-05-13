package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CopperGolemStatueBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CopperGolemStatueBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<CopperGolemStatueBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WeatheringCopper.WeatherState.CODEC.fieldOf("weathering_state").forGetter(CopperGolemStatueBlock::getWeatheringState), 
        (App)propertiesCodec())
      .apply((Applicative)i, CopperGolemStatueBlock::new));
  
  public MapCodec<? extends CopperGolemStatueBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  
  public static final EnumProperty<Pose> POSE = BlockStateProperties.COPPER_GOLEM_POSE;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE = Block.column(10.0D, 0.0D, 14.0D);
  
  private final WeatheringCopper.WeatherState weatheringState;
  
  public CopperGolemStatueBlock(WeatheringCopper.WeatherState weatherState, BlockBehaviour.Properties properties) {
    super(properties);
    this.weatheringState = weatherState;
    registerDefaultState(defaultBlockState()
        .setValue(FACING, Direction.NORTH)
        .setValue(POSE, Pose.STANDING)
        .setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(FACING, POSE, WATERLOGGED);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    return defaultBlockState()
      .setValue(FACING, context.getHorizontalDirection().getOpposite())
      .setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  public WeatheringCopper.WeatherState getWeatheringState() {
    return this.weatheringState;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (itemStack.is(ItemTags.AXES))
      return InteractionResult.PASS; 
    updatePose(level, state, pos, player);
    return InteractionResult.SUCCESS;
  }
  
  protected void updatePose(Level level, BlockState state, BlockPos pos, Player player) {
    level.playSound(null, pos, SoundEvents.COPPER_GOLEM_BECOME_STATUE, SoundSource.BLOCKS);
    level.setBlock(pos, state.setValue(POSE, ((Pose)state.getValue(POSE)).getNextPose()), 3);
    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return (type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new CopperGolemStatueBlockEntity(worldPosition, blockState);
  }
  
  public boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
    return oldState.is(BlockTags.COPPER_GOLEM_STATUES);
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return ((Pose)state.getValue(POSE)).ordinal() + 1;
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof CopperGolemStatueBlockEntity) {
      CopperGolemStatueBlockEntity entity = (CopperGolemStatueBlockEntity)blockEntity;
      return entity.getItem(asItem().getDefaultInstance(), (Pose)state.getValue(POSE));
    } 
    return super.getCloneItemStack(level, pos, state, includeData);
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    level.updateNeighbourForOutputSignal(pos, state.getBlock());
  }
  
  public enum Pose implements StringRepresentable {
    STANDING("standing"),
    SITTING("sitting"),
    RUNNING("running"),
    STAR("star");
    
    public static final IntFunction<Pose> BY_ID = ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final Codec<Pose> CODEC = StringRepresentable.fromEnum(Pose::values);
    
    private final String name;
    
    Pose(String name) {
      this.name = name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public Pose getNextPose() {
      return BY_ID.apply(ordinal() + 1);
    }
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
}
