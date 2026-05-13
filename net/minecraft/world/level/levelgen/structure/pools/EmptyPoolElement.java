package net.minecraft.world.level.levelgen.structure.pools;

import com.mojang.serialization.MapCodec;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class EmptyPoolElement extends StructurePoolElement {
  public static final MapCodec<EmptyPoolElement> CODEC = MapCodec.unit(() -> INSTANCE);
  
  public static final EmptyPoolElement INSTANCE = new EmptyPoolElement();
  
  private EmptyPoolElement() {
    super(StructureTemplatePool.Projection.TERRAIN_MATCHING);
  }
  
  public Vec3i getSize(StructureTemplateManager structureTemplateManager, Rotation rotation) {
    return Vec3i.ZERO;
  }
  
  public List<StructureTemplate.JigsawBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager structureTemplateManager, BlockPos position, Rotation rotation, RandomSource random) {
    return Collections.emptyList();
  }
  
  public BoundingBox getBoundingBox(StructureTemplateManager structureTemplateManager, BlockPos position, Rotation rotation) {
    throw new IllegalStateException("Invalid call to EmptyPoolElement.getBoundingBox, filter me!");
  }
  
  public boolean place(StructureTemplateManager structureTemplateManager, WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, BlockPos position, BlockPos referencePos, Rotation rotation, BoundingBox chunkBB, RandomSource random, LiquidSettings liquidSettings, boolean keepJigsaws) {
    return true;
  }
  
  public StructurePoolElementType<?> getType() {
    return StructurePoolElementType.EMPTY;
  }
  
  public String toString() {
    return "Empty";
  }
}
