package net.minecraft.client.renderer.block;

import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.resources.model.geometry.BakedQuad;

@FunctionalInterface
public interface BlockQuadOutput {
  void put(float paramFloat1, float paramFloat2, float paramFloat3, BakedQuad paramBakedQuad, QuadInstance paramQuadInstance);
}
