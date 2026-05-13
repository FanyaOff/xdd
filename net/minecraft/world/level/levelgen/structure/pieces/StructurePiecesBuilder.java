package net.minecraft.world.level.levelgen.structure.pieces;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;

public class StructurePiecesBuilder implements StructurePieceAccessor {
  private final List<StructurePiece> pieces = Lists.newArrayList();
  
  public void addPiece(StructurePiece piece) {
    this.pieces.add(piece);
  }
  
  public StructurePiece findCollisionPiece(BoundingBox box) {
    return StructurePiece.findCollisionPiece(this.pieces, box);
  }
  
  @Deprecated
  public void offsetPiecesVertically(int dy) {
    for (StructurePiece piece : this.pieces)
      piece.move(0, dy, 0); 
  }
  
  @Deprecated
  public int moveBelowSeaLevel(int seaLevel, int minY, RandomSource random, int offset) {
    int maxY = seaLevel - offset;
    BoundingBox boundingBox = getBoundingBox();
    int y1Pos = boundingBox.getYSpan() + minY + 1;
    if (y1Pos < maxY)
      y1Pos += random.nextInt(maxY - y1Pos); 
    int dy = y1Pos - boundingBox.maxY();
    offsetPiecesVertically(dy);
    return dy;
  }
  
  public void moveInsideHeights(RandomSource random, int lowestAllowed, int highestAllowed) {
    int y0Pos;
    BoundingBox boundingBox = getBoundingBox();
    int heightSpan = highestAllowed - lowestAllowed + 1 - boundingBox.getYSpan();
    if (heightSpan > 1) {
      y0Pos = lowestAllowed + random.nextInt(heightSpan);
    } else {
      y0Pos = lowestAllowed;
    } 
    int dy = y0Pos - boundingBox.minY();
    offsetPiecesVertically(dy);
  }
  
  public PiecesContainer build() {
    return new PiecesContainer(this.pieces);
  }
  
  public void clear() {
    this.pieces.clear();
  }
  
  public boolean isEmpty() {
    return this.pieces.isEmpty();
  }
  
  public BoundingBox getBoundingBox() {
    return StructurePiece.createBoundingBox(this.pieces.stream());
  }
}
