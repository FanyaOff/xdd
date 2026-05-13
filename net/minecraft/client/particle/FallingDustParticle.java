package net.minecraft.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

public class FallingDustParticle extends SingleQuadParticle {
  private final float rotSpeed;
  
  private final SpriteSet sprites;
  
  private FallingDustParticle(ClientLevel level, double x, double y, double z, float r, float g, float b, SpriteSet sprites) {
    super(level, x, y, z, sprites.first());
    this.sprites = sprites;
    this.rCol = r;
    this.gCol = g;
    this.bCol = b;
    float scale = 0.9F;
    this.quadSize *= 0.67499995F;
    int baseLifetime = (int)(32.0D / ((double)this.random.nextFloat() * 0.8D + 0.2D));
    this.lifetime = (int)Math.max((float)baseLifetime * 0.9F, 1.0F);
    setSpriteFromAge(sprites);
    this.rotSpeed = (this.random.nextFloat() - 0.5F) * 0.1F;
    this.roll = this.random.nextFloat() * 6.2831855F;
  }
  
  public SingleQuadParticle.Layer getLayer() {
    return SingleQuadParticle.Layer.OPAQUE;
  }
  
  public float getQuadSize(float a) {
    return this.quadSize * Mth.clamp(((float)this.age + a) / (float)this.lifetime * 32.0F, 0.0F, 1.0F);
  }
  
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    if (this.age++ >= this.lifetime) {
      remove();
      return;
    } 
    setSpriteFromAge(this.sprites);
    this.oRoll = this.roll;
    this.roll += 3.1415927F * this.rotSpeed * 2.0F;
    if (this.onGround)
      this.oRoll = this.roll = 0.0F; 
    move(this.xd, this.yd, this.zd);
    this.yd -= 0.003000000026077032D;
    this.yd = Math.max(this.yd, -0.14000000059604645D);
  }
  
  public static class Provider implements ParticleProvider<BlockParticleOption> {
    private final SpriteSet sprite;
    
    public Provider(SpriteSet sprite) {
      this.sprite = sprite;
    }
    
    public Particle createParticle(BlockParticleOption options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, RandomSource random) {
      int tintColor;
      BlockState blockState = options.getState();
      if (!blockState.isAir() && blockState.getRenderShape() == RenderShape.INVISIBLE)
        return null; 
      BlockPos pos = BlockPos.containing(x, y, z);
      Block block = blockState.getBlock();
      if (block instanceof FallingBlock) {
        FallingBlock fallingBlock = (FallingBlock)block;
        tintColor = fallingBlock.getDustColor(blockState, level, pos);
      } else {
        BlockTintSource tintSource = Minecraft.getInstance().getBlockColors().getTintSource(blockState, 0);
        if (tintSource != null) {
          tintColor = tintSource.colorAsTerrainParticle(blockState, level, pos);
        } else {
          tintColor = (blockState.getMapColor(level, pos)).col;
        } 
      } 
      float r = (float)(tintColor >> 16 & 0xFF) / 255.0F;
      float g = (float)(tintColor >> 8 & 0xFF) / 255.0F;
      float b = (float)(tintColor & 0xFF) / 255.0F;
      return new FallingDustParticle(level, x, y, z, r, g, b, this.sprite);
    }
  }
}
