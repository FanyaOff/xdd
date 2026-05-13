package net.minecraft.client.renderer.fog;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.DarknessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import net.minecraft.client.renderer.fog.environment.PowderedSnowFogEnvironment;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.system.MemoryStack;

public class FogRenderer implements AutoCloseable {
  public static final int FOG_UBO_SIZE = new Std140SizeCalculator()
    .putVec4()
    .putFloat()
    .putFloat()
    .putFloat()
    .putFloat()
    .putFloat()
    .putFloat()
    .get();
  
  public enum FogMode {
    NONE, WORLD;
  }
  
  private static final List<FogEnvironment> FOG_ENVIRONMENTS = Lists.newArrayList(new FogEnvironment[] { new LavaFogEnvironment(), new PowderedSnowFogEnvironment(), new BlindnessFogEnvironment(), new DarknessFogEnvironment(), new WaterFogEnvironment(), new AtmosphericFogEnvironment() });
  
  private static boolean fogEnabled = true;
  
  private final GpuBuffer emptyBuffer;
  
  private final MappableRingBuffer regularBuffer;
  
  public FogRenderer() {
    GpuDevice device = RenderSystem.getDevice();
    this.regularBuffer = new MappableRingBuffer(() -> "Fog UBO", 130, FOG_UBO_SIZE);
    try (MemoryStack stack = MemoryStack.stackPush()) {
      ByteBuffer buffer = stack.malloc(FOG_UBO_SIZE);
      updateBuffer(buffer, 0, new Vector4f(0.0F), Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE);
      this.emptyBuffer = device.createBuffer(() -> "Empty fog", 128, buffer.flip());
    } 
    RenderSystem.setShaderFog(getBuffer(FogMode.NONE));
  }
  
  public void close() {
    this.emptyBuffer.close();
    this.regularBuffer.close();
  }
  
  public void endFrame() {
    this.regularBuffer.rotate();
  }
  
