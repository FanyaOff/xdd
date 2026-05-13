package net.minecraft.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public class DripParticle extends SingleQuadParticle {
  private final Fluid type;
  
  protected boolean isGlowing;
  
  private static class DripHangParticle extends DripParticle {
    private final ParticleOptions fallingParticle;
    
    private DripHangParticle(ClientLevel level, double x, double y, double z, Fluid type, ParticleOptions fallingParticle, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, sprite);
      this.fallingParticle = fallingParticle;
      this.gravity *= 0.02F;
      this.lifetime = 40;
    }
    
    protected void preMoveUpdate() {
      if (this.lifetime-- <= 0) {
        remove();
        this.level.addParticle(this.fallingParticle, this.x, this.y, this.z, this.xd, this.yd, this.zd);
      } 
    }
    
    protected void postMoveUpdate() {
      this.xd *= 0.02D;
      this.yd *= 0.02D;
      this.zd *= 0.02D;
    }
  }
  
  private static class CoolingDripHangParticle extends DripHangParticle {
    private CoolingDripHangParticle(ClientLevel level, double x, double y, double z, Fluid type, ParticleOptions fallingParticle, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, fallingParticle, sprite);
    }
    
    protected void preMoveUpdate() {
      this.rCol = 1.0F;
      this.gCol = 16.0F / (float)(40 - this.lifetime + 16);
      this.bCol = 4.0F / (float)(40 - this.lifetime + 8);
      super.preMoveUpdate();
    }
  }
  
  private static class FallAndLandParticle extends FallingParticle {
    protected final ParticleOptions landParticle;
    
    private FallAndLandParticle(ClientLevel level, double x, double y, double z, Fluid type, ParticleOptions landParticle, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, sprite);
      this.lifetime = (int)(64.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
      this.landParticle = landParticle;
    }
    
    protected void postMoveUpdate() {
      if (this.onGround) {
        remove();
        this.level.addParticle(this.landParticle, this.x, this.y, this.z, 0.0D, 0.0D, 0.0D);
      } 
    }
  }
  
  private static class HoneyFallAndLandParticle extends FallAndLandParticle {
    private HoneyFallAndLandParticle(ClientLevel level, double x, double y, double z, Fluid type, ParticleOptions landParticle, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, landParticle, sprite);
    }
    
    protected void postMoveUpdate() {
      if (this.onGround) {
        remove();
        this.level.addParticle(this.landParticle, this.x, this.y, this.z, 0.0D, 0.0D, 0.0D);
        float volume = Mth.randomBetween(this.random, 0.3F, 1.0F);
        this.level.playLocalSound(this.x, this.y, this.z, SoundEvents.BEEHIVE_DRIP, SoundSource.BLOCKS, volume, 1.0F, false);
      } 
    }
  }
  
  private static class DripstoneFallAndLandParticle extends FallAndLandParticle {
    private DripstoneFallAndLandParticle(ClientLevel level, double x, double y, double z, Fluid type, ParticleOptions landParticle, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, landParticle, sprite);
    }
    
    protected void postMoveUpdate() {
      if (this.onGround) {
        remove();
        this.level.addParticle(this.landParticle, this.x, this.y, this.z, 0.0D, 0.0D, 0.0D);
        SoundEvent sound = (getType() == Fluids.LAVA) ? SoundEvents.POINTED_DRIPSTONE_DRIP_LAVA : SoundEvents.POINTED_DRIPSTONE_DRIP_WATER;
        float volume = Mth.randomBetween(this.random, 0.3F, 1.0F);
        this.level.playLocalSound(this.x, this.y, this.z, sound, SoundSource.BLOCKS, volume, 1.0F, false);
      } 
    }
  }
  
  private static class FallingParticle extends DripParticle {
    private FallingParticle(ClientLevel level, double x, double y, double z, Fluid type, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, sprite);
    }
    
    protected void postMoveUpdate() {
      if (this.onGround)
        remove(); 
    }
  }
  
  private static class DripLandParticle extends DripParticle {
    private DripLandParticle(ClientLevel level, double x, double y, double z, Fluid type, TextureAtlasSprite sprite) {
      super(level, x, y, z, type, sprite);
      this.lifetime = (int)(16.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
    }
  }
  
  private DripParticle(ClientLevel level, double x, double y, double z, Fluid type, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    setSize(0.01F, 0.01F);
    this.gravity = 0.06F;
    this.type = type;
  }
  
  protected Fluid getType() {
    return this.type;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public int getLightCoords(float a) {
    if (this.isGlowing)
      return LightCoordsUtil.withBlock(super.getLightCoords(a), 15); 
    return super.getLightCoords(a);
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    preMoveUpdate();
    if (this.removed)
      return; 
    this.yd -= (double)this.gravity;
    move(this.xd, this.yd, this.zd);
    postMoveUpdate();
    if (this.removed)
      return; 
    this.xd *= 0.9800000190734863D;
    this.yd *= 0.9800000190734863D;
    this.zd *= 0.9800000190734863D;
    if (this.type == Fluids.EMPTY)
      return; 
    BlockPos pos = BlockPos.containing(this.x, this.y, this.z);
    FluidState fluidState = this.level.getFluidState(pos);
    if (fluidState.is(this.type) && 
      this.y < (double)((float)pos.getY() + fluidState.getHeight(this.level, pos)))
      remove(); 
  }
  
  protected void preMoveUpdate() {
    if (this.lifetime-- <= 0)
      remove(); 
  }
  
  protected void postMoveUpdate() {}
  
  public static class WaterHangProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public WaterHangProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripHangParticle(level, x, y, z, Fluids.WATER, ParticleTypes.FALLING_WATER, this.sprite.get(random));
      particle.setColor(0.2F, 0.3F, 1.0F);
      return particle;
    }
  }
  
  public static class WaterFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public WaterFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.FallAndLandParticle(level, x, y, z, Fluids.WATER, ParticleTypes.SPLASH, this.sprite.get(random));
      particle.setColor(0.2F, 0.3F, 1.0F);
      return particle;
    }
  }
  
  public static class LavaHangProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public LavaHangProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle.CoolingDripHangParticle particle = new DripParticle.CoolingDripHangParticle(level, x, y, z, Fluids.LAVA, ParticleTypes.FALLING_LAVA, this.sprite.get(random));
      return particle;
    }
  }
  
  public static class LavaFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public LavaFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.FallAndLandParticle(level, x, y, z, Fluids.LAVA, ParticleTypes.LANDING_LAVA, this.sprite.get(random));
      particle.setColor(1.0F, 0.2857143F, 0.083333336F);
      return particle;
    }
  }
  
  public static class LavaLandProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public LavaLandProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripLandParticle(level, x, y, z, Fluids.LAVA, this.sprite.get(random));
      particle.setColor(1.0F, 0.2857143F, 0.083333336F);
      return particle;
    }
  }
  
  public static class HoneyHangProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public HoneyHangProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle.DripHangParticle particle = new DripParticle.DripHangParticle(level, x, y, z, Fluids.EMPTY, ParticleTypes.FALLING_HONEY, this.sprite.get(random));
      particle.gravity *= 0.01F;
      particle.lifetime = 100;
      particle.setColor(0.622F, 0.508F, 0.082F);
      return particle;
    }
  }
  
  public static class HoneyFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public HoneyFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.HoneyFallAndLandParticle(level, x, y, z, Fluids.EMPTY, ParticleTypes.LANDING_HONEY, this.sprite.get(random));
      particle.gravity = 0.01F;
      particle.setColor(0.582F, 0.448F, 0.082F);
      return particle;
    }
  }
  
  public static class HoneyLandProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public HoneyLandProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripLandParticle(level, x, y, z, Fluids.EMPTY, this.sprite.get(random));
      particle.lifetime = (int)(128.0D / ((double)random.nextFloat() * 0.8D + 0.2D));
      particle.setColor(0.522F, 0.408F, 0.082F);
      return particle;
    }
  }
  
  public static class DripstoneWaterHangProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public DripstoneWaterHangProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripHangParticle(level, x, y, z, Fluids.WATER, ParticleTypes.FALLING_DRIPSTONE_WATER, this.sprite.get(random));
      particle.setColor(0.2F, 0.3F, 1.0F);
      return particle;
    }
  }
  
  public static class DripstoneWaterFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public DripstoneWaterFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripstoneFallAndLandParticle(level, x, y, z, Fluids.WATER, ParticleTypes.SPLASH, this.sprite.get(random));
      particle.setColor(0.2F, 0.3F, 1.0F);
      return particle;
    }
  }
  
  public static class DripstoneLavaHangProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public DripstoneLavaHangProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle.CoolingDripHangParticle particle = new DripParticle.CoolingDripHangParticle(level, x, y, z, Fluids.LAVA, ParticleTypes.FALLING_DRIPSTONE_LAVA, this.sprite.get(random));
      return particle;
    }
  }
  
  public static class DripstoneLavaFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public DripstoneLavaFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripstoneFallAndLandParticle(level, x, y, z, Fluids.LAVA, ParticleTypes.LANDING_LAVA, this.sprite.get(random));
      particle.setColor(1.0F, 0.2857143F, 0.083333336F);
      return particle;
    }
  }
  
  public static class NectarFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public NectarFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.FallingParticle(level, x, y, z, Fluids.EMPTY, this.sprite.get(random));
      particle.lifetime = (int)(16.0D / ((double)random.nextFloat() * 0.8D + 0.2D));
      particle.gravity = 0.007F;
      particle.setColor(0.92F, 0.782F, 0.72F);
      return particle;
    }
  }
  
  public static class SporeBlossomFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public SporeBlossomFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.FallingParticle(level, x, y, z, Fluids.EMPTY, this.sprite.get(random));
      particle.lifetime = (int)(64.0F / Mth.randomBetween(particle.random, 0.1F, 0.9F));
      particle.gravity = 0.005F;
      particle.setColor(0.32F, 0.5F, 0.22F);
      return particle;
    }
  }
  
  public static class ObsidianTearHangProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public ObsidianTearHangProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle.DripHangParticle particle = new DripParticle.DripHangParticle(level, x, y, z, Fluids.EMPTY, ParticleTypes.FALLING_OBSIDIAN_TEAR, this.sprite.get(random));
      particle.isGlowing = true;
      particle.gravity *= 0.01F;
      particle.lifetime = 100;
      particle.setColor(0.51171875F, 0.03125F, 0.890625F);
      return particle;
    }
  }
  
  public static class ObsidianTearFallProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public ObsidianTearFallProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.FallAndLandParticle(level, x, y, z, Fluids.EMPTY, ParticleTypes.LANDING_OBSIDIAN_TEAR, this.sprite.get(random));
      particle.isGlowing = true;
      particle.gravity = 0.01F;
      particle.setColor(0.51171875F, 0.03125F, 0.890625F);
      return particle;
    }
  }
  
  public static class ObsidianTearLandProvider implements ParticleProvider<SimpleParticleType> {
    private final SpriteSet sprite;
    
    public ObsidianTearLandProvider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      DripParticle particle = new DripParticle.DripLandParticle(level, x, y, z, Fluids.EMPTY, this.sprite.get(random));
      particle.isGlowing = true;
      particle.lifetime = (int)(28.0D / ((double)random.nextFloat() * 0.8D + 0.2D));
      particle.setColor(0.51171875F, 0.03125F, 0.890625F);
      return particle;
    }
  }
}
