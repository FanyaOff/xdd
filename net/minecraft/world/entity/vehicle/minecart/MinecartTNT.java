package net.minecraft.world.entity.vehicle.minecart;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class MinecartTNT extends AbstractMinecart {
  private static final String TAG_EXPLOSION_POWER = "explosion_power";
  
  private static final String TAG_EXPLOSION_SPEED_FACTOR = "explosion_speed_factor";
  
  private static final float DEFAULT_EXPLOSION_POWER_BASE = 4.0F;
  
  private static final float DEFAULT_EXPLOSION_SPEED_FACTOR = 1.0F;
  
  private DamageSource ignitionSource;
  
  private int fuse = -1;
  
  private float explosionPowerBase = 4.0F;
  
  private float explosionSpeedFactor = 1.0F;
  
  public MinecartTNT(EntityType<? extends MinecartTNT> type, Level level) {
    super(type, level);
  }
  
  public BlockState getDefaultDisplayBlockState() {
    return Blocks.TNT.defaultBlockState();
  }
  
  public void tick() {
    super.tick();
    if (this.fuse > 0) {
      this.fuse--;
      level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5D, getZ(), 0.0D, 0.0D, 0.0D);
    } else if (this.fuse == 0) {
      explode(this.ignitionSource, getDeltaMovement().horizontalDistanceSqr());
    } 
    if (this.horizontalCollision) {
      double speedSqr = getDeltaMovement().horizontalDistanceSqr();
      if (speedSqr >= 0.009999999776482582D)
        explode(this.ignitionSource, speedSqr); 
    } 
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    Entity sourceEntity = source.getDirectEntity();
    if (sourceEntity instanceof AbstractArrow) {
      AbstractArrow projectile = (AbstractArrow)sourceEntity;
      if (projectile.isOnFire()) {
        DamageSource damageSource = damageSources().explosion(this, source.getEntity());
        explode(damageSource, projectile.getDeltaMovement().lengthSqr());
      } 
    } 
    return super.hurtServer(level, source, damage);
  }
  
  public void destroy(ServerLevel level, DamageSource source) {
    double speedSqr = getDeltaMovement().horizontalDistanceSqr();
    if (damageSourceIgnitesTnt(source) || speedSqr >= 0.009999999776482582D) {
      if (this.fuse < 0) {
        primeFuse(source);
        this.fuse = this.random.nextInt(20) + this.random.nextInt(20);
      } 
      return;
    } 
    destroy(level, getDropItem());
  }
  
  protected Item getDropItem() {
    return Items.TNT_MINECART;
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.TNT_MINECART);
  }
  
  protected void explode(DamageSource damageSource, double speedSqr) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (serverLevel.getGameRules().get(GameRules.TNT_EXPLODES)) {
        double speed = Math.min(Math.sqrt(speedSqr), 5.0D);
        serverLevel.explode(this, damageSource, null, getX(), getY(), getZ(), (float)((double)this.explosionPowerBase + (double)this.explosionSpeedFactor * this.random.nextDouble() * 1.5D * speed), false, Level.ExplosionInteraction.TNT);
        discard();
      } else if (isPrimed()) {
        discard();
      } 
    } 
  }
  
  public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
    if (fallDistance >= 3.0D) {
      double power = fallDistance / 10.0D;
      explode(this.ignitionSource, power * power);
    } 
    return super.causeFallDamage(fallDistance, damageModifier, damageSource);
  }
  
  public void activateMinecart(ServerLevel level, int xt, int yt, int zt, boolean state) {
    if (state && this.fuse < 0)
      primeFuse(null); 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 70) {
      primeFuse(null);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public void primeFuse(DamageSource source) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (!serverLevel.getGameRules().get(GameRules.TNT_EXPLODES))
        return; 
    } 
    this.fuse = 80;
    if (!level().isClientSide()) {
      if (source != null && this.ignitionSource == null)
        this.ignitionSource = damageSources().explosion(this, source.getEntity()); 
      level().broadcastEntityEvent(this, (byte)70);
      if (!isSilent())
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F); 
    } 
  }
  
  public int getFuse() {
    return this.fuse;
  }
  
  public boolean isPrimed() {
    return (this.fuse > -1);
  }
  
  public float getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, FluidState fluid, float resistance) {
    if (isPrimed() && (block.is(BlockTags.RAILS) || level.getBlockState(pos.above()).is(BlockTags.RAILS)))
      return 0.0F; 
    return super.getBlockExplosionResistance(explosion, level, pos, block, fluid, resistance);
  }
  
  public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, float power) {
    if (isPrimed() && (state.is(BlockTags.RAILS) || level.getBlockState(pos.above()).is(BlockTags.RAILS)))
      return false; 
    return super.shouldBlockExplode(explosion, level, pos, state, power);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.fuse = input.getIntOr("fuse", -1);
    this.explosionPowerBase = Mth.clamp(input.getFloatOr("explosion_power", 4.0F), 0.0F, 128.0F);
    this.explosionSpeedFactor = Mth.clamp(input.getFloatOr("explosion_speed_factor", 1.0F), 0.0F, 128.0F);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("fuse", this.fuse);
    if (this.explosionPowerBase != 4.0F)
      output.putFloat("explosion_power", this.explosionPowerBase); 
    if (this.explosionSpeedFactor != 1.0F)
      output.putFloat("explosion_speed_factor", this.explosionSpeedFactor); 
  }
  
  protected boolean shouldSourceDestroy(DamageSource source) {
    return damageSourceIgnitesTnt(source);
  }
  
  private static boolean damageSourceIgnitesTnt(DamageSource source) {
    Entity entity = source.getDirectEntity();
    if (entity instanceof Projectile) {
      Projectile projectile = (Projectile)entity;
      return projectile.isOnFire();
    } 
    return (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION));
  }
}
