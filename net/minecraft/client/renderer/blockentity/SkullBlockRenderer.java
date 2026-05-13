package net.minecraft.client.renderer.blockentity;

import com.google.common.collect.Maps;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.skull.PiglinHeadModel;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public class SkullBlockRenderer implements BlockEntityRenderer<SkullBlockEntity, SkullBlockRenderState> {
  public static final WallAndGroundTransformations<Transformation> TRANSFORMATIONS = new WallAndGroundTransformations<>(SkullBlockRenderer::createWallTransformation, SkullBlockRenderer::createGroundTransformation, 16);
  
  private final Function<SkullBlock.Type, SkullModelBase> modelByType;
  
  private static final Map<SkullBlock.Type, Identifier> SKIN_BY_TYPE = Util.<Map<SkullBlock.Type, Identifier>>make(Maps.newHashMap(), map -> {
        map.put(SkullBlock.Types.SKELETON, Identifier.withDefaultNamespace("textures/entity/skeleton/skeleton.png"));
        map.put(SkullBlock.Types.WITHER_SKELETON, Identifier.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png"));
        map.put(SkullBlock.Types.ZOMBIE, Identifier.withDefaultNamespace("textures/entity/zombie/zombie.png"));
        map.put(SkullBlock.Types.CREEPER, Identifier.withDefaultNamespace("textures/entity/creeper/creeper.png"));
        map.put(SkullBlock.Types.DRAGON, Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png"));
        map.put(SkullBlock.Types.PIGLIN, Identifier.withDefaultNamespace("textures/entity/piglin/piglin.png"));
        map.put(SkullBlock.Types.PLAYER, DefaultPlayerSkin.getDefaultTexture());
      });
  
  private final PlayerSkinRenderCache playerSkinRenderCache;
  
  public static SkullModelBase createModel(EntityModelSet modelSet, SkullBlock.Type type) {
    if (type instanceof SkullBlock.Types) {
      SkullBlock.Types vanillaType = (SkullBlock.Types)type;
      switch (vanillaType) {
        default:
          throw new MatchException(null, null);
        case SKELETON:
        
        case WITHER_SKELETON:
        
        case PLAYER:
        
        case ZOMBIE:
        
        case CREEPER:
        
        case DRAGON:
        
        case PIGLIN:
          break;
      } 
      return 





        
        new PiglinHeadModel(modelSet.bakeLayer(ModelLayers.PIGLIN_HEAD));
    } 
    return null;
  }
  
  public SkullBlockRenderer(BlockEntityRendererProvider.Context context) {
    EntityModelSet modelSet = context.entityModelSet();
    this.playerSkinRenderCache = context.playerSkinRenderCache();
    this.modelByType = Util.memoize((Function<SkullBlock.Type, SkullModelBase>)(type -> createModel(modelSet, type)));
  }
  
  public SkullBlockRenderState createRenderState() {
    return new SkullBlockRenderState();
  }
  
  public void extractRenderState(SkullBlockEntity blockEntity, SkullBlockRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
    state.animationProgress = blockEntity.getAnimation(partialTicks);
    BlockState blockState = blockEntity.getBlockState();
    if (blockState.getBlock() instanceof WallSkullBlock) {
      Direction facing = (Direction)blockState.getValue(WallSkullBlock.FACING);
      state.transformation = TRANSFORMATIONS.wallTransformation(facing);
    } else {
      state.transformation = TRANSFORMATIONS.freeTransformations(((Integer)blockState.getValue(SkullBlock.ROTATION)).intValue());
    } 
    state.skullType = ((AbstractSkullBlock)blockState.getBlock()).getType();
    state.renderType = resolveSkullRenderType(state.skullType, blockEntity);
  }
  
  public void submit(SkullBlockRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    SkullModelBase model = this.modelByType.apply(state.skullType);
    poseStack.pushPose();
    poseStack.mulPose(state.transformation);
    submitSkull(state.animationProgress, poseStack, submitNodeCollector, state.lightCoords, model, state.renderType, 0, state.breakProgress);
    poseStack.popPose();
  }
  
  public static void submitSkull(float animationValue, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, SkullModelBase model, RenderType renderType, int outlineColor, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    SkullModelBase.State modelState = new SkullModelBase.State();
    modelState.animationPos = animationValue;
    submitNodeCollector.submitModel(model, modelState, poseStack, renderType, lightCoords, OverlayTexture.NO_OVERLAY, outlineColor, breakProgress);
  }
  
  private RenderType resolveSkullRenderType(SkullBlock.Type type, SkullBlockEntity entity) {
    if (type == SkullBlock.Types.PLAYER) {
      ResolvableProfile ownerProfile = entity.getOwnerProfile();
      if (ownerProfile != null)
        return this.playerSkinRenderCache.getOrDefault(ownerProfile).renderType(); 
    } 
    return getSkullRenderType(type, null);
  }
  
  public static RenderType getSkullRenderType(SkullBlock.Type type, Identifier texture) {
    return RenderTypes.entityCutoutZOffset((texture != null) ? texture : SKIN_BY_TYPE.get(type));
  }
  
  public static RenderType getPlayerSkinRenderType(Identifier texture) {
    return RenderTypes.entityTranslucent(texture);
  }
  
  private static Transformation createWallTransformation(Direction wallDirection) {
    float offset = 0.25F;
    return new Transformation(new Vector3f(0.5F - 
          (float)wallDirection.getStepX() * 0.25F, 0.25F, 0.5F - (float)wallDirection.getStepZ() * 0.25F), (Quaternionfc)
        Axis.YP.rotationDegrees(-wallDirection.getOpposite().toYRot()), new Vector3f(-1.0F, -1.0F, 1.0F), null);
  }
  
  private static Transformation createGroundTransformation(int segment) {
    return new Transformation((Matrix4fc)new Matrix4f()
        .translation(0.5F, 0.0F, 0.5F)
        .rotate((Quaternionfc)Axis.YP.rotationDegrees(-RotationSegment.convertToDegrees(segment)))
        .scale(-1.0F, -1.0F, 1.0F));
  }
}
