package net.minecraft.world.level.levelgen.placement;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;

public class FixedPlacement extends PlacementModifier {
  public static final MapCodec<FixedPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockPos.CODEC.listOf().fieldOf("positions").forGetter(c -> c.positions))
      .apply((Applicative)i, FixedPlacement::new));
  
  private final List<BlockPos> positions;
  
  public static FixedPlacement of(BlockPos... pos) {
    return new FixedPlacement(List.of(pos));
  }
  
  private FixedPlacement(List<BlockPos> positions) {
    this.positions = positions;
  }
  
  public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
    int chunkX = SectionPos.blockToSectionCoord(origin.getX());
    int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
    boolean hasPositions = false;
    for (BlockPos position : this.positions) {
      if (isSameChunk(chunkX, chunkZ, position)) {
        hasPositions = true;
        break;
      } 
    } 
    if (!hasPositions)
      return Stream.empty(); 
    return this.positions.stream().filter(pos -> isSameChunk(chunkX, chunkZ, pos));
  }
  
  private static boolean isSameChunk(int chunkX, int chunkZ, BlockPos position) {
    return (chunkX == SectionPos.blockToSectionCoord(position.getX()) && chunkZ == SectionPos.blockToSectionCoord(position.getZ()));
  }
  
  public PlacementModifierType<?> type() {
    return PlacementModifierType.FIXED_PLACEMENT;
  }
}