  public GpuBufferSlice getBuffer(FogMode mode) {
    if (!fogEnabled)
      return this.emptyBuffer.slice(0L, (long)FOG_UBO_SIZE); 
    switch (mode.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    return 
      
      this.regularBuffer.currentBuffer().slice(0L, (long)FOG_UBO_SIZE);
  }
  
  private void computeFogColor(Camera camera, float partialTicks, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f dest) {
    assert false : "Decompilation failed at line #100 -> offsets [0]";
    assert false : "Decompilation failed at line #101 -> offsets [7]";
    assert false : "Decompilation failed at line #103 -> offsets [13]";
    assert false : "Decompilation failed at line #104 -> offsets [16]";
    assert false : "Decompilation failed at line #105 -> offsets [19]";
    assert false : "Decompilation failed at line #106 -> offsets [51]";
    assert false : "Decompilation failed at line #107 -> offsets [63]";
    assert false : "Decompilation failed at line #108 -> offsets [76]";
    assert false : "Decompilation failed at line #110 -> offsets [80]";
    assert false : "Decompilation failed at line #111 -> offsets [93]";
    assert false : "Decompilation failed at line #114 -> offsets [97]";
    assert false : "Decompilation failed at line #116 -> offsets [100]";
    assert false : "Decompilation failed at line #117 -> offsets [105]";
    assert false : "Decompilation failed at line #120 -> offsets [115]";
    assert false : "Decompilation failed at line #122 -> offsets [127]";
    assert false : "Decompilation failed at line #123 -> offsets [136]";
    assert false : "Decompilation failed at line #124 -> offsets [163]";
    assert false : "Decompilation failed at line #125 -> offsets [168]";
    assert false : "Decompilation failed at line #126 -> offsets [175]";
    assert false : "Decompilation failed at line #129 -> offsets [187]";
    assert false : "Decompilation failed at line #130 -> offsets [194]";
    assert false : "Decompilation failed at line #131 -> offsets [201]";
    assert false : "Decompilation failed at line #133 -> offsets [208]";
    assert false : "Decompilation failed at line #134 -> offsets [231]";
    assert false : "Decompilation failed at line #135 -> offsets [240]";
    assert false : "Decompilation failed at line #136 -> offsets [247]";
    assert false : "Decompilation failed at line #137 -> offsets [254]";
    assert false : "Decompilation failed at line #140 -> offsets [261]";
    assert false : "Decompilation failed at line #141 -> offsets [268]";
    assert false : "Decompilation failed at line #142 -> offsets [282]";
    assert false : "Decompilation failed at line #143 -> offsets [296]";
    assert false : "Decompilation failed at line #147 -> offsets [310]";
    assert false : "Decompilation failed at line #148 -> offsets [318]";
    assert false : "Decompilation failed at line #149 -> offsets [333]";
    assert false : "Decompilation failed at line #151 -> offsets [343]";
    assert false : "Decompilation failed at line #153 -> offsets [349]";
    assert false : "Decompilation failed at line #154 -> offsets [386]";
    assert false : "Decompilation failed at line #156 -> offsets [397]";
    assert false : "Decompilation failed at line #159 -> offsets [400]";
    assert false : "Decompilation failed at line #161 -> offsets [421]";
    assert false : "Decompilation failed at line #162 -> offsets [435]";
    assert false : "Decompilation failed at line #163 -> offsets [448]";
    assert false : "Decompilation failed at line #166 -> offsets [454]";
    assert false : "Decompilation failed at line #167 -> offsets [471]";
    assert false : "Decompilation failed at line #169 -> offsets [485]";
    assert false : "Decompilation failed at line #170 -> offsets [502]";
    assert false : "Decompilation failed at line #172 -> offsets [516]";
    assert false : "Decompilation failed at line #173 -> offsets [533]";
    assert false : "Decompilation failed at line #176 -> offsets [547]";
    assert false : "Decompilation failed at line #177 -> offsets [560]";
  }
  
  public static boolean toggleFog() {
    return fogEnabled = !fogEnabled;
  }
  
  public FogData setupFog(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darkenWorldAmount, ClientLevel level) {
    float partialTickTime = deltaTracker.getGameTimeDeltaPartialTick(false);
    float renderDistanceInBlocks = (float)(renderDistanceInChunks * 16);
    FogType fogType = getFogType(camera);
    Entity entity = camera.entity();
    FogData fog = new FogData();
    computeFogColor(camera, partialTickTime, level, renderDistanceInChunks, darkenWorldAmount, fog.color);
    for (FogEnvironment fogEnvironment : FOG_ENVIRONMENTS) {
      if (fogEnvironment.isApplicable(fogType, entity)) {
        fogEnvironment.setupFog(fog, camera, level, renderDistanceInBlocks, deltaTracker);
        break;
      } 
    } 
    float renderDistanceFogSpan = Mth.clamp(renderDistanceInBlocks / 10.0F, 4.0F, 64.0F);
    fog.renderDistanceStart = renderDistanceInBlocks - renderDistanceFogSpan;
    fog.renderDistanceEnd = renderDistanceInBlocks;
    return fog;
  }
  
  public void updateBuffer(FogData fog) {
    try (GpuBufferSlice.MappedView view = this.regularBuffer.currentBuffer().map(false, true)) {
      updateBuffer(view.data(), 0, fog.color, fog.environmentalStart, fog.environmentalEnd, fog.renderDistanceStart, fog.renderDistanceEnd, fog.skyEnd, fog.cloudEnd);
    } 
  }
  
  private FogType getFogType(Camera camera) {
    FogType blockFogType = camera.getFluidInCamera();
    if (blockFogType == FogType.NONE)
      return FogType.ATMOSPHERIC; 
    return blockFogType;
  }
  
  private void updateBuffer(ByteBuffer byteBuffer, int offset, Vector4f fogColor, float environmentalStart, float environmentalEnd, float renderDistanceStart, float renderDistanceEnd, float skyEnd, float endClouds) {
    byteBuffer.position(offset);
    Std140Builder.intoBuffer(byteBuffer)
      .putVec4((Vector4fc)fogColor)
      .putFloat(environmentalStart)
      .putFloat(environmentalEnd)
      .putFloat(renderDistanceStart)
      .putFloat(renderDistanceEnd)
      .putFloat(skyEnd)
      .putFloat(endClouds);
  }
}
