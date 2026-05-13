package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WallSignBlock extends SignBlock implements PlainSignBlock {
  public static final MapCodec<WallSignBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WoodType.CODEC.fieldOf("wood_type").forGetter(SignBlock::type), 
        (App)propertiesCodec())
      .apply((Applicative)i, WallSignBlock::new));
  
  public MapCodec<WallSignBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.boxZ(16.0D, 4.5D, 12.5D, 14.0D, 16.0D));
  
  public WallSignBlock(WoodType type, BlockBehaviour.Properties properties) {
    super(type, properties.sound(type.soundType()));
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES.get(state.getValue(FACING));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return level.getBlockState(pos.relative(((Direction)state.getValue(FACING)).getOpposite())).isSolid();
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = defaultBlockState();
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    LevelReader level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Direction[] directions = context.getNearestLookingDirections();
    for (Direction direction : directions) {
      if (direction.getAxis().isHorizontal()) {
        Direction facing = direction.getOpposite();
        state = state.setValue(FACING, facing);
        if (state.canSurvive(level, pos))
          return state.setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER))); 
      } 
    } 
    return null;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public float getYRotationDegrees(BlockState state) {
    return ((Direction)state.getValue(FACING)).toYRot();
  }
  
  public Vec3 getSignHitboxCenterPosition(BlockState state) {
    return SHAPES.get(state.getValue(FACING)).bounds().getCenter();
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, WATERLOGGED);
  }
  
  public PlainSignBlock.Attachment attachmentPoint(BlockState state) {
    return PlainSignBlock.Attachment.WALL;
  }
}
