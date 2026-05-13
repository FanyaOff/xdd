package net.minecraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public interface SubmitNodeCollector extends OrderedSubmitNodeCollector {
  OrderedSubmitNodeCollector order(int paramInt);
  
  public static interface CustomGeometryRenderer {
    void render(PoseStack.Pose param1Pose, VertexConsumer param1VertexConsumer);
  }
}
