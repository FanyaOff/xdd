package net.minecraft.client.renderer.entity;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class EntityRenderDispatcher implements ResourceManagerReloadListener {
  private Map<EntityType<?>, EntityRenderer<?, ?>> renderers = (Map<EntityType<?>, EntityRenderer<?, ?>>)ImmutableMap.of();
  
  private Map<PlayerModelType, AvatarRenderer<AbstractClientPlayer>> playerRenderers = Map.of();
  
  private Map<PlayerModelType, AvatarRenderer<ClientMannequin>> mannequinRenderers = Map.of();
  
  public final TextureManager textureManager;
  
  public Camera camera;
  
  public Entity crosshairPickEntity;
  
  private final BlockModelResolver blockModelResolver;
  
  private final ItemModelResolver itemModelResolver;
  
  private final MapRenderer mapRenderer;
  
  private final ItemInHandRenderer itemInHandRenderer;
  
  private final AtlasManager atlasManager;
  
  private final Font font;
  
  public final Options options;
  
  private final Supplier<EntityModelSet> entityModels;
  
  private final EquipmentAssetManager equipmentAssets;
  
  private final PlayerSkinRenderCache playerSkinRenderCache;
  
  public <E extends Entity> int getPackedLightCoords(E entity, float partialTickTime) {
    return getRenderer(entity).getPackedLightCoords(entity, partialTickTime);
  }
  
  public EntityRenderDispatcher(Minecraft minecraft, TextureManager textureManager, BlockModelResolver blockModelResolver, ItemModelResolver itemModelResolver, MapRenderer mapRenderer, AtlasManager atlasManager, Font font, Options options, Supplier<EntityModelSet> entityModels, EquipmentAssetManager equipmentAssets, PlayerSkinRenderCache playerSkinRenderCache) {
    this.textureManager = textureManager;
    this.blockModelResolver = blockModelResolver;
    this.itemModelResolver = itemModelResolver;
    this.mapRenderer = mapRenderer;
    this.atlasManager = atlasManager;
    this.playerSkinRenderCache = playerSkinRenderCache;
    this.itemInHandRenderer = new ItemInHandRenderer(minecraft, this, itemModelResolver);
    this.font = font;
    this.options = options;
    this.entityModels = entityModels;
    this.equipmentAssets = equipmentAssets;
  }
  
  public <T extends Entity> EntityRenderer<? super T, ?> getRenderer(T entity) {
    assert false : "Decompilation failed at line #83 -> offsets [0, 98]";
    assert false : "Decompilation failed at line #84 -> offsets [44]";
    assert false : "Decompilation failed at line #85 -> offsets [63]";
    assert false : "Decompilation failed at line #86 -> offsets [82]";
  }
  
  public AvatarRenderer<AbstractClientPlayer> getPlayerRenderer(AbstractClientPlayer player) {
    return getAvatarRenderer(this.playerRenderers, player);
  }
  
  private <T extends Avatar & ClientAvatarEntity> AvatarRenderer<T> getAvatarRenderer(Map<PlayerModelType, AvatarRenderer<T>> renderers, T entity) {
    PlayerModelType model = ((ClientAvatarEntity)entity).getSkin().model();
    AvatarRenderer<T> playerRenderer = renderers.get(model);
    if (playerRenderer != null)
      return playerRenderer; 
    return renderers.get(PlayerModelType.WIDE);
  }
  
  public <S extends EntityRenderState> EntityRenderer<?, ? super S> getRenderer(S entityRenderState) {
    if (entityRenderState instanceof AvatarRenderState) {
      AvatarRenderState player = (AvatarRenderState)entityRenderState;
      PlayerModelType model = player.skin.model();
      EntityRenderer<? extends Avatar, ?> playerRenderer = this.playerRenderers.get(model);
      if (playerRenderer != null)
        return (EntityRenderer)playerRenderer; 
      return (EntityRenderer<?, ? super S>)this.playerRenderers.get(PlayerModelType.WIDE);
    } 
    return (EntityRenderer<?, ? super S>)this.renderers.get(entityRenderState.entityType);
  }
  
  public void prepare(Camera camera, Entity crosshairPickEntity) {
    this.camera = camera;
    this.crosshairPickEntity = crosshairPickEntity;
  }
  
  public <E extends Entity> boolean shouldRender(E entity, Frustum culler, double camX, double camY, double camZ) {
    EntityRenderer<? super E, ?> renderer = getRenderer(entity);
    return renderer.shouldRender(entity, culler, camX, camY, camZ);
  }
  
  public <E extends Entity> EntityRenderState extractEntity(E entity, float partialTicks) {
    EntityRenderer<? super E, ?> renderer = getRenderer(entity);
    try {
      return (EntityRenderState)renderer.createRenderState(entity, partialTicks);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Extracting render state for an entity in world");
      CrashReportCategory entityCat = report.addCategory("Entity being extracted");
      entity.fillCrashReportCategory(entityCat);
      CrashReportCategory rendererCategory = fillRendererDetails((EntityRenderer)renderer, report);
      rendererCategory.setDetail("Delta", Float.valueOf(partialTicks));
      throw new ReportedException(report);
    } 
  }
  
  public <S extends EntityRenderState> void submit(S renderState, CameraRenderState camera, double x, double y, double z, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
    EntityRenderer<?, ? super S> renderer = getRenderer(renderState);
    try {
      Vec3 pos = renderer.getRenderOffset(renderState);
      double relativeX = x + pos.x();
      double relativeY = y + pos.y();
      double relativeZ = z + pos.z();
      poseStack.pushPose();
      poseStack.translate(relativeX, relativeY, relativeZ);
      renderer.submit(renderState, poseStack, submitNodeCollector, camera);
      if (renderState.displayFireAnimation)
        submitNodeCollector.submitFlame(poseStack, renderState, Mth.rotationAroundAxis(Mth.Y_AXIS, camera.orientation, new Quaternionf())); 
      if (renderState instanceof AvatarRenderState)
        poseStack.translate(-pos.x(), -pos.y(), -pos.z()); 
      if (!renderState.shadowPieces.isEmpty())
        submitNodeCollector.submitShadow(poseStack, renderState.shadowRadius, renderState.shadowPieces); 
      if (!(renderState instanceof AvatarRenderState))
        poseStack.translate(-pos.x(), -pos.y(), -pos.z()); 
      poseStack.popPose();
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Rendering entity in world");
      CrashReportCategory entityCat = report.addCategory("EntityRenderState being rendered");
      renderState.fillCrashReportCategory(entityCat);
      fillRendererDetails(renderer, report);
      throw new ReportedException(report);
    } 
  }
  
  private <S extends EntityRenderState> CrashReportCategory fillRendererDetails(EntityRenderer<?, S> renderer, CrashReport report) {
    CrashReportCategory category = report.addCategory("Renderer details");
    category.setDetail("Assigned renderer", renderer);
    return category;
  }
  
  public void resetCamera() {
    this.camera = null;
  }
  
  public double distanceToSqr(Entity entity) {
    return this.camera.position().distanceToSqr(entity.position());
  }
  
  public ItemInHandRenderer getItemInHandRenderer() {
    return this.itemInHandRenderer;
  }
  
  public void onResourceManagerReload(ResourceManager resourceManager) {
    EntityRendererProvider.Context context = new EntityRendererProvider.Context(this, this.blockModelResolver, this.itemModelResolver, this.mapRenderer, resourceManager, this.entityModels.get(), this.equipmentAssets, this.atlasManager, this.font, this.playerSkinRenderCache);
    this.renderers = EntityRenderers.createEntityRenderers(context);
    this.playerRenderers = EntityRenderers.createAvatarRenderers(context);
    this.mannequinRenderers = EntityRenderers.createAvatarRenderers(context);
  }
}
