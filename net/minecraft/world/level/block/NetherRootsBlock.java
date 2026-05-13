package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class NetherRootsBlock extends VegetationBlock {
  public static final MapCodec<NetherRootsBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)TagKey.codec((ResourceKey)Registries.BLOCK).fieldOf("support_blocks").forGetter(b -> b.supportBlocks), 
        (App)propertiesCodec())
      .apply((Applicative)i, NetherRootsBlock::new));
  
  public MapCodec<NetherRootsBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(12.0D, 0.0D, 13.0D);
  
  private final TagKey<Block> supportBlocks;
  
  protected NetherRootsBlock(TagKey<Block> supportBlocks, BlockBehaviour.Properties properties) {
    super(properties);
    this.supportBlocks = supportBlocks;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return state.is(this.supportBlocks);
  }
}
