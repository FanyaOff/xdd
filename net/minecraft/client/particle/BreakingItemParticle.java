package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

public class BreakingItemParticle extends SingleQuadParticle {
  private final float uo;
  
  private final float vo;
  
  private final SingleQuadParticle.Layer layer;
  
  private BreakingItemParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, TextureAtlasSprite sprite) {
    this(level, x, y, z, sprite);
    this.xd *= 0.10000000149011612D;
    this.yd *= 0.10000000149011612D;
    this.zd *= 0.10000000149011612D;
    this.xd += xa;
    this.yd += ya;
    this.zd += za;
  }
  
  protected BreakingItemParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprite);
    this.gravity = 1.0F;
    this.quadSize /= 2.0F;
    this.uo = this.random.nextFloat() * 3.0F;
    this.vo = this.random.nextFloat() * 3.0F;
    this.layer = SingleQuadParticle.Layer.bySprite(sprite);
  }
  
  protected float getU0() {
    return this.sprite.getU((this.uo + 1.0F) / 4.0F);
  }
  
  protected float getU1() {
    return this.sprite.getU(this.uo / 4.0F);
  }
  
  protected float getV0() {
    return this.sprite.getV(this.vo / 4.0F);
  }
  
  protected float getV1() {
    return this.sprite.getV((this.vo + 1.0F) / 4.0F);
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return this.layer;
  }
  
  public static abstract class ItemParticleProvider<T extends ParticleOptions> implements ParticleProvider<T> {
    private final ItemStackRenderState scratchRenderState = new ItemStackRenderState();
    
    protected TextureAtlasSprite getSprite(ItemStackTemplate item, ClientLevel level, RandomSource random) {
      Minecraft.getInstance().getItemModelResolver().updateForTopItem(this.scratchRenderState, item.create(), ItemDisplayContext.GROUND, level, null, 0);
      Material.Baked material = this.scratchRenderState.pickParticleMaterial(random);
      return (material != null) ? material.sprite() : Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS).missingSprite();
    }
  }
  
  public static class Provider extends ItemParticleProvider<ItemParticleOption> {
    public Particle createParticle(ItemParticleOption options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new BreakingItemParticle(level, x, y, z, xAux, yAux, zAux, getSprite(options.getItem(), level, random));
    }
  }
  
  public static class SlimeProvider extends ItemParticleProvider<SimpleParticleType> {
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new BreakingItemParticle(level, x, y, z, getSprite(new ItemStackTemplate(Items.SLIME_BALL), level, random));
    }
  }
  
  public static class SulfurCubeProvider extends ItemParticleProvider<SimpleParticleType> {
    private final SpriteSet sprites;
    
    public SulfurCubeProvider(SpriteSet sprites) {
      this.sprites = sprites;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new BreakingItemParticle(level, x, y, z, this.sprites.first());
    }
  }
  
  public static class CobwebProvider extends ItemParticleProvider<SimpleParticleType> {
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new BreakingItemParticle(level, x, y, z, getSprite(new ItemStackTemplate(Items.COBWEB), level, random));
    }
  }
  
  public static class SnowballProvider extends ItemParticleProvider<SimpleParticleType> {
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      return new BreakingItemParticle(level, x, y, z, getSprite(new ItemStackTemplate(Items.SNOWBALL), level, random));
    }
  }
}
