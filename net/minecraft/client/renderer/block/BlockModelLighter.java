package net.minecraft.client.renderer.block;

import com.mojang.blaze3d.vertex.QuadInstance;
import it.unimi.dsi.fastutil.longs.Long2FloatLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import java.util.function.Supplier;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;

public class BlockModelLighter {
  private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(net.minecraft.client.renderer.block.BlockModelLighter.Cache::new);
  
  private final BlockPos.MutableBlockPos scratchPos = new BlockPos.MutableBlockPos();
  
  private final float[] faceShape = new float[SizeInfo.COUNT];
  
  private final Cache cache = CACHE.get();
  
  private static final int CACHE_SIZE = 100;
  
  public static final int CHECK_LIGHT = -1;
  
  private boolean faceCubic;
  
  private boolean facePartial;
  
  public int getLightCoords(BlockState state, BlockAndTintGetter level, BlockPos relativePos) {
    return this.cache.getLightCoords(state, level, relativePos);
  }
  
  public void prepareQuadAmbientOcclusion(BlockAndTintGetter level, BlockState state, BlockPos centerPosition, BakedQuad quad, QuadInstance outputInstance) {
    float shadeCorner02, shadeCorner03, shadeCorner12, shadeCorner13;
    int lightCorner02, lightCorner03, lightCorner12, lightCorner13;
    prepareQuadShape(level, state, centerPosition, quad, true);
    Direction direction = quad.direction();
    BlockPos basePosition = this.faceCubic ? centerPosition.relative(direction) : centerPosition;
    AdjacencyInfo info = AdjacencyInfo.fromFacing(direction);
    BlockPos.MutableBlockPos pos = this.scratchPos;
    pos.setWithOffset(basePosition, info.corners[0]);
    BlockState state0 = level.getBlockState(pos);
    int light0 = this.cache.getLightCoords(state0, level, pos);
    float shade0 = this.cache.getShadeBrightness(state0, level, pos);
    pos.setWithOffset(basePosition, info.corners[1]);
    BlockState state1 = level.getBlockState(pos);
    int light1 = this.cache.getLightCoords(state1, level, pos);
    float shade1 = this.cache.getShadeBrightness(state1, level, pos);
    pos.setWithOffset(basePosition, info.corners[2]);
    BlockState state2 = level.getBlockState(pos);
    int light2 = this.cache.getLightCoords(state2, level, pos);
    float shade2 = this.cache.getShadeBrightness(state2, level, pos);
    pos.setWithOffset(basePosition, info.corners[3]);
    BlockState state3 = level.getBlockState(pos);
    int light3 = this.cache.getLightCoords(state3, level, pos);
    float shade3 = this.cache.getShadeBrightness(state3, level, pos);
    BlockState corner0 = level.getBlockState(pos.setWithOffset(basePosition, info.corners[0]).move(direction));
    boolean translucent0 = (!corner0.isViewBlocking(level, pos) || corner0.getLightDampening() == 0);
    BlockState corner1 = level.getBlockState(pos.setWithOffset(basePosition, info.corners[1]).move(direction));
    boolean translucent1 = (!corner1.isViewBlocking(level, pos) || corner1.getLightDampening() == 0);
    BlockState corner2 = level.getBlockState(pos.setWithOffset(basePosition, info.corners[2]).move(direction));
    boolean translucent2 = (!corner2.isViewBlocking(level, pos) || corner2.getLightDampening() == 0);
    BlockState corner3 = level.getBlockState(pos.setWithOffset(basePosition, info.corners[3]).move(direction));
    boolean translucent3 = (!corner3.isViewBlocking(level, pos) || corner3.getLightDampening() == 0);
    if (translucent2 || translucent0) {
      pos.setWithOffset(basePosition, info.corners[0]).move(info.corners[2]);
      BlockState state02 = level.getBlockState(pos);
      shadeCorner02 = this.cache.getShadeBrightness(state02, level, pos);
      lightCorner02 = this.cache.getLightCoords(state02, level, pos);
    } else {
      shadeCorner02 = shade0;
      lightCorner02 = light0;
    } 
    if (translucent3 || translucent0) {
      pos.setWithOffset(basePosition, info.corners[0]).move(info.corners[3]);
      BlockState state03 = level.getBlockState(pos);
      shadeCorner03 = this.cache.getShadeBrightness(state03, level, pos);
      lightCorner03 = this.cache.getLightCoords(state03, level, pos);
    } else {
      shadeCorner03 = shade0;
      lightCorner03 = light0;
    } 
    if (translucent2 || translucent1) {
      pos.setWithOffset(basePosition, info.corners[1]).move(info.corners[2]);
      BlockState state12 = level.getBlockState(pos);
      shadeCorner12 = this.cache.getShadeBrightness(state12, level, pos);
      lightCorner12 = this.cache.getLightCoords(state12, level, pos);
    } else {
      shadeCorner12 = shade0;
      lightCorner12 = light0;
    } 
    if (translucent3 || translucent1) {
      pos.setWithOffset(basePosition, info.corners[1]).move(info.corners[3]);
      BlockState state13 = level.getBlockState(pos);
      shadeCorner13 = this.cache.getShadeBrightness(state13, level, pos);
      lightCorner13 = this.cache.getLightCoords(state13, level, pos);
    } else {
      shadeCorner13 = shade0;
      lightCorner13 = light0;
    } 
    int lightCenter = this.cache.getLightCoords(state, level, centerPosition);
    pos.setWithOffset(centerPosition, direction);
    BlockState nextState = level.getBlockState(pos);
    if (this.faceCubic || !nextState.isSolidRender())
      lightCenter = this.cache.getLightCoords(nextState, level, pos); 
    float shadeCenter = this.faceCubic ? 
      this.cache.getShadeBrightness(level.getBlockState(basePosition), level, basePosition) : 
      this.cache.getShadeBrightness(level.getBlockState(centerPosition), level, centerPosition);
    AmbientVertexRemap remap = AmbientVertexRemap.fromFacing(direction);
    if (!this.facePartial || !info.doNonCubicWeight) {
      float lightLevel1 = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
      float lightLevel2 = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
      float lightLevel3 = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
      float lightLevel4 = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;
      outputInstance.setLightCoords(remap.vert0, LightCoordsUtil.smoothBlend(light3, light0, lightCorner03, lightCenter));
      outputInstance.setLightCoords(remap.vert1, LightCoordsUtil.smoothBlend(light2, light0, lightCorner02, lightCenter));
      outputInstance.setLightCoords(remap.vert2, LightCoordsUtil.smoothBlend(light2, light1, lightCorner12, lightCenter));
      outputInstance.setLightCoords(remap.vert3, LightCoordsUtil.smoothBlend(light3, light1, lightCorner13, lightCenter));
      outputInstance.setColor(remap.vert0, ARGB.gray(lightLevel1));
      outputInstance.setColor(remap.vert1, ARGB.gray(lightLevel2));
      outputInstance.setColor(remap.vert2, ARGB.gray(lightLevel3));
      outputInstance.setColor(remap.vert3, ARGB.gray(lightLevel4));
    } else {
      float tempShade1 = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
      float tempShade2 = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
      float tempShade3 = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
      float tempShade4 = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;
      float vert0weight01 = this.faceShape[(info.vert0Weights[0]).index] * this.faceShape[(info.vert0Weights[1]).index];
      float vert0weight23 = this.faceShape[(info.vert0Weights[2]).index] * this.faceShape[(info.vert0Weights[3]).index];
      float vert0weight45 = this.faceShape[(info.vert0Weights[4]).index] * this.faceShape[(info.vert0Weights[5]).index];
      float vert0weight67 = this.faceShape[(info.vert0Weights[6]).index] * this.faceShape[(info.vert0Weights[7]).index];
      float vert1weight01 = this.faceShape[(info.vert1Weights[0]).index] * this.faceShape[(info.vert1Weights[1]).index];
      float vert1weight23 = this.faceShape[(info.vert1Weights[2]).index] * this.faceShape[(info.vert1Weights[3]).index];
      float vert1weight45 = this.faceShape[(info.vert1Weights[4]).index] * this.faceShape[(info.vert1Weights[5]).index];
      float vert1weight67 = this.faceShape[(info.vert1Weights[6]).index] * this.faceShape[(info.vert1Weights[7]).index];
      float vert2weight01 = this.faceShape[(info.vert2Weights[0]).index] * this.faceShape[(info.vert2Weights[1]).index];
      float vert2weight23 = this.faceShape[(info.vert2Weights[2]).index] * this.faceShape[(info.vert2Weights[3]).index];
      float vert2weight45 = this.faceShape[(info.vert2Weights[4]).index] * this.faceShape[(info.vert2Weights[5]).index];
      float vert2weight67 = this.faceShape[(info.vert2Weights[6]).index] * this.faceShape[(info.vert2Weights[7]).index];
      float vert3weight01 = this.faceShape[(info.vert3Weights[0]).index] * this.faceShape[(info.vert3Weights[1]).index];
      float vert3weight23 = this.faceShape[(info.vert3Weights[2]).index] * this.faceShape[(info.vert3Weights[3]).index];
      float vert3weight45 = this.faceShape[(info.vert3Weights[4]).index] * this.faceShape[(info.vert3Weights[5]).index];
      float vert3weight67 = this.faceShape[(info.vert3Weights[6]).index] * this.faceShape[(info.vert3Weights[7]).index];
      outputInstance.setColor(remap.vert0, ARGB.gray(Math.clamp(tempShade1 * vert0weight01 + tempShade2 * vert0weight23 + tempShade3 * vert0weight45 + tempShade4 * vert0weight67, 0.0F, 1.0F)));
      outputInstance.setColor(remap.vert1, ARGB.gray(Math.clamp(tempShade1 * vert1weight01 + tempShade2 * vert1weight23 + tempShade3 * vert1weight45 + tempShade4 * vert1weight67, 0.0F, 1.0F)));
      outputInstance.setColor(remap.vert2, ARGB.gray(Math.clamp(tempShade1 * vert2weight01 + tempShade2 * vert2weight23 + tempShade3 * vert2weight45 + tempShade4 * vert2weight67, 0.0F, 1.0F)));
      outputInstance.setColor(remap.vert3, ARGB.gray(Math.clamp(tempShade1 * vert3weight01 + tempShade2 * vert3weight23 + tempShade3 * vert3weight45 + tempShade4 * vert3weight67, 0.0F, 1.0F)));
      int _tc1 = LightCoordsUtil.smoothBlend(light3, light0, lightCorner03, lightCenter);
      int _tc2 = LightCoordsUtil.smoothBlend(light2, light0, lightCorner02, lightCenter);
      int _tc3 = LightCoordsUtil.smoothBlend(light2, light1, lightCorner12, lightCenter);
      int _tc4 = LightCoordsUtil.smoothBlend(light3, light1, lightCorner13, lightCenter);
      outputInstance.setLightCoords(remap.vert0, LightCoordsUtil.smoothWeightedBlend(_tc1, _tc2, _tc3, _tc4, vert0weight01, vert0weight23, vert0weight45, vert0weight67));
      outputInstance.setLightCoords(remap.vert1, LightCoordsUtil.smoothWeightedBlend(_tc1, _tc2, _tc3, _tc4, vert1weight01, vert1weight23, vert1weight45, vert1weight67));
      outputInstance.setLightCoords(remap.vert2, LightCoordsUtil.smoothWeightedBlend(_tc1, _tc2, _tc3, _tc4, vert2weight01, vert2weight23, vert2weight45, vert2weight67));
      outputInstance.setLightCoords(remap.vert3, LightCoordsUtil.smoothWeightedBlend(_tc1, _tc2, _tc3, _tc4, vert3weight01, vert3weight23, vert3weight45, vert3weight67));
    } 
    CardinalLighting cardinalLighting = level.cardinalLighting();
    outputInstance.scaleColor(quad.materialInfo().shade() ? cardinalLighting.byFace(direction) : cardinalLighting.up());
  }
  
