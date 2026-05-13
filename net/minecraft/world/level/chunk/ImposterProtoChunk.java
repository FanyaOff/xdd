package net.minecraft.world.level.chunk;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blending.BlendingData;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.lighting.ChunkSkyLightSources;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.TickContainerAccess;

public class ImposterProtoChunk extends ProtoChunk {
  private final LevelChunk wrapped;
  
  private final boolean allowWrites;
  
  public ImposterProtoChunk(LevelChunk wrapped, boolean allowWrites) {
    super(wrapped.getPos(), UpgradeData.EMPTY, wrapped.levelHeightAccessor, wrapped.getLevel().palettedContainerFactory(), wrapped.getBlendingData());
    this.wrapped = wrapped;
    this.allowWrites = allowWrites;
  }
  
  public BlockEntity getBlockEntity(BlockPos pos) {
    return this.wrapped.getBlockEntity(pos);
  }
  
  public BlockState getBlockState(BlockPos pos) {
    return this.wrapped.getBlockState(pos);
  }
  
  public FluidState getFluidState(BlockPos pos) {
    return this.wrapped.getFluidState(pos);
  }
  
  public LevelChunkSection getSection(int sectionIndex) {
    if (this.allowWrites)
      return this.wrapped.getSection(sectionIndex); 
    return super.getSection(sectionIndex);
  }
  
  public BlockState setBlockState(BlockPos pos, BlockState state, int flags) {
    if (this.allowWrites)
      return this.wrapped.setBlockState(pos, state, flags); 
    return null;
  }
  
  public void setBlockEntity(BlockEntity blockEntity) {
    if (this.allowWrites)
      this.wrapped.setBlockEntity(blockEntity); 
  }
  
  public void addEntity(Entity entity) {
    if (this.allowWrites)
      this.wrapped.addEntity(entity); 
  }
  
  public void setPersistedStatus(ChunkStatus status) {
    if (this.allowWrites)
      super.setPersistedStatus(status); 
  }
  
  public LevelChunkSection[] getSections() {
    return this.wrapped.getSections();
  }
  
  public void setHeightmap(Heightmap.Types key, long[] data) {}
  
  private Heightmap.Types fixType(Heightmap.Types type) {
    if (type == Heightmap.Types.WORLD_SURFACE_WG)
      return Heightmap.Types.WORLD_SURFACE; 
    if (type == Heightmap.Types.OCEAN_FLOOR_WG)
      return Heightmap.Types.OCEAN_FLOOR; 
    return type;
  }
  
  public Heightmap getOrCreateHeightmapUnprimed(Heightmap.Types type) {
    return this.wrapped.getOrCreateHeightmapUnprimed(type);
  }
  
  public int getHeight(Heightmap.Types type, int x, int z) {
    return this.wrapped.getHeight(fixType(type), x, z);
  }
  
  public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
    return this.wrapped.getNoiseBiome(quartX, quartY, quartZ);
  }
  
  public ChunkPos getPos() {
    return this.wrapped.getPos();
  }
  
  public StructureStart getStartForStructure(Structure structure) {
    return this.wrapped.getStartForStructure(structure);
  }
  
  public void setStartForStructure(Structure structure, StructureStart structureStart) {}
  
  public Map<Structure, StructureStart> getAllStarts() {
    return this.wrapped.getAllStarts();
  }
  
  public void setAllStarts(Map<Structure, StructureStart> starts) {}
  
  public LongSet getReferencesForStructure(Structure structure) {
    return this.wrapped.getReferencesForStructure(structure);
  }
  
  public void addReferenceForStructure(Structure structure, long reference) {}
  
  public Map<Structure, LongSet> getAllReferences() {
    return this.wrapped.getAllReferences();
  }
  
  public void setAllReferences(Map<Structure, LongSet> data) {}
  
  public void markUnsaved() {
    this.wrapped.markUnsaved();
  }
  
  public boolean canBeSerialized() {
    return false;
  }
  
  public boolean tryMarkSaved() {
    return false;
  }
  
  public boolean isUnsaved() {
    return false;
  }
  
  public ChunkStatus getPersistedStatus() {
    return this.wrapped.getPersistedStatus();
  }
  
  public void removeBlockEntity(BlockPos pos) {}
  
  public void markPosForPostProcessing(BlockPos blockPos) {}
  
  public void setBlockEntityNbt(CompoundTag entityTag) {}
  
  public CompoundTag getBlockEntityNbt(BlockPos blockPos) {
    return this.wrapped.getBlockEntityNbt(blockPos);
  }
  
  public CompoundTag getBlockEntityNbtForSaving(BlockPos blockPos, HolderLookup.Provider registryAccess) {
    return this.wrapped.getBlockEntityNbtForSaving(blockPos, registryAccess);
  }
  
  public void findBlocks(Predicate<BlockState> predicate, BiConsumer<BlockPos, BlockState> consumer) {
    this.wrapped.findBlocks(predicate, consumer);
  }
  
  public TickContainerAccess<Block> getBlockTicks() {
    if (this.allowWrites)
      return this.wrapped.getBlockTicks(); 
    return BlackholeTickAccess.emptyContainer();
  }
  
  public TickContainerAccess<Fluid> getFluidTicks() {
    if (this.allowWrites)
      return this.wrapped.getFluidTicks(); 
    return BlackholeTickAccess.emptyContainer();
  }
  
  public ChunkAccess.PackedTicks getTicksForSerialization(long currentTick) {
    return this.wrapped.getTicksForSerialization(currentTick);
  }
  
  public BlendingData getBlendingData() {
    return this.wrapped.getBlendingData();
  }
  
  public CarvingMask getCarvingMask() {
    if (this.allowWrites)
      return super.getCarvingMask(); 
    throw (UnsupportedOperationException)Util.pauseInIde(new UnsupportedOperationException("Meaningless in this context"));
  }
  
  public CarvingMask getOrCreateCarvingMask() {
    if (this.allowWrites)
      return super.getOrCreateCarvingMask(); 
    throw (UnsupportedOperationException)Util.pauseInIde(new UnsupportedOperationException("Meaningless in this context"));
  }
  
  public LevelChunk getWrapped() {
    return this.wrapped;
  }
  
  public boolean isLightCorrect() {
    return this.wrapped.isLightCorrect();
  }
  
  public void setLightCorrect(boolean isLightCorrect) {
    this.wrapped.setLightCorrect(isLightCorrect);
  }
  
  public void fillBiomesFromNoise(BiomeResolver biomeResolver, Climate.Sampler sampler) {
    if (this.allowWrites)
      this.wrapped.fillBiomesFromNoise(biomeResolver, sampler); 
  }
  
  public void initializeLightSources() {
    this.wrapped.initializeLightSources();
  }
  
  public ChunkSkyLightSources getSkyLightSources() {
    return this.wrapped.getSkyLightSources();
  }
}
