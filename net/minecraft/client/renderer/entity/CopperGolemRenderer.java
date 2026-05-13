package net.minecraft.client.renderer.entity;

import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.model.animal.golem.CopperGolemModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.layers.BlockDecorationLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.CopperGolemOxidationLevels;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;

public class CopperGolemRenderer extends MobRenderer<CopperGolem, CopperGolemRenderState, CopperGolemModel> {
  public static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
  
  private final BlockModelResolver blockModelResolver;
  
  public CopperGolemRenderer(EntityRendererProvider.Context context) {
    super(context, new CopperGolemModel(context.bakeLayer(ModelLayers.COPPER_GOLEM)), 0.5F);
    this.blockModelResolver = context.getBlockModelResolver();
    addLayer(new LivingEntityEmissiveLayer<>(this, getEyeTextureLocationProvider(), (copperGolem, ageInTicks) -> 1.0F, new CopperGolemModel(context.bakeLayer(ModelLayers.COPPER_GOLEM)), RenderTypes::eyes, false));
    addLayer(new ItemInHandLayer<>(this));
    Objects.requireNonNull(this.model);
    addLayer(new BlockDecorationLayer<>(this, s -> s.blockOnAntenna, this.model::applyBlockOnAntennaTransform));
    addLayer(new CustomHeadLayer<>(this, context.getModelSet(), context.getPlayerSkinRenderCache()));
  }
  
  public Identifier getTextureLocation(CopperGolemRenderState state) {
    return CopperGolemOxidationLevels.getOxidationLevel(state.weathering).texture();
  }
  
  private static Function<CopperGolemRenderState, Identifier> getEyeTextureLocationProvider() {
    return renderState -> CopperGolemOxidationLevels.getOxidationLevel(renderState.weathering).eyeTexture();
  }
  
  public CopperGolemRenderState createRenderState() {
    return new CopperGolemRenderState();
  }
  
  public void extractRenderState(CopperGolem entity, CopperGolemRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
    state.weathering = entity.getWeatherState();
    state.copperGolemState = entity.getState();
    state.idleAnimationState.copyFrom(entity.getIdleAnimationState());
    state.interactionGetItem.copyFrom(entity.getInteractionGetItemAnimationState());
    state.interactionGetNoItem.copyFrom(entity.getInteractionGetNoItemAnimationState());
    state.interactionDropItem.copyFrom(entity.getInteractionDropItemAnimationState());
    state.interactionDropNoItem.copyFrom(entity.getInteractionDropNoItemAnimationState());
    ItemStack antennaItem = entity.getItemBySlot(CopperGolem.EQUIPMENT_SLOT_ANTENNA);
    Item item = antennaItem.getItem();
    if (item instanceof BlockItem) {
      BlockItem blockItem = (BlockItem)item;
      BlockItemStateProperties blockItemState = antennaItem.<BlockItemStateProperties>getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
      BlockState blockState = blockItemState.apply(blockItem.getBlock().defaultBlockState());
      this.blockModelResolver.update(state.blockOnAntenna, blockState, BLOCK_DISPLAY_CONTEXT);
    } else {
      state.blockOnAntenna.clear();
    } 
  }
}
