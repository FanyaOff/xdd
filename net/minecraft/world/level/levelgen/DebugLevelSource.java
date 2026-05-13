package net.minecraft.world.level.levelgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.blending.Blender;

public class DebugLevelSource extends ChunkGenerator {
  public static final MapCodec<DebugLevelSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)RegistryOps.retrieveElement(Biomes.PLAINS))
      .apply((Applicative)i, i.stable(DebugLevelSource::new)));
  
  private static final int BLOCK_MARGIN = 2;
  
  private static final List<BlockState> ALL_BLOCKS = (List<BlockState>)StreamSupport.stream(BuiltInRegistries.BLOCK.spliterator(), false).flatMap(b -> b.getStateDefinition().getPossibleStates().stream()).collect(Collectors.toList());
  
  private static final int GRID_WIDTH = Mth.ceil(Mth.sqrt((float)ALL_BLOCKS.size()));
  
  private static final int GRID_HEIGHT = Mth.ceil((float)ALL_BLOCKS.size() / (float)GRID_WIDTH);
  
  protected static final BlockState AIR = Blocks.AIR.defaultBlockState();
  
  protected static final BlockState BARRIER = Blocks.BARRIER.defaultBlockState();
  
  public static final int HEIGHT = 70;
  
  public static final int BARRIER_HEIGHT = 60;
  
  public DebugLevelSource(Holder.Reference<Biome> plains) {
    super(new FixedBiomeSource(plains));
  }
  
  protected MapCodec<? extends ChunkGenerator> codec() {
    return CODEC;
  }
  
  public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState randomState, ChunkAccess protoChunk) {}
  
  public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    ChunkPos centerPos = chunk.getPos();
    int chunkX = centerPos.x();
    int chunkZ = centerPos.z();
    for (int x = 0; x < 16; x++) {
      for (int z = 0; z < 16; z++) {
        int worldX = SectionPos.sectionToBlockCoord(chunkX, x);
        int worldZ = SectionPos.sectionToBlockCoord(chunkZ, z);
        level.setBlock(blockPos.set(worldX, 60, worldZ), BARRIER, 2);
        BlockState state = getBlockStateFor(worldX, worldZ);
        level.setBlock(blockPos.set(worldX, 70, worldZ), state, 2);
      } 
    } 
  }
  
  public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess centerChunk) {
    return CompletableFuture.completedFuture(centerChunk);
  }
  
  public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heightAccessor, RandomState randomState) {
    return 0;
  }
  
  public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heightAccessor, RandomState randomState) {
    return new NoiseColumn(0, new BlockState[0]);
  }
  
  public void addDebugScreenInfo(List<String> result, RandomState randomState, BlockPos feetPos) {}
  
  public static BlockState getBlockStateFor(int worldX, int worldZ) {
    BlockState state = AIR;
    if (worldX > 0 && worldZ > 0 && worldX % 2 != 0 && worldZ % 2 != 0) {
      worldX /= 2;
      worldZ /= 2;
      if (worldX <= GRID_WIDTH && worldZ <= GRID_HEIGHT) {
        int index = Mth.abs(worldX * GRID_WIDTH + worldZ);
        if (index < ALL_BLOCKS.size())
          state = ALL_BLOCKS.get(index); 
      } 
    } 
    return state;
  }
  
  public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk) {}
  
  public void spawnOriginalMobs(WorldGenRegion worldGenRegion) {}
  
  public int getMinY() {
    return 0;
  }
  
  public int getGenDepth() {
    return 384;
  }
  
  public int getSeaLevel() {
    return 63;
  }
}
