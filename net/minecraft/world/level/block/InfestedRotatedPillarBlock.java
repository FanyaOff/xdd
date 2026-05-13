package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

public class InfestedRotatedPillarBlock extends InfestedBlock {
  public static final MapCodec<InfestedRotatedPillarBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("host").forGetter(InfestedBlock::getHostBlock), 
        (App)propertiesCodec())
      .apply((Applicative)i, InfestedRotatedPillarBlock::new));
  
  public MapCodec<InfestedRotatedPillarBlock> codec() {
    return CODEC;
  }
  
  public InfestedRotatedPillarBlock(Block hostBlock, BlockBehaviour.Properties properties) {
    super(hostBlock, properties);
    registerDefaultState(defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return RotatedPillarBlock.rotatePillar(state, rotation);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(RotatedPillarBlock.AXIS);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(RotatedPillarBlock.AXIS, context.getClickedFace().getAxis());
  }
}
