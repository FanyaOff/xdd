package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public class StandingSignBlock extends SignBlock implements PlainSignBlock {
  public static final MapCodec<StandingSignBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        WoodType.CODEC.fieldOf("wood_type").forGetter(SignBlock::type), 
        (App)propertiesCodec())
      .apply((Applicative)i, StandingSignBlock::new));
  
  public MapCodec<StandingSignBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
  
  public StandingSignBlock(WoodType type, BlockBehaviour.Properties properties) {
    super(type, properties.sound(type.soundType()));
    registerDefaultState(this.stateDefinition.any().setValue(ROTATION, Integer.valueOf(8)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return level.getBlockState(pos.below()).isSolid();
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    return defaultBlockState().setValue(ROTATION, Integer.valueOf(RotationSegment.convertToSegment(context.getRotation() + 180.0F))).setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN && !canSurvive(state, level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public float getYRotationDegrees(BlockState state) {
    return RotationSegment.convertToDegrees(((Integer)state.getValue(ROTATION)).intValue());
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(ROTATION, Integer.valueOf(rotation.rotate(((Integer)state.getValue(ROTATION)).intValue(), 16)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(ROTATION, Integer.valueOf(mirror.mirror(((Integer)state.getValue(ROTATION)).intValue(), 16)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(ROTATION, WATERLOGGED);
  }
  
  public PlainSignBlock.Attachment attachmentPoint(BlockState state) {
    return PlainSignBlock.Attachment.GROUND;
  }
}
