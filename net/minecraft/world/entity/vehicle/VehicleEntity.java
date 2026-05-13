package net.minecraft.world.entity.vehicle;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;

public abstract class VehicleEntity extends Entity {
  protected static final EntityDataAccessor<Integer> DATA_ID_HURT = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
  
  protected static final EntityDataAccessor<Integer> DATA_ID_HURTDIR = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
  
  protected static final EntityDataAccessor<Float> DATA_ID_DAMAGE = SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
  
  public VehicleEntity(EntityType<?> type, Level level) {
    super(type, level);
  }
  
  public boolean hurtClient(DamageSource source) {
    return true;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    assert false : "Decompilation failed at line #38 -> offsets [0]";
    assert false : "Decompilation failed at line #39 -> offsets [7]";
    assert false : "Decompilation failed at line #41 -> offsets [9]";
    assert false : "Decompilation failed at line #42 -> offsets [17]";
    assert false : "Decompilation failed at line #44 -> offsets [19]";
    assert false : "Decompilation failed at line #45 -> offsets [28]";
    assert false : "Decompilation failed at line #46 -> offsets [34]";
    assert false : "Decompilation failed at line #47 -> offsets [38]";
    assert false : "Decompilation failed at line #48 -> offsets [51]";
    assert false : "Decompilation failed at line #49 -> offsets [62]";
    assert false : "Decompilation failed at line #51 -> offsets [101]";
    assert false : "Decompilation failed at line #52 -> offsets [124]";
    assert false : "Decompilation failed at line #53 -> offsets [133]";
    assert false : "Decompilation failed at line #54 -> offsets [138]";
    assert false : "Decompilation failed at line #56 -> offsets [142]";
  }
  
  protected boolean shouldSourceDestroy(DamageSource source) {
    return false;
  }
  
  public boolean ignoreExplosion(Explosion explosion) {
    return (explosion.getIndirectSourceEntity() instanceof net.minecraft.world.entity.Mob && 
      !explosion.level().getGameRules().get(GameRules.MOB_GRIEFING));
  }
  
  public void destroy(ServerLevel level, Item dropItem) {
    kill(level);
    if (!level.getGameRules().get(GameRules.ENTITY_DROPS))
      return; 
    ItemStack itemStack = new ItemStack(dropItem);
    itemStack.set(DataComponents.CUSTOM_NAME, getCustomName());
    spawnAtLocation(level, itemStack);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ID_HURT, Integer.valueOf(0));
    entityData.define(DATA_ID_HURTDIR, Integer.valueOf(1));
    entityData.define(DATA_ID_DAMAGE, Float.valueOf(0.0F));
  }
  
  public void setHurtTime(int hurtTime) {
    this.entityData.set(DATA_ID_HURT, Integer.valueOf(hurtTime));
  }
  
  public void setHurtDir(int hurtDir) {
    this.entityData.set(DATA_ID_HURTDIR, Integer.valueOf(hurtDir));
  }
  
  public void setDamage(float damage) {
    this.entityData.set(DATA_ID_DAMAGE, Float.valueOf(damage));
  }
  
  public float getDamage() {
    return this.entityData.get(DATA_ID_DAMAGE);
  }
  
  public int getHurtTime() {
    return this.entityData.get(DATA_ID_HURT);
  }
  
  public int getHurtDir() {
    return this.entityData.get(DATA_ID_HURTDIR);
  }
  
  protected void destroy(ServerLevel level, DamageSource source) {
    destroy(level, getDropItem());
  }
  
  public int getDimensionChangingDelay() {
    return 10;
  }
  
  protected abstract Item getDropItem();
}
