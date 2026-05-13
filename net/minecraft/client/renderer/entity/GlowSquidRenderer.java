package net.minecraft.client.renderer.entity;

import net.minecraft.client.model.animal.squid.SquidModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.SquidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.squid.GlowSquid;

public class GlowSquidRenderer extends SquidRenderer<GlowSquid> {
  private static final Identifier GLOW_SQUID_LOCATION = Identifier.withDefaultNamespace("textures/entity/squid/glow_squid.png");
  
  private static final Identifier GLOW_SQUID_BABY_LOCATION = Identifier.withDefaultNamespace("textures/entity/squid/glow_squid_baby.png");
  
  public GlowSquidRenderer(EntityRendererProvider.Context context, SquidModel model, SquidModel babyModel) {
    super(context, model, babyModel);
  }
  
  public Identifier getTextureLocation(SquidRenderState state) {
    return state.isBaby ? GLOW_SQUID_BABY_LOCATION : GLOW_SQUID_LOCATION;
  }
  
  protected int getBlockLightLevel(GlowSquid entity, BlockPos blockPos) {
    int glowLightLevel = (int)Mth.clampedLerp(1.0F - (float)entity.getDarkTicksRemaining() / 10.0F, 0.0F, 15.0F);
    if (glowLightLevel == 15)
      return 15; 
    return Math.max(glowLightLevel, super.getBlockLightLevel(entity, blockPos));
  }
}
