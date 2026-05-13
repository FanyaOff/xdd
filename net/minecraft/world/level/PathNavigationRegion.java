package net.minecraft.world.level;

import com.google.common.base.Suppliers;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PathNavigationRegion implements CollisionGetter {
  protected final int centerX;
  
  protected final int centerZ;
  
  protected final ChunkAccess[][] chunks;
  
  protected boolean allEmpty;
  
  protected final Level level;
  
  private final Supplier<Holder<Biome>> plains;
  
  public PathNavigationRegion(Level level, BlockPos start, BlockPos end) {
    this.level = level;
    this.plains = (Supplier<Holder<Biome>>)Suppliers.memoize(() -> level.registryAccess().<Biome>lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
    this.centerX = SectionPos.blockToSectionCoord(start.getX());
    this.centerZ = SectionPos.blockToSectionCoord(start.getZ());
    int xc2 = SectionPos.blockToSectionCoord(end.getX());
    int zc2 = SectionPos.blockToSectionCoord(end.getZ());
    this.chunks = new ChunkAccess[xc2 - this.centerX + 1][zc2 - this.centerZ + 1];
    ChunkSource chunkSource = level.getChunkSource();
    this.allEmpty = true;
    for (int i = this.centerX; i <= xc2; i++) {
      for (int zc = this.centerZ; zc <= zc2; zc++)
        this.chunks[i - this.centerX][zc - this.centerZ] = chunkSource.getChunkNow(i, zc); 
    } 
    for (int xc = SectionPos.blockToSectionCoord(start.getX()); xc <= SectionPos.blockToSectionCoord(end.getX()); xc++) {
      for (int zc = SectionPos.blockToSectionCoord(start.getZ()); zc <= SectionPos.blockToSectionCoord(end.getZ()); zc++) {
        ChunkAccess chunk = this.chunks[xc - this.centerX][zc - this.centerZ];
        if (chunk != null && 
          !chunk.isYSpaceEmpty(start.getY(), end.getY())) {
          this.allEmpty = false;
          return;
        } 
      } 
    } 
  }
  
  private ChunkAccess getChunk(BlockPos pos) {
    return getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
  }
  
  private ChunkAccess getChunk(int chunkX, int chunkZ) {
    int xc = chunkX - this.centerX;
    int zc = chunkZ - this.centerZ;
    if (xc < 0 || xc >= this.chunks.length || zc < 0 || zc >= (this.chunks[xc]).length)
      return new EmptyLevelChunk(this.level, new ChunkPos(chunkX, chunkZ), this.plains.get()); 
    ChunkAccess chunk = this.chunks[xc][zc];
    return (chunk != null) ? chunk : new EmptyLevelChunk(this.level, new ChunkPos(chunkX, chunkZ), this.plains.get());
  }
  
  public WorldBorder getWorldBorder() {
    return this.level.getWorldBorder();
  }
  
  public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
    return getChunk(chunkX, chunkZ);
  }
  
  public List<VoxelShape> getEntityCollisions(Entity source, AABB testArea) {
    return List.of();
  }
  
  public BlockEntity getBlockEntity(BlockPos pos) {
    ChunkAccess chunk = getChunk(pos);
    return chunk.getBlockEntity(pos);
  }
  
  public BlockState getBlockState(BlockPos pos) {
    if (isOutsideBuildHeight(pos))
      return Blocks.AIR.defaultBlockState(); 
    ChunkAccess chunk = getChunk(pos);
    return chunk.getBlockState(pos);
  }
  
  public FluidState getFluidState(BlockPos pos) {
    if (isOutsideBuildHeight(pos))
      return Fluids.EMPTY.defaultFluidState(); 
    ChunkAccess chunk = getChunk(pos);
    return chunk.getFluidState(pos);
  }
  
  public int getMinY() {
    return this.level.getMinY();
  }
  
  public int getHeight() {
    return this.level.getHeight();
  }
}
