package net.minecraft.world.level.levelgen.structure.structures;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class StrongholdPieces {
  private static final int SMALL_DOOR_WIDTH = 3;
  
  private static final int SMALL_DOOR_HEIGHT = 3;
  
  private static final int MAX_DEPTH = 50;
  
  private static final int LOWEST_Y_POSITION = 10;
  
  private static final boolean CHECK_AIR = true;
  
  public static final int MAGIC_START_Y = 64;
  
  private static class PieceWeight {
    public final Class<? extends StrongholdPieces.StrongholdPiece> pieceClass;
    
    public final int weight;
    
    public int placeCount;
    
    public final int maxPlaceCount;
    
    public PieceWeight(Class<? extends StrongholdPieces.StrongholdPiece> pieceClass, int weight, int maxPlaceCount) {
      this.pieceClass = pieceClass;
      this.weight = weight;
      this.maxPlaceCount = maxPlaceCount;
    }
    
    public boolean doPlace(int depth) {
      return (this.maxPlaceCount == 0 || this.placeCount < this.maxPlaceCount);
    }
    
    public boolean isValid() {
      return (this.maxPlaceCount == 0 || this.placeCount < this.maxPlaceCount);
    }
  }
  
  private static final PieceWeight[] STRONGHOLD_PIECE_WEIGHTS = new PieceWeight[] { 
      new PieceWeight(Straight.class, 40, 0), new PieceWeight(PrisonHall.class, 5, 5), new PieceWeight(LeftTurn.class, 20, 0), new PieceWeight(RightTurn.class, 20, 0), new PieceWeight(RoomCrossing.class, 10, 6), new PieceWeight(StraightStairsDown.class, 5, 5), new PieceWeight(StairsDown.class, 5, 5), new PieceWeight(FiveCrossing.class, 5, 4), new PieceWeight(ChestCorridor.class, 5, 4), new PieceWeight(Library.class, 10, 2) {
        public boolean doPlace(int depth) {
          return (super.doPlace(depth) && depth > 4);
        }
      }, 
      new PieceWeight(PortalRoom.class, 20, 1) {
        public boolean doPlace(int depth) {
          return (super.doPlace(depth) && depth > 5);
        }
      } };
  
  private static List<PieceWeight> currentPieces;
  
  private static Class<? extends StrongholdPiece> imposedPiece;
  
  private static int totalWeight;
  
  public static void resetPieces() {
    currentPieces = Lists.newArrayList();
    for (PieceWeight piece : STRONGHOLD_PIECE_WEIGHTS) {
      piece.placeCount = 0;
      currentPieces.add(piece);
    } 
    imposedPiece = null;
  }
  
  private static boolean updatePieceWeight() {
    boolean hasAnyPieces = false;
    totalWeight = 0;
    for (PieceWeight piece : currentPieces) {
      if (piece.maxPlaceCount > 0 && piece.placeCount < piece.maxPlaceCount)
        hasAnyPieces = true; 
      totalWeight += piece.weight;
    } 
    return hasAnyPieces;
  }
  
  private static StrongholdPiece findAndCreatePieceFactory(Class<? extends StrongholdPiece> pieceClass, StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int depth) {
    StrongholdPiece strongholdPiece = null;
    if (pieceClass == Straight.class) {
      strongholdPiece = Straight.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == PrisonHall.class) {
      strongholdPiece = PrisonHall.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == LeftTurn.class) {
      strongholdPiece = LeftTurn.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == RightTurn.class) {
      strongholdPiece = RightTurn.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == RoomCrossing.class) {
      strongholdPiece = RoomCrossing.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == StraightStairsDown.class) {
      strongholdPiece = StraightStairsDown.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == StairsDown.class) {
      strongholdPiece = StairsDown.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == FiveCrossing.class) {
      strongholdPiece = FiveCrossing.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == ChestCorridor.class) {
      strongholdPiece = ChestCorridor.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == Library.class) {
      strongholdPiece = Library.createPiece(structurePieceAccessor, random, footX, footY, footZ, direction, depth);
    } else if (pieceClass == PortalRoom.class) {
      strongholdPiece = PortalRoom.createPiece(structurePieceAccessor, footX, footY, footZ, direction, depth);
    } 
    return strongholdPiece;
  }
  
  private static StrongholdPiece generatePieceFromSmallDoor(StartPiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int depth) {
    if (!updatePieceWeight())
      return null; 
    if (imposedPiece != null) {
      StrongholdPiece strongholdPiece = findAndCreatePieceFactory(imposedPiece, structurePieceAccessor, random, footX, footY, footZ, direction, depth);
      imposedPiece = null;
      if (strongholdPiece != null)
        return strongholdPiece; 
    } 
    int numAttempts = 0;
    while (numAttempts < 5) {
      numAttempts++;
      int weightSelection = random.nextInt(totalWeight);
      for (PieceWeight piece : currentPieces) {
        weightSelection -= piece.weight;
        if (weightSelection < 0) {
          if (!piece.doPlace(depth) || piece == startPiece.previousPiece)
            break; 
          StrongholdPiece strongholdPiece = findAndCreatePieceFactory(piece.pieceClass, structurePieceAccessor, random, footX, footY, footZ, direction, depth);
          if (strongholdPiece != null) {
            piece.placeCount++;
            startPiece.previousPiece = piece;
            if (!piece.isValid())
              currentPieces.remove(piece); 
            return strongholdPiece;
          } 
        } 
      } 
    } 
    BoundingBox box = FillerCorridor.findPieceBox(structurePieceAccessor, random, footX, footY, footZ, direction);
    if (box != null && box.minY() > 1)
      return new FillerCorridor(depth, box, direction); 
    return null;
  }
  
  private static StructurePiece generateAndAddPiece(StartPiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int depth) {
    if (depth > 50)
      return null; 
    if (Math.abs(footX - startPiece.getBoundingBox().minX()) > 112 || Math.abs(footZ - startPiece.getBoundingBox().minZ()) > 112)
      return null; 
    StructurePiece newPiece = generatePieceFromSmallDoor(startPiece, structurePieceAccessor, random, footX, footY, footZ, direction, depth + 1);
    if (newPiece != null) {
      structurePieceAccessor.addPiece(newPiece);
      startPiece.pendingChildren.add(newPiece);
    } 
    return newPiece;
  }
  
  private static abstract class StrongholdPiece extends StructurePiece {
    protected SmallDoorType entryDoor = SmallDoorType.OPENING;
    
    protected StrongholdPiece(StructurePieceType type, int genDepth, BoundingBox boundingBox) {
      super(type, genDepth, boundingBox);
    }
    
    public StrongholdPiece(StructurePieceType type, CompoundTag tag) {
      super(type, tag);
      this.entryDoor = tag.<SmallDoorType>read("EntryDoor", SmallDoorType.LEGACY_CODEC).orElseThrow();
    }
    
    protected enum SmallDoorType {
      OPENING, WOOD_DOOR, GRATES, IRON_DOOR;
      
      @Deprecated
      public static final Codec<SmallDoorType> LEGACY_CODEC = ExtraCodecs.legacyEnum(SmallDoorType::valueOf);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      tag.store("EntryDoor", SmallDoorType.LEGACY_CODEC, this.entryDoor);
    }
    
    protected void generateSmallDoor(WorldGenLevel level, RandomSource random, BoundingBox chunkBB, SmallDoorType doorType, int footX, int footY, int footZ) {
      switch (doorType.ordinal()) {
        case 0:
          generateBox(level, chunkBB, footX, footY, footZ, footX + 3 - 1, footY + 3 - 1, footZ, CAVE_AIR, CAVE_AIR, false);
          break;
        case 1:
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX, footY, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 1, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 2, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 2, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 2, footY, footZ, chunkBB);
          placeBlock(level, Blocks.OAK_DOOR.defaultBlockState(), footX + 1, footY, footZ, chunkBB);
          placeBlock(level, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), footX + 1, footY + 1, footZ, chunkBB);
          break;
        case 2:
          placeBlock(level, Blocks.CAVE_AIR.defaultBlockState(), footX + 1, footY, footZ, chunkBB);
          placeBlock(level, Blocks.CAVE_AIR.defaultBlockState(), footX + 1, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WEST, Boolean.valueOf(true)), footX, footY, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WEST, Boolean.valueOf(true)), footX, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, Boolean.valueOf(true)).setValue(IronBarsBlock.WEST, Boolean.valueOf(true)), footX, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, Boolean.valueOf(true)).setValue(IronBarsBlock.WEST, Boolean.valueOf(true)), footX + 1, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, Boolean.valueOf(true)).setValue(IronBarsBlock.WEST, Boolean.valueOf(true)), footX + 2, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, Boolean.valueOf(true)), footX + 2, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, Boolean.valueOf(true)), footX + 2, footY, footZ, chunkBB);
          break;
        case 3:
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX, footY, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 1, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 2, footY + 2, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 2, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), footX + 2, footY, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_DOOR.defaultBlockState(), footX + 1, footY, footZ, chunkBB);
          placeBlock(level, Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), footX + 1, footY + 1, footZ, chunkBB);
          placeBlock(level, Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACING, Direction.NORTH), footX + 2, footY + 1, footZ + 1, chunkBB);
          placeBlock(level, Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACING, Direction.SOUTH), footX + 2, footY + 1, footZ - 1, chunkBB);
          break;
      } 
    }
    
    protected SmallDoorType randomSmallDoor(RandomSource random) {
      int selection = random.nextInt(5);
      switch (selection) {
        default:
          return SmallDoorType.OPENING;
        case 2:
          return SmallDoorType.WOOD_DOOR;
        case 3:
          return SmallDoorType.GRATES;
        case 4:
          break;
      } 
      return SmallDoorType.IRON_DOOR;
    }
    
    protected StructurePiece generateSmallDoorChildForward(StrongholdPieces.StartPiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random, int xOff, int yOff) {
      Direction orientation = getOrientation();
      if (orientation != null)
        switch (orientation) {
          case NORTH:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() + xOff, this.boundingBox.minY() + yOff, this.boundingBox.minZ() - 1, orientation, getGenDepth());
          case SOUTH:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() + xOff, this.boundingBox.minY() + yOff, this.boundingBox.maxZ() + 1, orientation, getGenDepth());
          case WEST:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() - 1, this.boundingBox.minY() + yOff, this.boundingBox.minZ() + xOff, orientation, getGenDepth());
          case EAST:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.maxX() + 1, this.boundingBox.minY() + yOff, this.boundingBox.minZ() + xOff, orientation, getGenDepth());
        }  
      return null;
    }
    
    protected StructurePiece generateSmallDoorChildLeft(StrongholdPieces.StartPiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random, int yOff, int zOff) {
      Direction orientation = getOrientation();
      if (orientation != null)
        switch (orientation) {
          case NORTH:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() - 1, this.boundingBox.minY() + yOff, this.boundingBox.minZ() + zOff, Direction.WEST, getGenDepth());
          case SOUTH:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() - 1, this.boundingBox.minY() + yOff, this.boundingBox.minZ() + zOff, Direction.WEST, getGenDepth());
          case WEST:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() + zOff, this.boundingBox.minY() + yOff, this.boundingBox.minZ() - 1, Direction.NORTH, getGenDepth());
          case EAST:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() + zOff, this.boundingBox.minY() + yOff, this.boundingBox.minZ() - 1, Direction.NORTH, getGenDepth());
        }  
      return null;
    }
    
    protected StructurePiece generateSmallDoorChildRight(StrongholdPieces.StartPiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random, int yOff, int zOff) {
      Direction orientation = getOrientation();
      if (orientation != null)
        switch (orientation) {
          case NORTH:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.maxX() + 1, this.boundingBox.minY() + yOff, this.boundingBox.minZ() + zOff, Direction.EAST, getGenDepth());
          case SOUTH:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.maxX() + 1, this.boundingBox.minY() + yOff, this.boundingBox.minZ() + zOff, Direction.EAST, getGenDepth());
          case WEST:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() + zOff, this.boundingBox.minY() + yOff, this.boundingBox.maxZ() + 1, Direction.SOUTH, getGenDepth());
          case EAST:
            return StrongholdPieces.generateAndAddPiece(startPiece, structurePieceAccessor, random, this.boundingBox.minX() + zOff, this.boundingBox.minY() + yOff, this.boundingBox.maxZ() + 1, Direction.SOUTH, getGenDepth());
        }  
      return null;
    }
    
    protected static boolean isOkBox(BoundingBox box) {
      return (box.minY() > 10);
    }
  }
  
  protected enum SmallDoorType {
    OPENING, WOOD_DOOR, GRATES, IRON_DOOR;
    
    @Deprecated
    public static final Codec<SmallDoorType> LEGACY_CODEC = ExtraCodecs.legacyEnum(SmallDoorType::valueOf);
  }
  
  public static class FillerCorridor extends StrongholdPiece {
    private final int steps;
    
    public FillerCorridor(int genDepth, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_FILLER_CORRIDOR, genDepth, boundingBox);
      setOrientation(direction);
      this.steps = (direction == Direction.NORTH || direction == Direction.SOUTH) ? boundingBox.getZSpan() : boundingBox.getXSpan();
    }
    
    public FillerCorridor(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_FILLER_CORRIDOR, tag);
      this.steps = tag.getIntOr("Steps", 0);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putInt("Steps", this.steps);
    }
    
    public static BoundingBox findPieceBox(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction) {
      int maxLength = 3;
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, 4, direction);
      StructurePiece collisionPiece = structurePieceAccessor.findCollisionPiece(box);
      if (collisionPiece == null)
        return null; 
      if (collisionPiece.getBoundingBox().minY() == box.minY())
        for (int depth = 2; depth >= 1; depth--) {
          box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, depth, direction);
          if (!collisionPiece.getBoundingBox().intersects(box))
            return BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, depth + 1, direction); 
        }  
      return null;
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      for (int i = 0; i < this.steps; i++) {
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 0, 0, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 0, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 2, 0, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 0, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 4, 0, i, chunkBB);
        for (int y = 1; y <= 3; y++) {
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 0, y, i, chunkBB);
          placeBlock(level, Blocks.CAVE_AIR.defaultBlockState(), 1, y, i, chunkBB);
          placeBlock(level, Blocks.CAVE_AIR.defaultBlockState(), 2, y, i, chunkBB);
          placeBlock(level, Blocks.CAVE_AIR.defaultBlockState(), 3, y, i, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 4, y, i, chunkBB);
        } 
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 0, 4, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 4, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 2, 4, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 4, i, chunkBB);
        placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 4, 4, i, chunkBB);
      } 
    }
  }
  
  public static class StairsDown extends StrongholdPiece {
    private static final int WIDTH = 5;
    
    private static final int HEIGHT = 11;
    
    private static final int DEPTH = 5;
    
    private final boolean isSource;
    
    public StairsDown(StructurePieceType type, int genDepth, int west, int north, Direction direction) {
      super(type, genDepth, makeBoundingBox(west, 64, north, direction, 5, 11, 5));
      this.isSource = true;
      setOrientation(direction);
      this.entryDoor = StrongholdPieces.StrongholdPiece.SmallDoorType.OPENING;
    }
    
    public StairsDown(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_STAIRS_DOWN, genDepth, boundingBox);
      this.isSource = false;
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
    }
    
    public StairsDown(StructurePieceType type, CompoundTag tag) {
      super(type, tag);
      this.isSource = tag.getBooleanOr("Source", false);
    }
    
    public StairsDown(CompoundTag tag) {
      this(StructurePieceType.STRONGHOLD_STAIRS_DOWN, tag);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putBoolean("Source", this.isSource);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      if (this.isSource)
        StrongholdPieces.imposedPiece = StrongholdPieces.FiveCrossing.class; 
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
    }
    
    public static StairsDown createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -7, 0, 5, 11, 5, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new StairsDown(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 4, 10, 4, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 7, 0);
      generateSmallDoor(level, random, chunkBB, StrongholdPieces.StrongholdPiece.SmallDoorType.OPENING, 1, 1, 4);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 2, 6, 1, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 5, 1, chunkBB);
      placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 1, 6, 1, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 5, 2, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 4, 3, chunkBB);
      placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 1, 5, 3, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 2, 4, 3, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 3, 3, chunkBB);
      placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 3, 4, 3, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 3, 2, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 2, 1, chunkBB);
      placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 3, 3, 1, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 2, 2, 1, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 1, 1, chunkBB);
      placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 1, 2, 1, chunkBB);
      placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 1, 2, chunkBB);
      placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 1, 1, 3, chunkBB);
    }
  }
  
  public static class StartPiece extends StairsDown {
    public StrongholdPieces.PieceWeight previousPiece;
    
    public StrongholdPieces.PortalRoom portalRoomPiece;
    
    public final List<StructurePiece> pendingChildren = Lists.newArrayList();
    
    public StartPiece(RandomSource random, int west, int north) {
      super(StructurePieceType.STRONGHOLD_START, 0, west, north, getRandomHorizontalDirection(random));
    }
    
    public StartPiece(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_START, tag);
    }
    
    public BlockPos getLocatorPosition() {
      if (this.portalRoomPiece != null)
        return this.portalRoomPiece.getLocatorPosition(); 
      return super.getLocatorPosition();
    }
  }
  
  public static class Straight extends StrongholdPiece {
    private static final int WIDTH = 5;
    
    private static final int HEIGHT = 5;
    
    private static final int DEPTH = 7;
    
    private final boolean leftChild;
    
    private final boolean rightChild;
    
    public Straight(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_STRAIGHT, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
      this.leftChild = (random.nextInt(2) == 0);
      this.rightChild = (random.nextInt(2) == 0);
    }
    
    public Straight(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_STRAIGHT, tag);
      this.leftChild = tag.getBooleanOr("Left", false);
      this.rightChild = tag.getBooleanOr("Right", false);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putBoolean("Left", this.leftChild);
      tag.putBoolean("Right", this.rightChild);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
      if (this.leftChild)
        generateSmallDoorChildLeft((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 2); 
      if (this.rightChild)
        generateSmallDoorChildRight((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 2); 
    }
    
    public static Straight createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, 7, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new Straight(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 4, 4, 6, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 1, 0);
      generateSmallDoor(level, random, chunkBB, StrongholdPieces.StrongholdPiece.SmallDoorType.OPENING, 1, 1, 6);
      BlockState eastTorch = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST);
      BlockState westTorch = Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST);
      maybeGenerateBlock(level, chunkBB, random, 0.1F, 1, 2, 1, eastTorch);
      maybeGenerateBlock(level, chunkBB, random, 0.1F, 3, 2, 1, westTorch);
      maybeGenerateBlock(level, chunkBB, random, 0.1F, 1, 2, 5, eastTorch);
      maybeGenerateBlock(level, chunkBB, random, 0.1F, 3, 2, 5, westTorch);
      if (this.leftChild)
        generateBox(level, chunkBB, 0, 1, 2, 0, 3, 4, CAVE_AIR, CAVE_AIR, false); 
      if (this.rightChild)
        generateBox(level, chunkBB, 4, 1, 2, 4, 3, 4, CAVE_AIR, CAVE_AIR, false); 
    }
  }
  
  public static class ChestCorridor extends StrongholdPiece {
    private static final int WIDTH = 5;
    
    private static final int HEIGHT = 5;
    
    private static final int DEPTH = 7;
    
    private boolean hasPlacedChest;
    
    public ChestCorridor(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_CHEST_CORRIDOR, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
    }
    
    public ChestCorridor(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_CHEST_CORRIDOR, tag);
      this.hasPlacedChest = tag.getBooleanOr("Chest", false);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putBoolean("Chest", this.hasPlacedChest);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
    }
    
    public static ChestCorridor createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, 7, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new ChestCorridor(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 4, 4, 6, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 1, 0);
      generateSmallDoor(level, random, chunkBB, StrongholdPieces.StrongholdPiece.SmallDoorType.OPENING, 1, 1, 6);
      generateBox(level, chunkBB, 3, 1, 2, 3, 1, 4, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(), false);
      placeBlock(level, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 3, 1, 1, chunkBB);
      placeBlock(level, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 3, 1, 5, chunkBB);
      placeBlock(level, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 3, 2, 2, chunkBB);
      placeBlock(level, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 3, 2, 4, chunkBB);
      for (int z = 2; z <= 4; z++)
        placeBlock(level, Blocks.STONE_BRICK_SLAB.defaultBlockState(), 2, 1, z, chunkBB); 
      if (!this.hasPlacedChest && 
        chunkBB.isInside(getWorldPos(3, 2, 3))) {
        this.hasPlacedChest = true;
        createChest(level, chunkBB, random, 3, 2, 3, BuiltInLootTables.STRONGHOLD_CORRIDOR);
      } 
    }
  }
  
  public static class StraightStairsDown extends StrongholdPiece {
    private static final int WIDTH = 5;
    
    private static final int HEIGHT = 11;
    
    private static final int DEPTH = 8;
    
    public StraightStairsDown(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_STRAIGHT_STAIRS_DOWN, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
    }
    
    public StraightStairsDown(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_STRAIGHT_STAIRS_DOWN, tag);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
    }
    
    public static StraightStairsDown createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -7, 0, 5, 11, 8, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new StraightStairsDown(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 4, 10, 7, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 7, 0);
      generateSmallDoor(level, random, chunkBB, StrongholdPieces.StrongholdPiece.SmallDoorType.OPENING, 1, 1, 7);
      BlockState stairs = Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
      for (int i = 0; i < 6; i++) {
        placeBlock(level, stairs, 1, 6 - i, 1 + i, chunkBB);
        placeBlock(level, stairs, 2, 6 - i, 1 + i, chunkBB);
        placeBlock(level, stairs, 3, 6 - i, 1 + i, chunkBB);
        if (i < 5) {
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 1, 5 - i, 1 + i, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 2, 5 - i, 1 + i, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 5 - i, 1 + i, chunkBB);
        } 
      } 
    }
  }
  
  public static abstract class Turn extends StrongholdPiece {
    protected static final int WIDTH = 5;
    
    protected static final int HEIGHT = 5;
    
    protected static final int DEPTH = 5;
    
    protected Turn(StructurePieceType type, int genDepth, BoundingBox boundingBox) {
      super(type, genDepth, boundingBox);
    }
    
    public Turn(StructurePieceType type, CompoundTag tag) {
      super(type, tag);
    }
  }
  
  public static class LeftTurn extends Turn {
    public LeftTurn(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_LEFT_TURN, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
    }
    
    public LeftTurn(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_LEFT_TURN, tag);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      Direction orientation = getOrientation();
      if (orientation == Direction.NORTH || orientation == Direction.EAST) {
        generateSmallDoorChildLeft((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
      } else {
        generateSmallDoorChildRight((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
      } 
    }
    
    public static LeftTurn createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, 5, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new LeftTurn(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 4, 4, 4, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 1, 0);
      Direction orientation = getOrientation();
      if (orientation == Direction.NORTH || orientation == Direction.EAST) {
        generateBox(level, chunkBB, 0, 1, 1, 0, 3, 3, CAVE_AIR, CAVE_AIR, false);
      } else {
        generateBox(level, chunkBB, 4, 1, 1, 4, 3, 3, CAVE_AIR, CAVE_AIR, false);
      } 
    }
  }
  
  public static class RightTurn extends Turn {
    public RightTurn(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_RIGHT_TURN, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
    }
    
    public RightTurn(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_RIGHT_TURN, tag);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      Direction orientation = getOrientation();
      if (orientation == Direction.NORTH || orientation == Direction.EAST) {
        generateSmallDoorChildRight((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
      } else {
        generateSmallDoorChildLeft((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
      } 
    }
    
    public static RightTurn createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 5, 5, 5, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new RightTurn(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 4, 4, 4, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 1, 0);
      Direction orientation = getOrientation();
      if (orientation == Direction.NORTH || orientation == Direction.EAST) {
        generateBox(level, chunkBB, 4, 1, 1, 4, 3, 3, CAVE_AIR, CAVE_AIR, false);
      } else {
        generateBox(level, chunkBB, 0, 1, 1, 0, 3, 3, CAVE_AIR, CAVE_AIR, false);
      } 
    }
  }
  
  public static class RoomCrossing extends StrongholdPiece {
    protected static final int WIDTH = 11;
    
    protected static final int HEIGHT = 7;
    
    protected static final int DEPTH = 11;
    
    protected final int type;
    
    public RoomCrossing(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_ROOM_CROSSING, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
      this.type = random.nextInt(5);
    }
    
    public RoomCrossing(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_ROOM_CROSSING, tag);
      this.type = tag.getIntOr("Type", 0);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putInt("Type", this.type);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 4, 1);
      generateSmallDoorChildLeft((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 4);
      generateSmallDoorChildRight((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 4);
    }
    
    public static RoomCrossing createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -4, -1, 0, 11, 7, 11, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new RoomCrossing(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      int i, j, x, y, z;
      BlockState ladder;
      generateBox(level, chunkBB, 0, 0, 0, 10, 6, 10, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 4, 1, 0);
      generateBox(level, chunkBB, 4, 1, 10, 6, 3, 10, CAVE_AIR, CAVE_AIR, false);
      generateBox(level, chunkBB, 0, 1, 4, 0, 3, 6, CAVE_AIR, CAVE_AIR, false);
      generateBox(level, chunkBB, 10, 1, 4, 10, 3, 6, CAVE_AIR, CAVE_AIR, false);
      switch (this.type) {
        case 0:
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 5, 1, 5, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 5, 2, 5, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 5, 3, 5, chunkBB);
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST), 4, 3, 5, chunkBB);
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST), 6, 3, 5, chunkBB);
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.SOUTH), 5, 3, 4, chunkBB);
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH), 5, 3, 6, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 4, 1, 4, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 4, 1, 5, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 4, 1, 6, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 6, 1, 4, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 6, 1, 5, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 6, 1, 6, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 5, 1, 4, chunkBB);
          placeBlock(level, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 5, 1, 6, chunkBB);
          break;
        case 1:
          for (i = 0; i < 5; i++) {
            placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3, 1, 3 + i, chunkBB);
            placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 7, 1, 3 + i, chunkBB);
            placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3 + i, 1, 3, chunkBB);
            placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 3 + i, 1, 7, chunkBB);
          } 
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 5, 1, 5, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 5, 2, 5, chunkBB);
          placeBlock(level, Blocks.STONE_BRICKS.defaultBlockState(), 5, 3, 5, chunkBB);
          placeBlock(level, Blocks.WATER.defaultBlockState(), 5, 4, 5, chunkBB);
          break;
        case 2:
          for (j = 1; j <= 9; j++) {
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 1, 3, j, chunkBB);
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 9, 3, j, chunkBB);
          } 
          for (x = 1; x <= 9; x++) {
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), x, 3, 1, chunkBB);
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), x, 3, 9, chunkBB);
          } 
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 5, 1, 4, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 5, 1, 6, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 5, 3, 4, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 5, 3, 6, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 4, 1, 5, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 6, 1, 5, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 4, 3, 5, chunkBB);
          placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 6, 3, 5, chunkBB);
          for (y = 1; y <= 3; y++) {
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 4, y, 4, chunkBB);
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 6, y, 4, chunkBB);
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 4, y, 6, chunkBB);
            placeBlock(level, Blocks.COBBLESTONE.defaultBlockState(), 6, y, 6, chunkBB);
          } 
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState(), 5, 3, 5, chunkBB);
          for (z = 2; z <= 8; z++) {
            placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 2, 3, z, chunkBB);
            placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 3, 3, z, chunkBB);
            if (z <= 3 || z >= 7) {
              placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 4, 3, z, chunkBB);
              placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 5, 3, z, chunkBB);
              placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 6, 3, z, chunkBB);
            } 
            placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 7, 3, z, chunkBB);
            placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 8, 3, z, chunkBB);
          } 
          ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);
          placeBlock(level, ladder, 9, 1, 3, chunkBB);
          placeBlock(level, ladder, 9, 2, 3, chunkBB);
          placeBlock(level, ladder, 9, 3, 3, chunkBB);
          createChest(level, chunkBB, random, 3, 4, 8, BuiltInLootTables.STRONGHOLD_CROSSING);
          break;
      } 
    }
  }
  
  public static class PrisonHall extends StrongholdPiece {
    protected static final int WIDTH = 9;
    
    protected static final int HEIGHT = 5;
    
    protected static final int DEPTH = 11;
    
    public PrisonHall(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_PRISON_HALL, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
    }
    
    public PrisonHall(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_PRISON_HALL, tag);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 1, 1);
    }
    
    public static PrisonHall createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -1, -1, 0, 9, 5, 11, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new PrisonHall(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 8, 4, 10, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 1, 1, 0);
      generateBox(level, chunkBB, 1, 1, 10, 3, 3, 10, CAVE_AIR, CAVE_AIR, false);
      generateBox(level, chunkBB, 4, 1, 1, 4, 3, 1, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 1, 3, 4, 3, 3, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 1, 7, 4, 3, 7, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 1, 9, 4, 3, 9, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      for (int y = 1; y <= 3; y++) {
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, Boolean.valueOf(true)).setValue(IronBarsBlock.SOUTH, Boolean.valueOf(true)), 4, y, 4, chunkBB);
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, Boolean.valueOf(true)).setValue(IronBarsBlock.SOUTH, Boolean.valueOf(true)).setValue(IronBarsBlock.EAST, Boolean.valueOf(true)), 4, y, 5, chunkBB);
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, Boolean.valueOf(true)).setValue(IronBarsBlock.SOUTH, Boolean.valueOf(true)), 4, y, 6, chunkBB);
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WEST, Boolean.valueOf(true)).setValue(IronBarsBlock.EAST, Boolean.valueOf(true)), 5, y, 5, chunkBB);
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WEST, Boolean.valueOf(true)).setValue(IronBarsBlock.EAST, Boolean.valueOf(true)), 6, y, 5, chunkBB);
        placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WEST, Boolean.valueOf(true)).setValue(IronBarsBlock.EAST, Boolean.valueOf(true)), 7, y, 5, chunkBB);
      } 
      placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, Boolean.valueOf(true)).setValue(IronBarsBlock.SOUTH, Boolean.valueOf(true)), 4, 3, 2, chunkBB);
      placeBlock(level, Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, Boolean.valueOf(true)).setValue(IronBarsBlock.SOUTH, Boolean.valueOf(true)), 4, 3, 8, chunkBB);
      BlockState doorBottom = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
      BlockState doorTop = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
      placeBlock(level, doorBottom, 4, 1, 2, chunkBB);
      placeBlock(level, doorTop, 4, 2, 2, chunkBB);
      placeBlock(level, doorBottom, 4, 1, 8, chunkBB);
      placeBlock(level, doorTop, 4, 2, 8, chunkBB);
    }
  }
  
  public static class Library extends StrongholdPiece {
    protected static final int WIDTH = 14;
    
    protected static final int HEIGHT = 6;
    
    protected static final int TALL_HEIGHT = 11;
    
    protected static final int DEPTH = 15;
    
    private final boolean isTall;
    
    public Library(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_LIBRARY, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
      this.isTall = (boundingBox.getYSpan() > 6);
    }
    
    public Library(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_LIBRARY, tag);
      this.isTall = tag.getBooleanOr("Tall", false);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putBoolean("Tall", this.isTall);
    }
    
    public static Library createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -4, -1, 0, 14, 11, 15, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null) {
        box = BoundingBox.orientBox(footX, footY, footZ, -4, -1, 0, 14, 6, 15, direction);
        if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
          return null; 
      } 
      return new Library(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      int currentHeight = 11;
      if (!this.isTall)
        currentHeight = 6; 
      generateBox(level, chunkBB, 0, 0, 0, 13, currentHeight - 1, 14, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 4, 1, 0);
      generateMaybeBox(level, chunkBB, random, 0.07F, 2, 1, 1, 11, 4, 13, Blocks.COBWEB.defaultBlockState(), Blocks.COBWEB.defaultBlockState(), false, false);
      int bookLeft = 1;
      int bookRight = 12;
      for (int i = 1; i <= 13; i++) {
        if ((i - 1) % 4 == 0) {
          generateBox(level, chunkBB, 1, 1, i, 1, 4, i, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
          generateBox(level, chunkBB, 12, 1, i, 12, 4, i, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST), 2, 3, i, chunkBB);
          placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.WEST), 11, 3, i, chunkBB);
          if (this.isTall) {
            generateBox(level, chunkBB, 1, 6, i, 1, 9, i, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
            generateBox(level, chunkBB, 12, 6, i, 12, 9, i, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
          } 
        } else {
          generateBox(level, chunkBB, 1, 1, i, 1, 4, i, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
          generateBox(level, chunkBB, 12, 1, i, 12, 4, i, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
          if (this.isTall) {
            generateBox(level, chunkBB, 1, 6, i, 1, 9, i, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
            generateBox(level, chunkBB, 12, 6, i, 12, 9, i, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
          } 
        } 
      } 
      for (int d = 3; d < 12; d += 2) {
        generateBox(level, chunkBB, 3, 1, d, 4, 3, d, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
        generateBox(level, chunkBB, 6, 1, d, 7, 3, d, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
        generateBox(level, chunkBB, 9, 1, d, 10, 3, d, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState(), false);
      } 
      if (this.isTall) {
        generateBox(level, chunkBB, 1, 5, 1, 3, 5, 13, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
        generateBox(level, chunkBB, 10, 5, 1, 12, 5, 13, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
        generateBox(level, chunkBB, 4, 5, 1, 9, 5, 2, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
        generateBox(level, chunkBB, 4, 5, 12, 9, 5, 13, Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), false);
        placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 9, 5, 11, chunkBB);
        placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 8, 5, 11, chunkBB);
        placeBlock(level, Blocks.OAK_PLANKS.defaultBlockState(), 9, 5, 10, chunkBB);
        BlockState weFence = Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.WEST, Boolean.valueOf(true)).setValue(FenceBlock.EAST, Boolean.valueOf(true));
        BlockState nsFence = Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.NORTH, Boolean.valueOf(true)).setValue(FenceBlock.SOUTH, Boolean.valueOf(true));
        generateBox(level, chunkBB, 3, 6, 3, 3, 6, 11, nsFence, nsFence, false);
        generateBox(level, chunkBB, 10, 6, 3, 10, 6, 9, nsFence, nsFence, false);
        generateBox(level, chunkBB, 4, 6, 2, 9, 6, 2, weFence, weFence, false);
        generateBox(level, chunkBB, 4, 6, 12, 7, 6, 12, weFence, weFence, false);
        placeBlock(level, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.NORTH, Boolean.valueOf(true)).setValue(FenceBlock.EAST, Boolean.valueOf(true)), 3, 6, 2, chunkBB);
        placeBlock(level, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.SOUTH, Boolean.valueOf(true)).setValue(FenceBlock.EAST, Boolean.valueOf(true)), 3, 6, 12, chunkBB);
        placeBlock(level, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.NORTH, Boolean.valueOf(true)).setValue(FenceBlock.WEST, Boolean.valueOf(true)), 10, 6, 2, chunkBB);
        for (int j = 0; j <= 2; j++) {
          placeBlock(level, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.SOUTH, Boolean.valueOf(true)).setValue(FenceBlock.WEST, Boolean.valueOf(true)), 8 + j, 6, 12 - j, chunkBB);
          if (j != 2)
            placeBlock(level, Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.NORTH, Boolean.valueOf(true)).setValue(FenceBlock.EAST, Boolean.valueOf(true)), 8 + j, 6, 11 - j, chunkBB); 
        } 
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        placeBlock(level, ladder, 10, 1, 13, chunkBB);
        placeBlock(level, ladder, 10, 2, 13, chunkBB);
        placeBlock(level, ladder, 10, 3, 13, chunkBB);
        placeBlock(level, ladder, 10, 4, 13, chunkBB);
        placeBlock(level, ladder, 10, 5, 13, chunkBB);
        placeBlock(level, ladder, 10, 6, 13, chunkBB);
        placeBlock(level, ladder, 10, 7, 13, chunkBB);
        int x = 7;
        int z = 7;
        BlockState eFence = Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.EAST, Boolean.valueOf(true));
        placeBlock(level, eFence, 6, 9, 7, chunkBB);
        BlockState wFence = Blocks.OAK_FENCE.defaultBlockState().setValue(FenceBlock.WEST, Boolean.valueOf(true));
        placeBlock(level, wFence, 7, 9, 7, chunkBB);
        placeBlock(level, eFence, 6, 8, 7, chunkBB);
        placeBlock(level, wFence, 7, 8, 7, chunkBB);
        BlockState nsweFence = nsFence.setValue(FenceBlock.WEST, Boolean.valueOf(true)).setValue(FenceBlock.EAST, Boolean.valueOf(true));
        placeBlock(level, nsweFence, 6, 7, 7, chunkBB);
        placeBlock(level, nsweFence, 7, 7, 7, chunkBB);
        placeBlock(level, eFence, 5, 7, 7, chunkBB);
        placeBlock(level, wFence, 8, 7, 7, chunkBB);
        placeBlock(level, eFence.setValue(FenceBlock.NORTH, Boolean.valueOf(true)), 6, 7, 6, chunkBB);
        placeBlock(level, eFence.setValue(FenceBlock.SOUTH, Boolean.valueOf(true)), 6, 7, 8, chunkBB);
        placeBlock(level, wFence.setValue(FenceBlock.NORTH, Boolean.valueOf(true)), 7, 7, 6, chunkBB);
        placeBlock(level, wFence.setValue(FenceBlock.SOUTH, Boolean.valueOf(true)), 7, 7, 8, chunkBB);
        BlockState torch = Blocks.TORCH.defaultBlockState();
        placeBlock(level, torch, 5, 8, 7, chunkBB);
        placeBlock(level, torch, 8, 8, 7, chunkBB);
        placeBlock(level, torch, 6, 8, 6, chunkBB);
        placeBlock(level, torch, 6, 8, 8, chunkBB);
        placeBlock(level, torch, 7, 8, 6, chunkBB);
        placeBlock(level, torch, 7, 8, 8, chunkBB);
      } 
      createChest(level, chunkBB, random, 3, 3, 5, BuiltInLootTables.STRONGHOLD_LIBRARY);
      if (this.isTall) {
        placeBlock(level, CAVE_AIR, 12, 9, 1, chunkBB);
        createChest(level, chunkBB, random, 12, 8, 1, BuiltInLootTables.STRONGHOLD_LIBRARY);
      } 
    }
  }
  
  public static class FiveCrossing extends StrongholdPiece {
    protected static final int WIDTH = 10;
    
    protected static final int HEIGHT = 9;
    
    protected static final int DEPTH = 11;
    
    private final boolean leftLow;
    
    private final boolean leftHigh;
    
    private final boolean rightLow;
    
    private final boolean rightHigh;
    
    public FiveCrossing(int genDepth, RandomSource random, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_FIVE_CROSSING, genDepth, boundingBox);
      setOrientation(direction);
      this.entryDoor = randomSmallDoor(random);
      this.leftLow = random.nextBoolean();
      this.leftHigh = random.nextBoolean();
      this.rightLow = random.nextBoolean();
      this.rightHigh = (random.nextInt(3) > 0);
    }
    
    public FiveCrossing(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_FIVE_CROSSING, tag);
      this.leftLow = tag.getBooleanOr("leftLow", false);
      this.leftHigh = tag.getBooleanOr("leftHigh", false);
      this.rightLow = tag.getBooleanOr("rightLow", false);
      this.rightHigh = tag.getBooleanOr("rightHigh", false);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putBoolean("leftLow", this.leftLow);
      tag.putBoolean("leftHigh", this.leftHigh);
      tag.putBoolean("rightLow", this.rightLow);
      tag.putBoolean("rightHigh", this.rightHigh);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      int zOffA = 3;
      int zOffB = 5;
      Direction orientation = getOrientation();
      if (orientation == Direction.WEST || orientation == Direction.NORTH) {
        zOffA = 8 - zOffA;
        zOffB = 8 - zOffB;
      } 
      generateSmallDoorChildForward((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, 5, 1);
      if (this.leftLow)
        generateSmallDoorChildLeft((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, zOffA, 1); 
      if (this.leftHigh)
        generateSmallDoorChildLeft((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, zOffB, 7); 
      if (this.rightLow)
        generateSmallDoorChildRight((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, zOffA, 1); 
      if (this.rightHigh)
        generateSmallDoorChildRight((StrongholdPieces.StartPiece)startPiece, structurePieceAccessor, random, zOffB, 7); 
    }
    
    public static FiveCrossing createPiece(StructurePieceAccessor structurePieceAccessor, RandomSource random, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -4, -3, 0, 10, 9, 11, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new FiveCrossing(genDepth, random, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 9, 8, 10, true, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, this.entryDoor, 4, 3, 0);
      if (this.leftLow)
        generateBox(level, chunkBB, 0, 3, 1, 0, 5, 3, CAVE_AIR, CAVE_AIR, false); 
      if (this.rightLow)
        generateBox(level, chunkBB, 9, 3, 1, 9, 5, 3, CAVE_AIR, CAVE_AIR, false); 
      if (this.leftHigh)
        generateBox(level, chunkBB, 0, 5, 7, 0, 7, 9, CAVE_AIR, CAVE_AIR, false); 
      if (this.rightHigh)
        generateBox(level, chunkBB, 9, 5, 7, 9, 7, 9, CAVE_AIR, CAVE_AIR, false); 
      generateBox(level, chunkBB, 5, 1, 10, 7, 3, 10, CAVE_AIR, CAVE_AIR, false);
      generateBox(level, chunkBB, 1, 2, 1, 8, 2, 6, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 1, 5, 4, 4, 9, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 8, 1, 5, 8, 4, 9, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 1, 4, 7, 3, 4, 9, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 1, 3, 5, 3, 3, 6, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 1, 3, 4, 3, 3, 4, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), false);
      generateBox(level, chunkBB, 1, 4, 6, 3, 4, 6, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), false);
      generateBox(level, chunkBB, 5, 1, 7, 7, 1, 8, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 5, 1, 9, 7, 1, 9, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), false);
      generateBox(level, chunkBB, 5, 2, 7, 7, 2, 7, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), false);
      generateBox(level, chunkBB, 4, 5, 7, 4, 5, 9, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), false);
      generateBox(level, chunkBB, 8, 5, 7, 8, 5, 9, Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), false);
      generateBox(level, chunkBB, 5, 5, 7, 7, 5, 9, Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), false);
      placeBlock(level, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.SOUTH), 6, 5, 6, chunkBB);
    }
  }
  
  public static class PortalRoom extends StrongholdPiece {
    protected static final int WIDTH = 11;
    
    protected static final int HEIGHT = 8;
    
    protected static final int DEPTH = 16;
    
    private boolean hasPlacedSpawner;
    
    public PortalRoom(int genDepth, BoundingBox boundingBox, Direction direction) {
      super(StructurePieceType.STRONGHOLD_PORTAL_ROOM, genDepth, boundingBox);
      setOrientation(direction);
    }
    
    public PortalRoom(CompoundTag tag) {
      super(StructurePieceType.STRONGHOLD_PORTAL_ROOM, tag);
      this.hasPlacedSpawner = tag.getBooleanOr("Mob", false);
    }
    
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
      super.addAdditionalSaveData(context, tag);
      tag.putBoolean("Mob", this.hasPlacedSpawner);
    }
    
    public void addChildren(StructurePiece startPiece, StructurePieceAccessor structurePieceAccessor, RandomSource random) {
      if (startPiece != null)
        ((StrongholdPieces.StartPiece)startPiece).portalRoomPiece = this; 
    }
    
    public static PortalRoom createPiece(StructurePieceAccessor structurePieceAccessor, int footX, int footY, int footZ, Direction direction, int genDepth) {
      BoundingBox box = BoundingBox.orientBox(footX, footY, footZ, -4, -1, 0, 11, 8, 16, direction);
      if (!isOkBox(box) || structurePieceAccessor.findCollisionPiece(box) != null)
        return null; 
      return new PortalRoom(genDepth, box, direction);
    }
    
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
      generateBox(level, chunkBB, 0, 0, 0, 10, 7, 15, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateSmallDoor(level, random, chunkBB, StrongholdPieces.StrongholdPiece.SmallDoorType.GRATES, 4, 1, 0);
      int y = 6;
      generateBox(level, chunkBB, 1, 6, 1, 1, 6, 14, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 9, 6, 1, 9, 6, 14, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 2, 6, 1, 8, 6, 2, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 2, 6, 14, 8, 6, 14, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 1, 1, 1, 2, 1, 4, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 8, 1, 1, 9, 1, 4, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 1, 1, 1, 1, 1, 3, Blocks.LAVA.defaultBlockState(), Blocks.LAVA.defaultBlockState(), false);
      generateBox(level, chunkBB, 9, 1, 1, 9, 1, 3, Blocks.LAVA.defaultBlockState(), Blocks.LAVA.defaultBlockState(), false);
      generateBox(level, chunkBB, 3, 1, 8, 7, 1, 12, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 1, 9, 6, 1, 11, Blocks.LAVA.defaultBlockState(), Blocks.LAVA.defaultBlockState(), false);
      BlockState nsBars = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.NORTH, Boolean.valueOf(true)).setValue(IronBarsBlock.SOUTH, Boolean.valueOf(true));
      BlockState weBars = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WEST, Boolean.valueOf(true)).setValue(IronBarsBlock.EAST, Boolean.valueOf(true));
      for (int z = 3; z < 14; z += 2) {
        generateBox(level, chunkBB, 0, 3, z, 0, 4, z, nsBars, nsBars, false);
        generateBox(level, chunkBB, 10, 3, z, 10, 4, z, nsBars, nsBars, false);
      } 
      for (int x = 2; x < 9; x += 2)
        generateBox(level, chunkBB, x, 3, 15, x, 4, 15, weBars, weBars, false); 
      BlockState blockState = Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
      generateBox(level, chunkBB, 4, 1, 5, 6, 1, 7, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 2, 6, 6, 2, 7, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      generateBox(level, chunkBB, 4, 3, 7, 6, 3, 7, false, random, StrongholdPieces.SMOOTH_STONE_SELECTOR);
      for (int j = 4; j <= 6; j++) {
        placeBlock(level, blockState, j, 1, 4, chunkBB);
        placeBlock(level, blockState, j, 2, 5, chunkBB);
        placeBlock(level, blockState, j, 3, 6, chunkBB);
      } 
      BlockState northFrame = Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.NORTH);
      BlockState southFrame = Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.SOUTH);
      BlockState eastFrame = Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.EAST);
      BlockState westFrame = Blocks.END_PORTAL_FRAME.defaultBlockState().setValue(EndPortalFrameBlock.FACING, Direction.WEST);
      boolean allEyes = true;
      boolean[] eyes = new boolean[12];
      for (int i = 0; i < eyes.length; i++) {
        eyes[i] = (random.nextFloat() > 0.9F);
        allEyes &= eyes[i];
      } 
      placeBlock(level, northFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[0])), 4, 3, 8, chunkBB);
      placeBlock(level, northFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[1])), 5, 3, 8, chunkBB);
      placeBlock(level, northFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[2])), 6, 3, 8, chunkBB);
      placeBlock(level, southFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[3])), 4, 3, 12, chunkBB);
      placeBlock(level, southFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[4])), 5, 3, 12, chunkBB);
      placeBlock(level, southFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[5])), 6, 3, 12, chunkBB);
      placeBlock(level, eastFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[6])), 3, 3, 9, chunkBB);
      placeBlock(level, eastFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[7])), 3, 3, 10, chunkBB);
      placeBlock(level, eastFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[8])), 3, 3, 11, chunkBB);
      placeBlock(level, westFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[9])), 7, 3, 9, chunkBB);
      placeBlock(level, westFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[10])), 7, 3, 10, chunkBB);
      placeBlock(level, westFrame.setValue(EndPortalFrameBlock.HAS_EYE, Boolean.valueOf(eyes[11])), 7, 3, 11, chunkBB);
      if (allEyes) {
        BlockState portal = Blocks.END_PORTAL.defaultBlockState();
        placeBlock(level, portal, 4, 3, 9, chunkBB);
        placeBlock(level, portal, 5, 3, 9, chunkBB);
        placeBlock(level, portal, 6, 3, 9, chunkBB);
        placeBlock(level, portal, 4, 3, 10, chunkBB);
        placeBlock(level, portal, 5, 3, 10, chunkBB);
        placeBlock(level, portal, 6, 3, 10, chunkBB);
        placeBlock(level, portal, 4, 3, 11, chunkBB);
        placeBlock(level, portal, 5, 3, 11, chunkBB);
        placeBlock(level, portal, 6, 3, 11, chunkBB);
      } 
      if (!this.hasPlacedSpawner) {
        BlockPos pos = getWorldPos(5, 3, 6);
        if (chunkBB.isInside(pos)) {
          this.hasPlacedSpawner = true;
          level.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 2);
          BlockEntity blockEntity = level.getBlockEntity(pos);
          if (blockEntity instanceof SpawnerBlockEntity) {
            SpawnerBlockEntity spawner = (SpawnerBlockEntity)blockEntity;
            spawner.setEntityId(EntityTypes.SILVERFISH, random);
          } 
        } 
      } 
    }
  }
  
  private static class SmoothStoneSelector extends StructurePiece.BlockSelector {
    public void next(RandomSource random, int worldX, int worldY, int worldZ, boolean isEdge) {
      if (isEdge) {
        float selection = random.nextFloat();
        if (selection < 0.2F) {
          this.next = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        } else if (selection < 0.5F) {
          this.next = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        } else if (selection < 0.55F) {
          this.next = Blocks.INFESTED_STONE_BRICKS.defaultBlockState();
        } else {
          this.next = Blocks.STONE_BRICKS.defaultBlockState();
        } 
      } else {
        this.next = Blocks.CAVE_AIR.defaultBlockState();
      } 
    }
  }
  
  private static final SmoothStoneSelector SMOOTH_STONE_SELECTOR = new SmoothStoneSelector();
}
