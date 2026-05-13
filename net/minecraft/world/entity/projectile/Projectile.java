package net.minecraft.world.entity.projectile;

import com.google.common.base.MoreObjects;
import it.unimi.dsi.fastutil.doubles.DoubleDoubleImmutablePair;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class Projectile extends Entity implements TraceableEntity {
  private static final boolean DEFAULT_LEFT_OWNER = false;
  
  private static final boolean DEFAULT_HAS_BEEN_SHOT = false;
  
  protected EntityReference<Entity> owner;
  
  private boolean leftOwner = false;
  
  private boolean leftOwnerChecked;
  
  private boolean hasBeenShot = false;
  
  private Entity lastDeflectedBy;
  
  protected Projectile(EntityType<? extends Projectile> type, Level level) {
    super(type, level);
  }
  
  protected void setOwner(EntityReference<Entity> owner) {
    this.owner = owner;
  }
  
  public void setOwner(Entity owner) {
    setOwner(EntityReference.of(owner));
  }
  
  public Entity getOwner() {
    return EntityReference.getEntity(this.owner, level());
  }
  
  public Entity getEffectSource() {
    return (Entity)MoreObjects.firstNonNull(getOwner(), this);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    EntityReference.store(this.owner, output, "Owner");
    if (this.leftOwner)
      output.putBoolean("LeftOwner", true); 
    output.putBoolean("HasBeenShot", this.hasBeenShot);
  }
  
  protected boolean ownedBy(Entity entity) {
    return (this.owner != null && this.owner.matches(entity));
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setOwner(EntityReference.read(input, "Owner"));
    this.leftOwner = input.getBooleanOr("LeftOwner", false);
    this.hasBeenShot = input.getBooleanOr("HasBeenShot", false);
  }
  
  public void restoreFrom(Entity oldEntity) {
    super.restoreFrom(oldEntity);
    if (oldEntity instanceof Projectile) {
      Projectile projectile = (Projectile)oldEntity;
      this.owner = projectile.owner;
    } 
  }
  
  public void tick() {
    if (!this.hasBeenShot) {
      gameEvent(GameEvent.PROJECTILE_SHOOT, getOwner());
      this.hasBeenShot = true;
    } 
    checkLeftOwner();
    super.tick();
    this.leftOwnerChecked = false;
  }
  
  protected void checkLeftOwner() {
    if (!this.leftOwner && !this.leftOwnerChecked) {
      this.leftOwner = isOutsideOwnerCollisionRange();
      this.leftOwnerChecked = true;
    } 
  }
  
  private boolean isOutsideOwnerCollisionRange() {
    Entity owner = getOwner();
    if (owner != null) {
      AABB aabb = getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0D);
      return owner.getRootVehicle().getSelfAndPassengers()
        .filter(EntitySelector.CAN_BE_PICKED)
        .noneMatch(entity -> aabb.intersects(entity.getBoundingBox()));
    } 
    return true;
  }
  
  public Vec3 getMovementToShoot(double xd, double yd, double zd, float pow, float uncertainty) {
    return new Vec3(xd, yd, zd).normalize().add(
        this.random.triangle(0.0D, 0.0172275D * (double)uncertainty), 
        this.random.triangle(0.0D, 0.0172275D * (double)uncertainty), 
        this.random.triangle(0.0D, 0.0172275D * (double)uncertainty))
      .scale((double)pow);
  }
  
  public void shoot(double xd, double yd, double zd, float pow, float uncertainty) {
    Vec3 movement = getMovementToShoot(xd, yd, zd, pow, uncertainty);
    setDeltaMovement(movement);
    this.needsSync = true;
    double sd = movement.horizontalDistance();
    setYRot((float)(Mth.atan2(movement.x, movement.z) * 57.2957763671875D));
    setXRot((float)(Mth.atan2(movement.y, sd) * 57.2957763671875D));
    this.yRotO = getYRot();
    this.xRotO = getXRot();
  }
  
  public void shootFromRotation(Entity source, float xRot, float yRot, float yOffset, float pow, float uncertainty) {
    float xd = -Mth.sin((double)(yRot * 0.017453292F)) * Mth.cos((double)(xRot * 0.017453292F));
    float yd = -Mth.sin((double)((xRot + yOffset) * 0.017453292F));
    float zd = Mth.cos((double)(yRot * 0.017453292F)) * Mth.cos((double)(xRot * 0.017453292F));
    shoot((double)xd, (double)yd, (double)zd, pow, uncertainty);
    Vec3 sourceMovement = source.getKnownMovement();
    setDeltaMovement(getDeltaMovement().add(sourceMovement.x, 
          
          source.onGround() ? 0.0D : sourceMovement.y, sourceMovement.z));
  }
  
  public void onAboveBubbleColumn(boolean dragDown, BlockPos pos) {
    double yd = dragDown ? -0.03D : 0.1D;
    setDeltaMovement(getDeltaMovement().add(0.0D, yd, 0.0D));
    sendBubbleColumnParticles(level(), pos);
  }
  
  public void onInsideBubbleColumn(boolean dragDown) {
    double yd = dragDown ? -0.03D : 0.06D;
    setDeltaMovement(getDeltaMovement().add(0.0D, yd, 0.0D));
    resetFallDistance();
  }
  
  public static <T extends Projectile> T spawnProjectileFromRotation(ProjectileFactory<T> creator, ServerLevel serverLevel, ItemStack itemStack, LivingEntity source, float yOffset, float pow, float uncertainty) {
    return spawnProjectile(creator.create(serverLevel, source, itemStack), serverLevel, itemStack, projectile -> projectile.shootFromRotation(source, source.getXRot(), source.getYRot(), yOffset, pow, uncertainty));
  }
  
  public static <T extends Projectile> T spawnProjectileUsingShoot(ProjectileFactory<T> creator, ServerLevel serverLevel, ItemStack itemStack, LivingEntity source, double targetX, double targetY, double targetZ, float pow, float uncertainty) {
    return spawnProjectile(creator.create(serverLevel, source, itemStack), serverLevel, itemStack, projectile -> projectile.shoot(targetX, targetY, targetZ, pow, uncertainty));
  }
  
  public static <T extends Projectile> T spawnProjectileUsingShoot(T projectile, ServerLevel serverLevel, ItemStack itemStack, double targetX, double targetY, double targetZ, float pow, float uncertainty) {
    return spawnProjectile(projectile, serverLevel, itemStack, i -> projectile.shoot(targetX, targetY, targetZ, pow, uncertainty));
  }
  
  public static <T extends Projectile> T spawnProjectile(T projectile, ServerLevel serverLevel, ItemStack itemStack) {
    return spawnProjectile(projectile, serverLevel, itemStack, ignored -> {
        
        });
  }
  
  public static <T extends Projectile> T spawnProjectile(T projectile, ServerLevel serverLevel, ItemStack itemStack, Consumer<T> shootFunction) {
    shootFunction.accept(projectile);
    serverLevel.addFreshEntity((Entity)projectile);
    projectile.applyOnProjectileSpawned(serverLevel, itemStack);
    return projectile;
  }
  
  public void applyOnProjectileSpawned(ServerLevel serverLevel, ItemStack pickupItemStack) {
    EnchantmentHelper.onProjectileSpawned(serverLevel, pickupItemStack, this, item -> {
        
        });
    Projectile projectile = this;
    if (projectile instanceof AbstractArrow) {
      AbstractArrow arrow = (AbstractArrow)projectile;
      ItemStack weapon = arrow.getWeaponItem();
      if (weapon != null && !weapon.isEmpty() && !pickupItemStack.getItem().equals(weapon.getItem())) {
        Objects.requireNonNull(arrow);
        EnchantmentHelper.onProjectileSpawned(serverLevel, weapon, this, arrow::onItemBreak);
      } 
    } 
  }
  
  protected ProjectileDeflection hitTargetOrDeflectSelf(HitResult hitResult) {
    if (hitResult.getType() == HitResult.Type.ENTITY) {
      EntityHitResult entityHitResult = (EntityHitResult)hitResult;
      Entity entity = entityHitResult.getEntity();
      ProjectileDeflection deflection = entity.deflection(this);
      if (deflection != ProjectileDeflection.NONE) {
        if (entity != this.lastDeflectedBy && deflect(deflection, entity, this.owner, false))
          this.lastDeflectedBy = entity; 
        return deflection;
      } 
    } else if (shouldBounceOnWorldBorder() && hitResult instanceof BlockHitResult) {
      BlockHitResult blockHit = (BlockHitResult)hitResult;
      if (blockHit.isWorldBorderHit()) {
        ProjectileDeflection deflection = ProjectileDeflection.REVERSE;
        if (deflect(deflection, null, this.owner, false)) {
          setDeltaMovement(getDeltaMovement().scale(0.2D));
          return deflection;
        } 
      } 
    } 
    onHit(hitResult);
    return ProjectileDeflection.NONE;
  }
  
  protected boolean shouldBounceOnWorldBorder() {
    return false;
  }
  
  public boolean deflect(ProjectileDeflection deflection, Entity deflectingEntity, EntityReference<Entity> newOwner, boolean byAttack) {
    deflection.deflect(this, deflectingEntity, this.random);
    if (!level().isClientSide()) {
      setOwner(newOwner);
      onDeflection(byAttack);
    } 
    return true;
  }
  
  protected void onDeflection(boolean byAttack) {}
  
  protected void onItemBreak(Item item) {}
  
  protected void onHit(HitResult hitResult) {
    HitResult.Type type = hitResult.getType();
    if (type == HitResult.Type.ENTITY) {
      EntityHitResult entityHitResult = (EntityHitResult)hitResult;
      Entity entityHit = entityHitResult.getEntity();
      if (entityHit.is(EntityTypeTags.REDIRECTABLE_PROJECTILE) && entityHit instanceof Projectile) {
        Projectile projectile = (Projectile)entityHit;
        projectile.deflect(ProjectileDeflection.AIM_DEFLECT, getOwner(), this.owner, true);
      } 
      onHitEntity(entityHitResult);
      level().gameEvent(GameEvent.PROJECTILE_LAND, hitResult.getLocation(), GameEvent.Context.of(this, null));
    } else if (type == HitResult.Type.BLOCK) {
      BlockHitResult blockHit = (BlockHitResult)hitResult;
      onHitBlock(blockHit);
      BlockPos target = blockHit.getBlockPos();
      level().gameEvent(GameEvent.PROJECTILE_LAND, target, GameEvent.Context.of(this, level().getBlockState(target)));
    } 
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {}
  
  protected void onHitBlock(BlockHitResult hitResult) {
    BlockState state = level().getBlockState(hitResult.getBlockPos());
    state.onProjectileHit(level(), state, hitResult, this);
  }
  
  protected boolean canHitEntity(Entity entity) {
    if (!entity.canBeHitByProjectile())
      return false; 
    Entity owner = getOwner();
    return (owner == null || this.leftOwner || !owner.isPassengerOfSameVehicle(entity));
  }
  
  protected void updateRotation() {
    Vec3 movement = getDeltaMovement();
    double sd = movement.horizontalDistance();
    setXRot(lerpRotation(this.xRotO, (float)(Mth.atan2(movement.y, sd) * 57.2957763671875D)));
    setYRot(lerpRotation(this.yRotO, (float)(Mth.atan2(movement.x, movement.z) * 57.2957763671875D)));
  }
  
  protected static float lerpRotation(float rotO, float rot) {
    while (rot - rotO < -180.0F)
      rotO -= 360.0F; 
    while (rot - rotO >= 180.0F)
      rotO += 360.0F; 
    return Mth.lerp(0.2F, rotO, rot);
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    Entity owner = getOwner();
    return new ClientboundAddEntityPacket(this, serverEntity, (owner == null) ? 0 : owner.getId());
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    Entity owner = level().getEntity(packet.getData());
    if (owner != null)
      setOwner(owner); 
  }
  
  public boolean mayInteract(ServerLevel level, BlockPos pos) {
    Entity owner = getOwner();
    if (owner instanceof net.minecraft.world.entity.player.Player)
      return owner.mayInteract(level, pos); 
    return (owner == null || level.getGameRules().get(GameRules.MOB_GRIEFING));
  }
  
  public boolean mayBreak(ServerLevel level) {
    return (is(EntityTypeTags.IMPACT_PROJECTILES) && level.getGameRules().get(GameRules.PROJECTILES_CAN_BREAK_BLOCKS));
  }
  
  public boolean isPickable() {
    return is(EntityTypeTags.REDIRECTABLE_PROJECTILE);
  }
  
  public float getPickRadius() {
    return isPickable() ? 1.0F : 0.0F;
  }
  
  public DoubleDoubleImmutablePair calculateHorizontalHurtKnockbackDirection(LivingEntity hurtEntity, DamageSource damageSource) {
    double dx = (getDeltaMovement()).x;
    double dz = (getDeltaMovement()).z;
    return DoubleDoubleImmutablePair.of(dx, dz);
  }
  
  public int getDimensionChangingDelay() {
    return 2;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (!isInvulnerableToBase(source))
      markHurt(); 
    return false;
  }
  
  @FunctionalInterface
  public static interface ProjectileFactory<T extends Projectile> {
    T create(ServerLevel param1ServerLevel, LivingEntity param1LivingEntity, ItemStack param1ItemStack);
  }
}
