package net.minecraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

public interface BlockEntityRenderer<T extends net.minecraft.world.level.block.entity.BlockEntity, S extends BlockEntityRenderState> {
  S createRenderState();
  
  default void extractRenderState(T blockEntity, S state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);
  }
  
  void submit(S paramS, PoseStack paramPoseStack, SubmitNodeCollector paramSubmitNodeCollector, CameraRenderState paramCameraRenderState);
  
  default boolean shouldRenderOffScreen() {
    return false;
  }
  
  default int getViewDistance() {
    return 64;
  }
  
  default boolean shouldRender(T blockEntity, Vec3 cameraPosition) {
    return Vec3.atCenterOf(blockEntity.getBlockPos()).closerThan(cameraPosition, (double)getViewDistance());
  }
}
