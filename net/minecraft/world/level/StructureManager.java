package net.minecraft.world.level;

import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.chunk.StructureAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

public class StructureManager {
  private final LevelAccessor level;
  
  private final WorldOptions worldOptions;
  
  private final StructureCheck structureCheck;
  
  public StructureManager(LevelAccessor level, WorldOptions worldOptions, StructureCheck structureCheck) {
    this.level = level;
    this.worldOptions = worldOptions;
    this.structureCheck = structureCheck;
  }
  
  public StructureManager forWorldGenRegion(WorldGenRegion region) {
    if (region.getLevel() != this.level)
      throw new IllegalStateException("Using invalid structure manager (source level: " + String.valueOf(region.getLevel()) + ", region: " + String.valueOf(region)); 
    return new StructureManager(region, this.worldOptions, this.structureCheck);
  }
  
  public List<StructureStart> startsForStructure(ChunkPos pos, Predicate<Structure> matcher) {
    Map<Structure, LongSet> allReferences = this.level.getChunk(pos.x(), pos.z(), ChunkStatus.STRUCTURE_REFERENCES).getAllReferences();
    ImmutableList.Builder<StructureStart> result = ImmutableList.builder();
    for (Map.Entry<Structure, LongSet> entry : allReferences.entrySet()) {
      Structure structure = entry.getKey();
      if (matcher.test(structure)) {
        Objects.requireNonNull(result);
        fillStartsForStructure(structure, entry.getValue(), result::add);
      } 
    } 
    return (List<StructureStart>)result.build();
  }
  
  public List<StructureStart> startsForStructure(SectionPos pos, Structure structure) {
    LongSet referencesForStructure = this.level.getChunk(pos.x(), pos.z(), ChunkStatus.STRUCTURE_REFERENCES).getReferencesForStructure(structure);
    ImmutableList.Builder<StructureStart> result = ImmutableList.builder();
    Objects.requireNonNull(result);
    fillStartsForStructure(structure, referencesForStructure, result::add);
    return (List<StructureStart>)result.build();
  }
  
  public void fillStartsForStructure(Structure structure, LongSet referencesForStructure, Consumer<StructureStart> consumer) {
    for (LongIterator<Long> longIterator = referencesForStructure.iterator(); longIterator.hasNext(); ) {
      long key = longIterator.next();
      SectionPos sectionPos = SectionPos.of(ChunkPos.unpack(key), this.level.getMinSectionY());
      StructureStart start = getStartForStructure(sectionPos, structure, this.level.getChunk(sectionPos.x(), sectionPos.z(), ChunkStatus.STRUCTURE_STARTS));
      if (start != null && start.isValid())
        consumer.accept(start); 
    } 
  }
  
  public StructureStart getStartForStructure(SectionPos pos, Structure structure, StructureAccess chunk) {
    return chunk.getStartForStructure(structure);
  }
  
  public void setStartForStructure(SectionPos pos, Structure structure, StructureStart start, StructureAccess chunk) {
    chunk.setStartForStructure(structure, start);
  }
  
  public void addReferenceForStructure(SectionPos pos, Structure structure, long reference, StructureAccess chunk) {
    chunk.addReferenceForStructure(structure, reference);
  }
  
  public boolean shouldGenerateStructures() {
    return this.worldOptions.generateStructures();
  }
  
  public StructureStart getStructureAt(BlockPos blockPos, Structure structure) {
    for (StructureStart structureStart : startsForStructure(SectionPos.of(blockPos), structure)) {
      if (structureStart.getBoundingBox().isInside(blockPos))
        return structureStart; 
    } 
    return StructureStart.INVALID_START;
  }
  
  public StructureStart getStructureWithPieceAt(BlockPos blockPos, TagKey<Structure> structureTag) {
    return getStructureWithPieceAt(blockPos, structure -> structure.is(structureTag));
  }
  
  public StructureStart getStructureWithPieceAt(BlockPos blockPos, HolderSet<Structure> structures) {
    Objects.requireNonNull(structures);
    return getStructureWithPieceAt(blockPos, structures::contains);
  }
  
  public StructureStart getStructureWithPieceAt(BlockPos blockPos, Predicate<Holder<Structure>> predicate) {
    Registry<Structure> structures = registryAccess().lookupOrThrow(Registries.STRUCTURE);
    for (StructureStart structureStart : startsForStructure(ChunkPos.containing(blockPos), s -> {
          Objects.requireNonNull(predicate);
          return structures.get(structures.getId(s)).map(predicate::test).orElse(Boolean.valueOf(false));
        })) {
      if (structureHasPieceAt(blockPos, structureStart))
        return structureStart; 
    } 
    return StructureStart.INVALID_START;
  }
  
  public StructureStart getStructureWithPieceAt(BlockPos blockPos, Structure structure) {
    for (StructureStart structureStart : startsForStructure(SectionPos.of(blockPos), structure)) {
      if (structureHasPieceAt(blockPos, structureStart))
        return structureStart; 
    } 
    return StructureStart.INVALID_START;
  }
  
  public boolean structureHasPieceAt(BlockPos blockPos, StructureStart structureStart) {
    for (StructurePiece piece : structureStart.getPieces()) {
      if (piece.getBoundingBox().isInside(blockPos))
        return true; 
    } 
    return false;
  }
  
  public boolean hasAnyStructureAt(BlockPos pos) {
    SectionPos sectionPos = SectionPos.of(pos);
    return this.level.getChunk(sectionPos.x(), sectionPos.z(), ChunkStatus.STRUCTURE_REFERENCES).hasAnyStructureReferences();
  }
  
  public Map<Structure, LongSet> getAllStructuresAt(BlockPos pos) {
    SectionPos sectionPos = SectionPos.of(pos);
    return this.level.getChunk(sectionPos.x(), sectionPos.z(), ChunkStatus.STRUCTURE_REFERENCES).getAllReferences();
  }
  
  public StructureCheckResult checkStructurePresence(ChunkPos pos, Structure structure, StructurePlacement placement, boolean createReference) {
    return this.structureCheck.checkStart(pos, structure, placement, createReference);
  }
  
  public void addReference(StructureStart start) {
    start.addReference();
    this.structureCheck.incrementReference(start.getChunkPos(), start.getStructure());
  }
  
  public RegistryAccess registryAccess() {
    return this.level.registryAccess();
  }
}
