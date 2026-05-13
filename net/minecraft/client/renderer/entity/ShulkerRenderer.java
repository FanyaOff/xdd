package net.minecraft.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import java.util.function.UnaryOperator;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.shulker.ShulkerModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ShulkerRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionfc;

public class ShulkerRenderer extends MobRenderer<Shulker, ShulkerRenderState, ShulkerModel> {
  private static final Identifier DEFAULT_TEXTURE_LOCATION = Sheets.DEFAULT_SHULKER_TEXTURE_LOCATION.texture().withPath((UnaryOperator<String>)(path -> "textures/" + path + ".png"));
  
  private static final Identifier[] TEXTURE_LOCATION = (Identifier[])Sheets.SHULKER_TEXTURE_LOCATION.stream().map(location -> location.texture().withPath((UnaryOperator<String>)(path -> "textures/" + path + ".png"))).toArray(x$0 -> new Identifier[x$0]);
  
  public ShulkerRenderer(EntityRendererProvider.Context context) {
    super(context, new ShulkerModel(context.bakeLayer(ModelLayers.SHULKER)), 0.0F);
  }
  
  public Vec3 getRenderOffset(ShulkerRenderState state) {
    return state.renderOffset;
  }
  
  public boolean shouldRender(Shulker entity, Frustum culler, double camX, double camY, double camZ) {
    if (super.shouldRender(entity, culler, camX, camY, camZ))
      return true; 
    Vec3 startPos = entity.getRenderPosition(0.0F);
    if (startPos == null)
      return false; 
    EntityType<?> type = entity.getType();
    float halfHeight = type.getHeight() / 2.0F;
    float halfWidth = type.getWidth() / 2.0F;
    Vec3 targetPos = Vec3.atBottomCenterOf(entity.blockPosition());
    return culler.isVisible(new AABB(startPos.x, startPos.y + (double)halfHeight, startPos.z, targetPos.x, targetPos.y + (double)halfHeight, targetPos.z).inflate((double)halfWidth, (double)halfHeight, (double)halfWidth));
  }
  
  public Identifier getTextureLocation(ShulkerRenderState state) {
    return getTextureLocation(state.color);
  }
  
  public ShulkerRenderState createRenderState() {
    return new ShulkerRenderState();
  }
  
  public void extractRenderState(Shulker entity, ShulkerRenderState state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.renderOffset = Objects.<Vec3>requireNonNullElse(entity.getRenderPosition(partialTicks), Vec3.ZERO);
    state.color = entity.getColor();
    state.peekAmount = entity.getClientPeekAmount(partialTicks);
    state.yHeadRot = entity.yHeadRot;
    state.yBodyRot = entity.yBodyRot;
    state.attachFace = entity.getAttachFace();
  }
  
  public static Identifier getTextureLocation(DyeColor color) {
    if (color == null)
      return DEFAULT_TEXTURE_LOCATION; 
    return TEXTURE_LOCATION[color.getId()];
  }
  
  protected void setupRotations(ShulkerRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
    super.setupRotations(state, poseStack, bodyRot + 180.0F, entityScale);
    poseStack.rotateAround((Quaternionfc)state.attachFace.getOpposite().getRotation(), 0.0F, 0.5F, 0.0F);
  }
}
