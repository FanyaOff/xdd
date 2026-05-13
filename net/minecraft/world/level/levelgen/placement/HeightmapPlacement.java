package net.minecraft.world.level.levelgen.placement;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

public class HeightmapPlacement extends PlacementModifier {
  public static final MapCodec<HeightmapPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Heightmap.Types.CODEC.fieldOf("heightmap").forGetter(c -> c.heightmap))
      .apply((Applicative)i, HeightmapPlacement::new));
  
  private final Heightmap.Types heightmap;
  
  private HeightmapPlacement(Heightmap.Types heightmap) {
    this.heightmap = heightmap;
  }
  
  public static HeightmapPlacement onHeightmap(Heightmap.Types heightmap) {
    return new HeightmapPlacement(heightmap);
  }
  
  public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
    int x = origin.getX();
    int z = origin.getZ();
    int height = context.getHeight(this.heightmap, x, z);
    if (height > context.getMinY())
      return Stream.of(new BlockPos(x, height, z)); 
    return Stream.of();
  }
  
  public PlacementModifierType<?> type() {
    return PlacementModifierType.HEIGHTMAP;
  }
}
