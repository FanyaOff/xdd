package net.minecraft.world.entity.projectile.arrow;

import java.util.Collection;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownTrident extends AbstractArrow {
  private static final EntityDataAccessor<Byte> ID_LOYALTY = SynchedEntityData.defineId(ThrownTrident.class, EntityDataSerializers.BYTE);
  
  private static final EntityDataAccessor<Boolean> ID_FOIL = SynchedEntityData.defineId(ThrownTrident.class, EntityDataSerializers.BOOLEAN);
  
  private static final float WATER_INERTIA = 0.99F;
  
  private static final boolean DEFAULT_DEALT_DAMAGE = false;
  
  private boolean dealtDamage = false;
  
  public int clientSideReturnTridentTickCount;
  
  public ThrownTrident(EntityType<? extends ThrownTrident> type, Level level) {
    super((EntityType)type, level);
  }
  
  public ThrownTrident(Level level, LivingEntity owner, ItemStack tridentItem) {
    super(EntityTypes.TRIDENT, owner, level, tridentItem, null);
    this.entityData.set(ID_LOYALTY, Byte.valueOf(getLoyaltyFromItem(tridentItem)));
    this.entityData.set(ID_FOIL, Boolean.valueOf(tridentItem.hasFoil()));
  }
  
  public ThrownTrident(Level level, double x, double y, double z, ItemStack tridentItem) {
    super(EntityTypes.TRIDENT, x, y, z, level, tridentItem, tridentItem);
    this.entityData.set(ID_LOYALTY, Byte.valueOf(getLoyaltyFromItem(tridentItem)));
    this.entityData.set(ID_FOIL, Boolean.valueOf(tridentItem.hasFoil()));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(ID_LOYALTY, Byte.valueOf((byte)0));
    entityData.define(ID_FOIL, Boolean.valueOf(false));
  }
  
  public void tick() {
    if (this.inGroundTime > 4)
      this.dealtDamage = true; 
    Entity currentOwner = getOwner();
    int loyalty = this.entityData.get(ID_LOYALTY);
    if (loyalty > 0 && (this.dealtDamage || isNoPhysics()) && currentOwner != null)
      if (!isAcceptibleReturnOwner()) {
        Level level = level();
        if (level instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level;
          if (this.pickup == AbstractArrow.Pickup.ALLOWED)
            spawnAtLocation(serverLevel, getPickupItem(), 0.1F); 
        } 
        discard();
      } else {
        if (!(currentOwner instanceof Player) && position().distanceTo(currentOwner.getEyePosition()) < (double)currentOwner.getBbWidth() + 1.0D) {
          discard();
          return;
        } 
        setNoPhysics(true);
        Vec3 vec = currentOwner.getEyePosition().subtract(position());
        setPosRaw(getX(), getY() + vec.y * 0.015D * (double)loyalty, getZ());
        double accel = 0.05D * (double)loyalty;
        setDeltaMovement(getDeltaMovement().scale(0.95D).add(vec.normalize().scale(accel)));
        if (this.clientSideReturnTridentTickCount == 0)
          playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F); 
        this.clientSideReturnTridentTickCount++;
      }  
    super.tick();
  }
  
  private boolean isAcceptibleReturnOwner() {
    Entity currentOwner = getOwner();
    if (currentOwner == null || !currentOwner.isAlive())
      return false; 
    if (currentOwner instanceof net.minecraft.server.level.ServerPlayer && currentOwner.isSpectator())
      return false; 
    return true;
  }
  
  public boolean isFoil() {
    return this.entityData.get(ID_FOIL);
  }
  
  protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
    if (this.dealtDamage)
      return null; 
    return super.findHitEntity(from, to);
  }
  
  protected Collection<EntityHitResult> findHitEntities(Vec3 from, Vec3 to) {
    EntityHitResult e = findHitEntity(from, to);
    if (e != null)
      return List.of(e); 
    return List.of();
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    Entity entity = hitResult.getEntity();
    float dmg = 8.0F;
    Entity currentOwner = getOwner();
    DamageSource damageSource = damageSources().trident(this, (currentOwner == null) ? this : currentOwner);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      dmg = EnchantmentHelper.modifyDamage(serverLevel, getWeaponItem(), entity, damageSource, dmg);
    } 
    this.dealtDamage = true;
    if (entity.hurtOrSimulate(damageSource, dmg)) {
      if (entity.is(EntityTypes.ENDERMAN))
        return; 
      level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        EnchantmentHelper.doPostAttackEffectsWithItemSourceOnBreak(serverLevel, entity, damageSource, getWeaponItem(), weapon -> kill(serverLevel));
      } 
      if (entity instanceof LivingEntity) {
        LivingEntity mob = (LivingEntity)entity;
        doKnockback(mob, damageSource);
        doPostHurtEffects(mob);
      } 
    } 
    deflect(ProjectileDeflection.REVERSE, entity, this.owner, false);
    setDeltaMovement(getDeltaMovement().multiply(0.02D, 0.2D, 0.02D));
    playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
  }
  
  protected void hitBlockEnchantmentEffects(ServerLevel level, BlockHitResult hitResult, ItemStack weapon) {
    Vec3 compensatedHitPosition = hitResult.getBlockPos().clampLocationWithin(hitResult.getLocation());
    Entity entity = getOwner();
    LivingEntity livingOwner = (LivingEntity)entity;
    EnchantmentHelper.onHitBlock(level, weapon, (entity instanceof LivingEntity) ? livingOwner : null, this, null, compensatedHitPosition, level.getBlockState(hitResult.getBlockPos()), item -> kill(level));
  }
  
  public ItemStack getWeaponItem() {
    return getPickupItemStackOrigin();
  }
  
  protected boolean tryPickup(Player player) {
    return (super.tryPickup(player) || (isNoPhysics() && ownedBy(player) && player.getInventory().add(getPickupItem())));
  }
  
  protected ItemStack getDefaultPickupItem() {
    return new ItemStack(Items.TRIDENT);
  }
  
  protected SoundEvent getDefaultHitGroundSoundEvent() {
    return SoundEvents.TRIDENT_HIT_GROUND;
  }
  
  public void playerTouch(Player player) {
    if (ownedBy(player) || getOwner() == null)
      super.playerTouch(player); 
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.dealtDamage = input.getBooleanOr("DealtDamage", false);
    this.entityData.set(ID_LOYALTY, Byte.valueOf(getLoyaltyFromItem(getPickupItemStackOrigin())));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("DealtDamage", this.dealtDamage);
  }
  
  private byte getLoyaltyFromItem(ItemStack tridentItem) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      return (byte)Mth.clamp(EnchantmentHelper.getTridentReturnToOwnerAcceleration(serverLevel, tridentItem, this), 0, 127);
    } 
    return 0;
  }
  
  public void tickDespawn() {
    int loyalty = this.entityData.get(ID_LOYALTY);
    if (this.pickup != AbstractArrow.Pickup.ALLOWED || loyalty <= 0)
      super.tickDespawn(); 
  }
  
  protected float getWaterInertia() {
    return 0.99F;
  }
  
  public boolean shouldRender(double camX, double camY, double camZ) {
    return true;
  }
}
