package net.minecraft.world.level.levelgen.structure.templatesystem;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;

public class GravityProcessor implements StructureProcessor {
  public static final MapCodec<GravityProcessor> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Heightmap.Types.CODEC.optionalFieldOf("heightmap", Heightmap.Types.WORLD_SURFACE_WG).forGetter(p -> p.heightmap), (App)
        Codec.INT.optionalFieldOf("offset", Integer.valueOf(0)).forGetter(p -> p.offset))
      .apply((Applicative)i, GravityProcessor::new));
  
  private final Heightmap.Types heightmap;
  
  private final int offset;
  
  public GravityProcessor(Heightmap.Types heightmap, int offset) {
    this.heightmap = heightmap;
    this.offset = offset;
  }
  
  public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureTemplate.StructureBlockInfo processedBlockInfo, StructurePlaceSettings settings) {
    Heightmap.Types heightmap;
    if (level instanceof net.minecraft.server.level.ServerLevel) {
      if (this.heightmap == Heightmap.Types.WORLD_SURFACE_WG) {
        heightmap = Heightmap.Types.WORLD_SURFACE;
      } else if (this.heightmap == Heightmap.Types.OCEAN_FLOOR_WG) {
        heightmap = Heightmap.Types.OCEAN_FLOOR;
      } else {
        heightmap = this.heightmap;
      } 
    } else {
      heightmap = this.heightmap;
    } 
    BlockPos pos = processedBlockInfo.pos();
    int height = level.getHeight(heightmap, pos.getX(), pos.getZ()) + this.offset;
    int delta = templateRelativePos.getY();
    return new StructureTemplate.StructureBlockInfo(new BlockPos(pos.getX(), height + delta, pos.getZ()), processedBlockInfo.state(), processedBlockInfo.nbt());
  }
  
  public MapCodec<GravityProcessor> codec() {
    return MAP_CODEC;
  }
}