  public void prepareQuadFlat(BlockAndTintGetter level, BlockState state, BlockPos pos, int lightCoords, BakedQuad quad, QuadInstance outputInstance) {
    if (lightCoords == -1) {
      prepareQuadShape(level, state, pos, quad, false);
      BlockPos lightPos = this.faceCubic ? this.scratchPos.setWithOffset(pos, quad.direction()) : pos;
      outputInstance.setLightCoords(this.cache.getLightCoords(state, level, lightPos));
    } else {
      outputInstance.setLightCoords(lightCoords);
    } 
    CardinalLighting cardinalLighting = level.cardinalLighting();
    float directionalBrightness = quad.materialInfo().shade() ? cardinalLighting.byFace(quad.direction()) : cardinalLighting.up();
    outputInstance.setColor(ARGB.gray(directionalBrightness));
  }
  
  private void prepareQuadShape(BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, boolean ambientOcclusion) {
    assert false : "Decompilation failed at line #214 -> offsets [0]";
    assert false : "Decompilation failed at line #215 -> offsets [4]";
    assert false : "Decompilation failed at line #216 -> offsets [8]";
    assert false : "Decompilation failed at line #217 -> offsets [12]";
    assert false : "Decompilation failed at line #218 -> offsets [16]";
    assert false : "Decompilation failed at line #219 -> offsets [20]";
    assert false : "Decompilation failed at line #220 -> offsets [24, 123]";
    assert false : "Decompilation failed at line #221 -> offsets [33]";
    assert false : "Decompilation failed at line #222 -> offsets [42]";
    assert false : "Decompilation failed at line #223 -> offsets [51]";
    assert false : "Decompilation failed at line #224 -> offsets [60]";
    assert false : "Decompilation failed at line #225 -> offsets [69]";
    assert false : "Decompilation failed at line #226 -> offsets [78]";
    assert false : "Decompilation failed at line #227 -> offsets [87]";
    assert false : "Decompilation failed at line #228 -> offsets [96]";
    assert false : "Decompilation failed at line #229 -> offsets [105]";
    assert false : "Decompilation failed at line #230 -> offsets [114]";
    assert false : "Decompilation failed at line #233 -> offsets [129]";
    assert false : "Decompilation failed at line #234 -> offsets [134]";
    assert false : "Decompilation failed at line #235 -> offsets [147]";
    assert false : "Decompilation failed at line #236 -> offsets [160]";
    assert false : "Decompilation failed at line #237 -> offsets [173]";
    assert false : "Decompilation failed at line #238 -> offsets [186]";
    assert false : "Decompilation failed at line #239 -> offsets [199]";
    assert false : "Decompilation failed at line #240 -> offsets [212]";
    assert false : "Decompilation failed at line #241 -> offsets [227]";
    assert false : "Decompilation failed at line #242 -> offsets [242]";
    assert false : "Decompilation failed at line #243 -> offsets [257]";
    assert false : "Decompilation failed at line #244 -> offsets [272]";
    assert false : "Decompilation failed at line #245 -> offsets [287]";
    assert false : "Decompilation failed at line #248 -> offsets [302]";
    assert false : "Decompilation failed at line #249 -> offsets [307]";
    assert false : "Decompilation failed at line #250 -> offsets [312, 503]";
    assert false : "Decompilation failed at line #251 -> offsets [374]";
    assert false : "Decompilation failed at line #252 -> offsets [418]";
    assert false : "Decompilation failed at line #253 -> offsets [462]";
    assert false : "Decompilation failed at line #256 -> offsets [506, 767]";
    assert false : "Decompilation failed at line #257 -> offsets [566]";
    assert false : "Decompilation failed at line #258 -> offsets [600]";
    assert false : "Decompilation failed at line #259 -> offsets [634]";
    assert false : "Decompilation failed at line #260 -> offsets [668]";
    assert false : "Decompilation failed at line #261 -> offsets [702]";
    assert false : "Decompilation failed at line #262 -> offsets [736]";
    assert false : "Decompilation failed at line #264 -> offsets [770]";
  }
  
