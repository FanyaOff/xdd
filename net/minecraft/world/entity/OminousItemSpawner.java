package net.minecraft.world.entity;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class OminousItemSpawner extends Entity {
  private static final int SPAWN_ITEM_DELAY_MIN = 60;
  
  private static final int SPAWN_ITEM_DELAY_MAX = 120;
  
  private static final String TAG_SPAWN_ITEM_AFTER_TICKS = "spawn_item_after_ticks";
  
  private static final String TAG_ITEM = "item";
  
  private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData.defineId(OminousItemSpawner.class, EntityDataSerializers.ITEM_STACK);
  
  public static final int TICKS_BEFORE_ABOUT_TO_SPAWN_SOUND = 36;
  
  private long spawnItemAfterTicks;
  
  public OminousItemSpawner(EntityType<? extends OminousItemSpawner> type, Level level) {
    super(type, level);
    this.noPhysics = true;
  }
  
  public static OminousItemSpawner create(Level level, ItemStack item) {
    OminousItemSpawner itemSpawner = new OminousItemSpawner(EntityTypes.OMINOUS_ITEM_SPAWNER, level);
    itemSpawner.spawnItemAfterTicks = (long)level.getRandom().nextIntBetweenInclusive(60, 120);
    itemSpawner.setItem(item);
    return itemSpawner;
  }
  
  public void tick() {
    super.tick();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      tickServer(serverLevel);
    } else {
      tickClient();
    } 
  }
  
  private void tickServer(ServerLevel level) {
    if ((long)this.tickCount == this.spawnItemAfterTicks - 36L)
      level.playSound(null, blockPosition(), SoundEvents.TRIAL_SPAWNER_ABOUT_TO_SPAWN_ITEM, SoundSource.NEUTRAL); 
    if ((long)this.tickCount >= this.spawnItemAfterTicks) {
      spawnItem();
      kill(level);
    } 
  }
  
  private void tickClient() {
    if (level().getGameTime() % 5L == 0L)
      addParticles(); 
  }
  
  private void spawnItem() {
    ServerLevel level;
    Entity spawnedEntity;
    Level level1 = level();
    if (level1 instanceof ServerLevel) {
      level = (ServerLevel)level1;
    } else {
      return;
    } 
    ItemStack item = getItem();
    if (item.isEmpty())
      return; 
    Item item1 = item.getItem();
    if (item1 instanceof ProjectileItem) {
      ProjectileItem projectileItem = (ProjectileItem)item1;
      spawnedEntity = spawnProjectile(level, projectileItem, item);
    } else {
      spawnedEntity = new ItemEntity(level, getX(), getY(), getZ(), item);
      level.addFreshEntity(spawnedEntity);
    } 
    level.levelEvent(3021, blockPosition(), 1);
    level.gameEvent(spawnedEntity, GameEvent.ENTITY_PLACE, position());
    setItem(ItemStack.EMPTY);
  }
  
  private Entity spawnProjectile(ServerLevel level, ProjectileItem projectileItem, ItemStack item) {
    ProjectileItem.DispenseConfig dispenseConfig = projectileItem.createDispenseConfig();
    dispenseConfig.overrideDispenseEvent().ifPresent(event -> level.levelEvent(event, blockPosition(), 0));
    Direction direction = Direction.DOWN;
    Projectile projectile = Projectile.spawnProjectileUsingShoot(
        projectileItem.asProjectile(level, position(), item, direction), level, item, 
        
        (double)direction.getStepX(), (double)direction.getStepY(), (double)direction.getStepZ(), 
        dispenseConfig.power(), dispenseConfig.uncertainty());
    projectile.setOwner(this);
    return projectile;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ITEM, ItemStack.EMPTY);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setItem(input.<ItemStack>read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    this.spawnItemAfterTicks = input.getLongOr("spawn_item_after_ticks", 0L);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    if (!getItem().isEmpty())
      output.store("item", ItemStack.CODEC, getItem()); 
    output.putLong("spawn_item_after_ticks", this.spawnItemAfterTicks);
  }
  
  protected boolean canAddPassenger(Entity passenger) {
    return false;
  }
  
  protected boolean couldAcceptPassenger() {
    return false;
  }
  
  protected void addPassenger(Entity passenger) {
    throw new IllegalStateException("Should never addPassenger without checking couldAcceptPassenger()");
  }
  
  public PushReaction getPistonPushReaction() {
    return PushReaction.IGNORE;
  }
  
  public boolean isIgnoringBlockTriggers() {
    return true;
  }
  
  public void addParticles() {
    Vec3 flyTowards = position();
    int particleCount = this.random.nextIntBetweenInclusive(1, 3);
    for (int i = 0; i < particleCount; i++) {
      double radius = 0.4D;
      Vec3 flyFrom = new Vec3(
          getX() + 0.4D * (this.random.nextGaussian() - this.random.nextGaussian()), 
          getY() + 0.4D * (this.random.nextGaussian() - this.random.nextGaussian()), 
          getZ() + 0.4D * (this.random.nextGaussian() - this.random.nextGaussian()));
      Vec3 randomDirection = flyTowards.vectorTo(flyFrom);
      level().addParticle(ParticleTypes.OMINOUS_SPAWNING, flyTowards.x(), flyTowards.y(), flyTowards.z(), randomDirection.x(), randomDirection.y(), randomDirection.z());
    } 
  }
  
  public ItemStack getItem() {
    return getEntityData().<ItemStack>get(DATA_ITEM);
  }
  
  private void setItem(ItemStack itemStack) {
    getEntityData().set(DATA_ITEM, itemStack);
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
}
