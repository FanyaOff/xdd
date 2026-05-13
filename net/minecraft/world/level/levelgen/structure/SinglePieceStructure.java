package net.minecraft.world.level.levelgen.structure;

import java.util.Optional;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

public abstract class SinglePieceStructure extends Structure {
  private final PieceConstructor constructor;
  
  private final int width;
  
  private final int depth;
  
  protected SinglePieceStructure(PieceConstructor constructor, int width, int depth, Structure.StructureSettings settings) {
    super(settings);
    this.constructor = constructor;
    this.width = width;
    this.depth = depth;
  }
  
  public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
    if (getLowestY(context, this.width, this.depth) < context.chunkGenerator().getSeaLevel())
      return Optional.empty(); 
    return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG, builder -> generatePieces(builder, context));
  }
  
  private void generatePieces(StructurePiecesBuilder builder, Structure.GenerationContext context) {
    ChunkPos chunkPos = context.chunkPos();
    builder.addPiece(this.constructor.construct(context.random(), chunkPos.getMinBlockX(), chunkPos.getMinBlockZ()));
  }
  
  @FunctionalInterface
  protected static interface PieceConstructor {
    StructurePiece construct(WorldgenRandom param1WorldgenRandom, int param1Int1, int param1Int2);
  }
}