  public static void enableCaching() {
    CACHE.get().enable();
  }
  
  public static void clearCache() {
    CACHE.get().disable();
  }
  
  public static class Cache {
    private boolean enabled;
    
    private final Long2IntLinkedOpenHashMap colorCache;
    
    private final Long2FloatLinkedOpenHashMap brightnessCache;
    
    private final LightCoordsUtil.BrightnessGetter cachedBrightnessGetter;
    
    public Cache() {
      this.colorCache = Util.make(() -> {
            Long2IntLinkedOpenHashMap map = new Long2IntLinkedOpenHashMap(100, 0.25F) {
                protected void rehash(int newN) {}
              };
            map.defaultReturnValue(Integer.MAX_VALUE);
            return map;
          });
      this.brightnessCache = Util.make(() -> {
            Long2FloatLinkedOpenHashMap map = new Long2FloatLinkedOpenHashMap(100, 0.25F) {
                protected void rehash(int newN) {}
              };
            map.defaultReturnValue(Float.NaN);
            return map;
          });
      this.cachedBrightnessGetter = ((level, pos) -> {
          long key = pos.asLong();
          int cached = this.colorCache.get(key);
          if (cached != Integer.MAX_VALUE)
            return cached; 
          int value = LightCoordsUtil.BrightnessGetter.DEFAULT.packedBrightness(level, pos);
          if (this.colorCache.size() == 100)
            this.colorCache.removeFirstInt(); 
          this.colorCache.put(key, value);
          return value;
        });
    }
    
