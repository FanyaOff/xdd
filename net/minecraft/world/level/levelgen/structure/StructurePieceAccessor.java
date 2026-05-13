package net.minecraft.world.level.levelgen.structure;

public interface StructurePieceAccessor {
  void addPiece(StructurePiece paramStructurePiece);
  
  StructurePiece findCollisionPiece(BoundingBox paramBoundingBox);
}
