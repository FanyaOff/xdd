package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AmethystClusterBlock extends AmethystBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<AmethystClusterBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.FLOAT.fieldOf("height").forGetter(b -> b.height), (App)
        Codec.FLOAT.fieldOf("width").forGetter(b -> b.width), 
        (App)propertiesCodec())
      .apply((Applicative)i, AmethystClusterBlock::new));
  
  public MapCodec<AmethystClusterBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
  
  private final float height;
  
  private final float width;
  
  private final Map<Direction, VoxelShape> shapes;
  
  public AmethystClusterBlock(float height, float width, BlockBehaviour.Properties props) {
    super(props);
    registerDefaultState(defaultBlockState().setValue(WATERLOGGED, Boolean.valueOf(false)).setValue(FACING, Direction.UP));
    this.shapes = Shapes.rotateAll(Block.boxZ((double)width, (double)(16.0F - height), 16.0D));
    this.height = height;
    this.width = width;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.get(state.getValue(FACING));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    Direction direction = (Direction)state.getValue(FACING);
    BlockPos adjacentPos = pos.relative(direction.getOpposite());
    return level.getBlockState(adjacentPos).isFaceSturdy(level, adjacentPos, direction);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour == ((Direction)state.getValue(FACING)).getOpposite() && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    LevelAccessor level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    return defaultBlockState()
      .setValue(WATERLOGGED, Boolean.valueOf(level.getFluidState(pos).is(Fluids.WATER)))
      .setValue(FACING, context.getClickedFace());
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(WATERLOGGED, FACING);
  }
}