    public void enable() {
      this.enabled = true;
    }
    
    public void disable() {
      this.enabled = false;
      this.colorCache.clear();
      this.brightnessCache.clear();
    }
    
    public int getLightCoords(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      return LightCoordsUtil.getLightCoords(this.enabled ? this.cachedBrightnessGetter : LightCoordsUtil.BrightnessGetter.DEFAULT, level, state, pos);
    }
    
    public float getShadeBrightness(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      long key = pos.asLong();
      if (this.enabled) {
        float cached = this.brightnessCache.get(key);
        if (!Float.isNaN(cached))
          return cached; 
      } 
      float brightness = state.getShadeBrightness(level, pos);
      if (this.enabled) {
        if (this.brightnessCache.size() == 100)
          this.brightnessCache.removeFirstFloat(); 
        this.brightnessCache.put(key, brightness);
      } 
      return brightness;
    }
  }
  
  private enum AmbientVertexRemap {
    DOWN(0, 1, 2, 3),
    UP(2, 3, 0, 1),
    NORTH(3, 0, 1, 2),
    SOUTH(0, 1, 2, 3),
    WEST(3, 0, 1, 2),
    EAST(1, 2, 3, 0);
    
    private static final AmbientVertexRemap[] BY_FACING = Util.<AmbientVertexRemap[]>make(new AmbientVertexRemap[6], map -> {
          map[Direction.DOWN.get3DDataValue()] = DOWN;
          map[Direction.UP.get3DDataValue()] = UP;
          map[Direction.NORTH.get3DDataValue()] = NORTH;
          map[Direction.SOUTH.get3DDataValue()] = SOUTH;
          map[Direction.WEST.get3DDataValue()] = WEST;
          map[Direction.EAST.get3DDataValue()] = EAST;
        });
    
