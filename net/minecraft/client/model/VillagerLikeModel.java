package net.minecraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;

public interface VillagerLikeModel<T extends net.minecraft.client.renderer.entity.state.EntityRenderState> {
  void translateToArms(T paramT, PoseStack paramPoseStack);
}
