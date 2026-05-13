package net.minecraft.client.renderer.chunk;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public enum ChunkSectionLayerGroup {
  OPAQUE(new ChunkSectionLayer[] { ChunkSectionLayer.SOLID, ChunkSectionLayer.CUTOUT }),
  TRANSLUCENT(new ChunkSectionLayer[] { ChunkSectionLayer.TRANSLUCENT });
  
  private final String label;
  
  private final ChunkSectionLayer[] layers;
  
  ChunkSectionLayerGroup(ChunkSectionLayer... layers) {
    this.layers = layers;
    this.label = toString().toLowerCase(Locale.ROOT);
  }
  
  public String label() {
    return this.label;
  }
  
  public ChunkSectionLayer[] layers() {
    return this.layers;
  }
  
  public RenderTarget outputTarget() {
    Minecraft minecraft = Minecraft.getInstance();
    switch (ordinal()) {
      case 1:
      
      default:
        break;
    } 
    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
    return (renderTarget != null) ? renderTarget : minecraft.gameRenderer.mainRenderTarget();
  }
}
