package net.minecraft.client.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.util.SpecialDates;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CopperChestBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;

public class ChestRenderer<T extends BlockEntity & LidBlockEntity> implements BlockEntityRenderer<T, ChestRenderState> {
  public static final MultiblockChestResources<ModelLayerLocation> LAYERS = new MultiblockChestResources<>(ModelLayers.CHEST, ModelLayers.DOUBLE_CHEST_LEFT, ModelLayers.DOUBLE_CHEST_RIGHT);
  
  private static final Map<Direction, Transformation> TRANSFORMATIONS = Util.makeEnumMap(Direction.class, ChestRenderer::createModelTransformation);
  
  private final SpriteGetter sprites;
  
  private final MultiblockChestResources<ChestModel> models;
  
  private final boolean xmasTextures;
  
  public ChestRenderer(BlockEntityRendererProvider.Context context) {
    this.sprites = context.sprites();
    this.xmasTextures = xmasTextures();
    this.models = LAYERS.map(layer -> new ChestModel(context.bakeLayer(layer)));
  }
  
  public static boolean xmasTextures() {
    return SpecialDates.isExtendedChristmas();
  }
  
  public ChestRenderState createRenderState() {
    return new ChestRenderState();
  }
  
  public void extractRenderState(T blockEntity, ChestRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    assert false : "Decompilation failed at line #73 -> offsets [0]";
    assert false : "Decompilation failed at line #75 -> offsets [11]";
    assert false : "Decompilation failed at line #76 -> offsets [25]";
    assert false : "Decompilation failed at line #77 -> offsets [57]";
    assert false : "Decompilation failed at line #78 -> offsets [89]";
    assert false : "Decompilation failed at line #79 -> offsets [104]";
    assert false : "Decompilation failed at line #82 -> offsets [116]";
    assert false : "Decompilation failed at line #83 -> offsets [143]";
    assert false : "Decompilation failed at line #85 -> offsets [164]";
    assert false : "Decompilation failed at line #88 -> offsets [171]";
    assert false : "Decompilation failed at line #90 -> offsets [198]";
    assert false : "Decompilation failed at line #91 -> offsets [208]";
    assert false : "Decompilation failed at line #93 -> offsets [238]";
  }
  
  public void submit(ChestRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
    poseStack.pushPose();
    poseStack.mulPose(modelTransformation(state.facing));
    float open = state.open;
    open = 1.0F - open;
    open = 1.0F - open * open * open;
    SpriteId spriteId = Sheets.chooseSprite(state.material, state.type);
    ChestModel model = this.models.select(state.type);
    submitNodeCollector.submitModel(model, Float.valueOf(open), poseStack, state.lightCoords, OverlayTexture.NO_OVERLAY, -1, spriteId, this.sprites, 0, state.breakProgress);
    poseStack.popPose();
  }
  
  private static ChestRenderState.ChestMaterialType getChestMaterial(BlockEntity entity, boolean xmasTextures) {
    Block block = entity.getBlockState().getBlock();
    if (block instanceof CopperChestBlock) {
      CopperChestBlock copperChestBlock = (CopperChestBlock)block;
      switch (copperChestBlock.getState()) {
        default:
          throw new MatchException(null, null);
        case UNAFFECTED:
        
        case EXPOSED:
        
        case WEATHERED:
        
        case OXIDIZED:
          break;
      } 
      return 


        
        ChestRenderState.ChestMaterialType.COPPER_OXIDIZED;
    } 
    if (entity instanceof net.minecraft.world.level.block.entity.EnderChestBlockEntity)
      return ChestRenderState.ChestMaterialType.ENDER_CHEST; 
    if (xmasTextures)
      return ChestRenderState.ChestMaterialType.CHRISTMAS; 
    if (entity instanceof net.minecraft.world.level.block.entity.TrappedChestBlockEntity)
      return ChestRenderState.ChestMaterialType.TRAPPED; 
    return ChestRenderState.ChestMaterialType.REGULAR;
  }
  
  public static Transformation modelTransformation(Direction facing) {
    return TRANSFORMATIONS.get(facing);
  }
  
  private static Transformation createModelTransformation(Direction facing) {
    return new Transformation((Matrix4fc)new Matrix4f().rotationAround((Quaternionfc)Axis.YP.rotationDegrees(-facing.toYRot()), 0.5F, 0.0F, 0.5F));
  }
}