    private final int vert0;
    
    private final int vert1;
    
    private final int vert2;
    
    private final int vert3;
    
    AmbientVertexRemap(int vert0, int vert1, int vert2, int vert3) {
      this.vert0 = vert0;
      this.vert1 = vert1;
      this.vert2 = vert2;
      this.vert3 = vert3;
    }
    
    public static AmbientVertexRemap fromFacing(Direction direction) {
      return BY_FACING[direction.get3DDataValue()];
    }
  }
  
  private enum SizeInfo {
    DOWN(0),
    UP(1),
    NORTH(2),
    SOUTH(3),
    WEST(4),
    EAST(5),
    FLIP_DOWN(6),
    FLIP_UP(7),
    FLIP_NORTH(8),
    FLIP_SOUTH(9),
    FLIP_WEST(10),
    FLIP_EAST(11);
    
    public static final int COUNT = (values()).length;
    
    private final int index;
    
    SizeInfo(int index) {
      this.index = index;
    }
  }
  
  private enum AdjacencyInfo {
    DOWN(new Direction[] { Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH }, 0.5F, true, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.SOUTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.SOUTH }),
    UP(new Direction[] { Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH }, 1.0F, true, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.SOUTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.SOUTH }),
    NORTH(new Direction[] { Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST }, 0.8F, true, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_WEST }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_EAST }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_EAST }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_WEST }),
    SOUTH(new Direction[] { Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP }, 0.8F, true, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.WEST }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_WEST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.WEST, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.WEST }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.EAST }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_EAST, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.EAST, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.EAST }),
    WEST(new Direction[] { Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH }, 0.6F, true, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.SOUTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.SOUTH }),
    EAST(new Direction[] { Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH }, 0.6F, true, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.SOUTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.FLIP_DOWN, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.DOWN, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.NORTH, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_NORTH, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.NORTH }, new BlockModelLighter.SizeInfo[] { BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.SOUTH, BlockModelLighter.SizeInfo.FLIP_UP, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.FLIP_SOUTH, BlockModelLighter.SizeInfo.UP, BlockModelLighter.SizeInfo.SOUTH });
    
    private static final AdjacencyInfo[] BY_FACING = Util.<AdjacencyInfo[]>make(new AdjacencyInfo[6], map -> {
          map[Direction.DOWN.get3DDataValue()] = DOWN;
          map[Direction.UP.get3DDataValue()] = UP;
          map[Direction.NORTH.get3DDataValue()] = NORTH;
          map[Direction.SOUTH.get3DDataValue()] = SOUTH;
          map[Direction.WEST.get3DDataValue()] = WEST;
          map[Direction.EAST.get3DDataValue()] = EAST;
        });
    
    private final Direction[] corners;
    
    private final boolean doNonCubicWeight;
    
    private final BlockModelLighter.SizeInfo[] vert0Weights;
    
    private final BlockModelLighter.SizeInfo[] vert1Weights;
    
    private final BlockModelLighter.SizeInfo[] vert2Weights;
    
    private final BlockModelLighter.SizeInfo[] vert3Weights;
    
    AdjacencyInfo(Direction[] corners, float shadeWeight, boolean doNonCubicWeight, BlockModelLighter.SizeInfo[] vert0Weights, BlockModelLighter.SizeInfo[] vert1Weights, BlockModelLighter.SizeInfo[] vert2Weights, BlockModelLighter.SizeInfo[] vert3Weights) {
      this.corners = corners;
      this.doNonCubicWeight = doNonCubicWeight;
      this.vert0Weights = vert0Weights;
      this.vert1Weights = vert1Weights;
      this.vert2Weights = vert2Weights;
      this.vert3Weights = vert3Weights;
    }
    
    public static AdjacencyInfo fromFacing(Direction direction) {
      return BY_FACING[direction.get3DDataValue()];
    }
  }
}
