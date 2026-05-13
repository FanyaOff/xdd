package net.minecraft.client.renderer.entity;

public interface RenderLayerParent<S extends net.minecraft.client.renderer.entity.state.EntityRenderState, M extends net.minecraft.client.model.EntityModel<? super S>> {
  M getModel();
}
