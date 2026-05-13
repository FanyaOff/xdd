package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WallTorchBlock extends TorchBlock {
  public static final MapCodec<WallTorchBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        PARTICLE_OPTIONS_FIELD.forGetter(b -> b.flameParticle), 
        (App)propertiesCodec())
      .apply((Applicative)i, WallTorchBlock::new));
  
  public MapCodec<WallTorchBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.boxZ(5.0D, 3.0D, 13.0D, 11.0D, 16.0D));
  
  protected WallTorchBlock(SimpleParticleType flameParticle, BlockBehaviour.Properties properties) {
    super(flameParticle, properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return getShape(state);
  }
  
  public static VoxelShape getShape(BlockState state) {
    return SHAPES.get(state.getValue(FACING));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return canSurvive(level, pos, (Direction)state.getValue(FACING));
  }
  
  public static boolean canSurvive(LevelReader level, BlockPos pos, Direction facing) {
    BlockPos relativePos = pos.relative(facing.getOpposite());
    BlockState relativeState = level.getBlockState(relativePos);
    return relativeState.isFaceSturdy(level, relativePos, facing);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = defaultBlockState();
    LevelReader level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Direction[] directions = context.getNearestLookingDirections();
    for (Direction direction : directions) {
      if (direction.getAxis().isHorizontal()) {
        Direction facing = direction.getOpposite();
        state = state.setValue(FACING, facing);
        if (state.canSurvive(level, pos))
          return state; 
      } 
    } 
    return null;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return state;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    Direction direction = (Direction)state.getValue(FACING);
    double x = (double)pos.getX() + 0.5D;
    double y = (double)pos.getY() + 0.7D;
    double z = (double)pos.getZ() + 0.5D;
    double h = 0.22D;
    double r = 0.27D;
    Direction opposite = direction.getOpposite();
    level.addParticle(ParticleTypes.SMOKE, x + 0.27D * (double)opposite.getStepX(), y + 0.22D, z + 0.27D * (double)opposite.getStepZ(), 0.0D, 0.0D, 0.0D);
    level.addParticle(this.flameParticle, x + 0.27D * (double)opposite.getStepX(), y + 0.22D, z + 0.27D * (double)opposite.getStepZ(), 0.0D, 0.0D, 0.0D);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING);
  }
}
