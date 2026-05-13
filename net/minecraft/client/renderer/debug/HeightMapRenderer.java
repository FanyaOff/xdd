package net.minecraft.client.renderer.debug;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

public class HeightMapRenderer implements DebugRenderer.SimpleDebugRenderer {
  private final Minecraft minecraft;
  
  private static final int CHUNK_DIST = 2;
  
  private static final float BOX_HEIGHT = 0.09375F;
  
  public HeightMapRenderer(Minecraft minecraft) {
    this.minecraft = minecraft;
  }
  
  public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks) {
    LevelAccessor level = this.minecraft.level;
    BlockPos playerPos = BlockPos.containing(camX, 0.0D, camZ);
    for (int chunkX = -2; chunkX <= 2; chunkX++) {
      for (int chunkZ = -2; chunkZ <= 2; chunkZ++) {
        ChunkAccess chunk = level.getChunk(playerPos.offset(chunkX * 16, 0, chunkZ * 16));
        for (Map.Entry<Heightmap.Types, Heightmap> heightmapEntry : chunk.getHeightmaps()) {
          Heightmap.Types type = heightmapEntry.getKey();
          ChunkPos chunkPos = chunk.getPos();
          Vector3f color = getColor(type);
          for (int relativeX = 0; relativeX < 16; relativeX++) {
            for (int relativeZ = 0; relativeZ < 16; relativeZ++) {
              int xx = SectionPos.sectionToBlockCoord(chunkPos.x(), relativeX);
              int zz = SectionPos.sectionToBlockCoord(chunkPos.z(), relativeZ);
              float height = (float)level.getHeight(type, xx, zz) + (float)type.ordinal() * 0.09375F;
              Gizmos.cuboid(new AABB((double)((float)xx + 0.25F), (double)height, (double)((float)zz + 0.25F), (double)((float)xx + 0.75F), (double)(height + 0.09375F), (double)((float)zz + 0.75F)), GizmoStyle.fill(ARGB.colorFromFloat(1.0F, color.x(), color.y(), color.z())));
            } 
          } 
        } 
      } 
    } 
  }
  
  private Vector3f getColor(Heightmap.Types type) {
    switch (type) {
      default:
        throw new MatchException(null, null);
      case WORLD_SURFACE_WG:
      
      case OCEAN_FLOOR_WG:
      
      case WORLD_SURFACE:
      
      case OCEAN_FLOOR:
      
      case MOTION_BLOCKING:
      
      case MOTION_BLOCKING_NO_LEAVES:
        break;
    } 
    return 




      
      new Vector3f(0.0F, 0.5F, 0.5F);
  }
}
