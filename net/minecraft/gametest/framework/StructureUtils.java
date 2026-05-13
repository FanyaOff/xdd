package net.minecraft.gametest.framework;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class StructureUtils {
  public static final int DEFAULT_Y_SEARCH_RADIUS = 10;
  
  public static Path testStructuresTargetDir;
  
  public static Path testStructuresSourceDir;
  
  public static Rotation getRotationForRotationSteps(int rotationSteps) {
    assert false : "Decompilation failed at line #41 -> offsets [0, 70]";
    assert false : "Decompilation failed at line #42 -> offsets [32]";
    assert false : "Decompilation failed at line #43 -> offsets [38]";
    assert false : "Decompilation failed at line #44 -> offsets [44]";
    assert false : "Decompilation failed at line #45 -> offsets [50]";
    assert false : "Decompilation failed at line #46 -> offsets [56]";
  }
  
  public static int getRotationStepsForRotation(Rotation rotation) {
    assert false : "Decompilation failed at line #51 -> offsets [0, 73]";
    assert false : "Decompilation failed at line #52 -> offsets [40]";
    assert false : "Decompilation failed at line #53 -> offsets [44]";
    assert false : "Decompilation failed at line #54 -> offsets [48]";
    assert false : "Decompilation failed at line #55 -> offsets [52]";
    assert false : "Decompilation failed at line #56 -> offsets [56]";
  }
  
  public static TestInstanceBlockEntity createNewEmptyTest(Identifier id, BlockPos structurePos, Vec3i size, Rotation rotation, ServerLevel level) {
    BoundingBox structureBoundingBox = getStructureBoundingBox(TestInstanceBlockEntity.getStructurePos(structurePos), size, rotation);
    clearSpaceForStructure(structureBoundingBox, level);
    level.setBlockAndUpdate(structurePos, Blocks.TEST_INSTANCE_BLOCK.defaultBlockState());
    TestInstanceBlockEntity test = (TestInstanceBlockEntity)level.getBlockEntity(structurePos);
    ResourceKey<GameTestInstance> key = ResourceKey.create(Registries.TEST_INSTANCE, id);
    test.set(new TestInstanceBlockEntity.Data(
          Optional.of(key), size, rotation, false, TestInstanceBlockEntity.Status.CLEARED, Optional.empty()));
    return test;
  }
  
  public static void clearSpaceForStructure(BoundingBox structureBoundingBox, ServerLevel level) {
    int groundHeight = structureBoundingBox.minY() - 1;
    BlockPos.betweenClosedStream(structureBoundingBox).forEach(pos -> clearBlock(groundHeight, pos, level));
    level.getBlockTicks().clearArea(structureBoundingBox);
    level.clearBlockEvents(structureBoundingBox);
    AABB bounds = AABB.of(structureBoundingBox);
    List<Entity> livingEntities = level.getEntitiesOfClass(Entity.class, bounds, mob -> !(mob instanceof net.minecraft.world.entity.player.Player));
    livingEntities.forEach(Entity::discard);
  }
  
  public static BlockPos getTransformedFarCorner(BlockPos structurePosition, Vec3i size, Rotation rotation) {
    BlockPos farCornerBeforeTransform = structurePosition.offset(size).offset(-1, -1, -1);
    return StructureTemplate.transform(farCornerBeforeTransform, Mirror.NONE, rotation, structurePosition);
  }
  
  public static BoundingBox getStructureBoundingBox(BlockPos northWestCorner, Vec3i size, Rotation rotation) {
    BlockPos farCorner = getTransformedFarCorner(northWestCorner, size, rotation);
    BoundingBox boundingBox = BoundingBox.fromCorners(northWestCorner, farCorner);
    int currentNorthWestCornerX = Math.min(boundingBox.minX(), boundingBox.maxX());
    int currentNorthWestCornerZ = Math.min(boundingBox.minZ(), boundingBox.maxZ());
    return boundingBox.move(northWestCorner.getX() - currentNorthWestCornerX, 0, northWestCorner.getZ() - currentNorthWestCornerZ);
  }
  
  public static Optional<BlockPos> findTestContainingPos(BlockPos pos, int searchRadius, ServerLevel level) {
    return findTestBlocks(pos, searchRadius, level)
      .filter(testBlockPosToCheck -> doesStructureContain(testBlockPosToCheck, pos, level))
      .findFirst();
  }
  
  public static Optional<BlockPos> findNearestTest(BlockPos relativeToPos, int searchRadius, ServerLevel level) {
    Comparator<BlockPos> distanceToPlayer = Comparator.comparingInt(pos -> pos.distManhattan(relativeToPos));
    return findTestBlocks(relativeToPos, searchRadius, level).min(distanceToPlayer);
  }
  
  public static Stream<BlockPos> findTestBlocks(BlockPos centerPos, int searchRadius, ServerLevel level) {
    return level.getPoiManager().findAll(p -> 
        p.is(PoiTypes.TEST_INSTANCE), p -> 
        true, centerPos, searchRadius, PoiManager.Occupancy.ANY)


      
      .map(BlockPos::immutable);
  }
  
  public static Stream<BlockPos> lookedAtTestPos(BlockPos pos, Entity camera, ServerLevel level) {
    int radius = 250;
    Vec3 start = camera.getEyePosition();
    Vec3 end = start.add(camera.getLookAngle().scale(250.0D));
    Objects.requireNonNull(pos);
    return findTestBlocks(pos, 250, level).map(blockPos -> level.getBlockEntity(blockPos, BlockEntityTypes.TEST_INSTANCE_BLOCK)).flatMap(Optional::stream).filter(blockEntity -> blockEntity.getStructureBounds().clip(start, end).isPresent()).map(BlockEntity::getBlockPos).sorted(Comparator.comparing(pos::distSqr))
      .limit(1L);
  }
  
  private static void clearBlock(int airIfAboveThisY, BlockPos pos, ServerLevel level) {
    BlockState blockState;
    if (pos.getY() < airIfAboveThisY) {
      blockState = Blocks.STONE.defaultBlockState();
    } else {
      blockState = Blocks.AIR.defaultBlockState();
    } 
    BlockInput blockInput = new BlockInput(blockState, Collections.emptySet(), null);
    blockInput.place(level, pos, 818);
    level.updateNeighborsAt(pos, blockState.getBlock());
  }
  
  private static boolean doesStructureContain(BlockPos testInstanceBlockPos, BlockPos pos, ServerLevel level) {
    BlockEntity blockEntity = level.getBlockEntity(testInstanceBlockPos);
    if (blockEntity instanceof TestInstanceBlockEntity) {
      TestInstanceBlockEntity testInstanceBlockEntity = (TestInstanceBlockEntity)blockEntity;
      return testInstanceBlockEntity.getStructureBoundingBox().isInside(pos);
    } 
    return false;
  }
}
