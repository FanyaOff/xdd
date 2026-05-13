package net.minecraft.world.entity.boss.enderdragon;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EndCrystal extends Entity {
  private static final EntityDataAccessor<Optional<BlockPos>> DATA_BEAM_TARGET = SynchedEntityData.defineId(EndCrystal.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
  
  private static final EntityDataAccessor<Boolean> DATA_SHOW_BOTTOM = SynchedEntityData.defineId(EndCrystal.class, EntityDataSerializers.BOOLEAN);
  
  private static final boolean DEFAULT_SHOW_BOTTOM = true;
  
  public EndCrystal(EntityType<? extends EndCrystal> type, Level level) {
    super(type, level);
    this.time = this.random.nextInt(100000);
  }
  
  public int time = this.random.nextInt(100000);
  
  public EndCrystal(Level level, double x, double y, double z) {
    this(EntityTypes.END_CRYSTAL, level);
    setPos(x, y, z);
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_BEAM_TARGET, Optional.empty());
    entityData.define(DATA_SHOW_BOTTOM, Boolean.valueOf(true));
  }
  
  public void tick() {
    this.time++;
    applyEffectsFromBlocks();
    handlePortal();
    if (level() instanceof ServerLevel) {
      BlockPos pos = blockPosition();
      if (((ServerLevel)level()).getDragonFight() != null && level().getBlockState(pos).isAir())
        level().setBlockAndUpdate(pos, BaseFireBlock.getState(level(), pos)); 
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.storeNullable("beam_target", BlockPos.CODEC, getBeamTarget());
    output.putBoolean("ShowBottom", showsBottom());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setBeamTarget(input.<BlockPos>read("beam_target", BlockPos.CODEC).orElse(null));
    setShowBottom(input.getBooleanOr("ShowBottom", true));
  }
  
  public boolean isPickable() {
    return true;
  }
  
  public final boolean hurtClient(DamageSource source) {
    if (isInvulnerableToBase(source))
      return false; 
    if (source.getEntity() instanceof EnderDragon)
      return false; 
    return true;
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableToBase(source))
      return false; 
    if (source.getEntity() instanceof EnderDragon)
      return false; 
    if (!isRemoved()) {
      remove(Entity.RemovalReason.KILLED);
      if (!source.is(DamageTypeTags.IS_EXPLOSION)) {
        DamageSource damageSource = (source.getEntity() != null) ? damageSources().explosion(this, source.getEntity()) : null;
        level.explode(this, damageSource, null, getX(), getY(), getZ(), 6.0F, false, Level.ExplosionInteraction.BLOCK);
      } 
      onDestroyedBy(level, source);
    } 
    return true;
  }
  
  public void kill(ServerLevel level) {
    onDestroyedBy(level, damageSources().generic());
    super.kill(level);
  }
  
  private void onDestroyedBy(ServerLevel level, DamageSource source) {
    EnderDragonFight fight = level.getDragonFight();
    if (fight != null)
      fight.onCrystalDestroyed(this, source); 
  }
  
  public void setBeamTarget(BlockPos target) {
    getEntityData().set(DATA_BEAM_TARGET, Optional.ofNullable(target));
  }
  
  public BlockPos getBeamTarget() {
    return getEntityData().<Optional<BlockPos>>get(DATA_BEAM_TARGET).orElse(null);
  }
  
  public void setShowBottom(boolean showBottom) {
    getEntityData().set(DATA_SHOW_BOTTOM, Boolean.valueOf(showBottom));
  }
  
  public boolean showsBottom() {
    return getEntityData().get(DATA_SHOW_BOTTOM);
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    return (super.shouldRenderAtSqrDistance(distance) || getBeamTarget() != null);
  }
  
  public ItemStack getPickResult() {
    return new ItemStack(Items.END_CRYSTAL);
  }
}
