package net.minecraft.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.HumanoidArm;

public interface ArmedModel<T extends net.minecraft.client.renderer.entity.state.EntityRenderState> {
  void translateToHand(T paramT, HumanoidArm paramHumanoidArm, PoseStack paramPoseStack);
}
