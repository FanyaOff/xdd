package net.minecraft.world.entity.monster.skeleton;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class Bogged extends AbstractSkeleton implements Shearable {
  private static final EntityDataAccessor<Boolean> DATA_SHEARED = SynchedEntityData.defineId(Bogged.class, EntityDataSerializers.BOOLEAN);
  
  private static final String SHEARED_TAG_NAME = "sheared";
  
  private static final boolean DEFAULT_SHEARED = false;
  
  public static AttributeSupplier.Builder createAttributes() {
    return AbstractSkeleton.createAttributes()
      .add(Attributes.MAX_HEALTH, 16.0D);
  }
  
  public Bogged(EntityType<? extends Bogged> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_SHEARED, Boolean.valueOf(false));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("sheared", isSheared());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setSheared(input.getBooleanOr("sheared", false));
  }
  
  public boolean isSheared() {
    return this.entityData.get(DATA_SHEARED);
  }
  
  public void setSheared(boolean sheared) {
    this.entityData.set(DATA_SHEARED, Boolean.valueOf(sheared));
  }
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (itemStack.is(Items.SHEARS) && readyForShearing()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        shear(serverLevel, SoundSource.PLAYERS, itemStack);
        gameEvent(GameEvent.SHEAR, player);
        itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.BOGGED_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.BOGGED_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.BOGGED_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.BOGGED_STEP;
  }
  
  protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack firingWeapon) {
    AbstractArrow abstractArrow = super.getArrow(projectile, power, firingWeapon);
    if (abstractArrow instanceof Arrow) {
      Arrow arrow = (Arrow)abstractArrow;
      arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
    } 
    return abstractArrow;
  }
  
  protected int getHardAttackInterval() {
    return 50;
  }
  
  protected int getAttackInterval() {
    return 70;
  }
  
  public void shear(ServerLevel level, SoundSource soundSource, ItemStack tool) {
    level.playSound(null, this, SoundEvents.BOGGED_SHEAR, soundSource, 1.0F, 1.0F);
    spawnShearedMushrooms(level, tool);
    setSheared(true);
  }
  
  private void spawnShearedMushrooms(ServerLevel level, ItemStack tool) {
    dropFromShearingLootTable(level, BuiltInLootTables.BOGGED_SHEAR, tool, (l, drop) -> spawnAtLocation(l, drop, getBbHeight()));
  }
  
  public boolean readyForShearing() {
    return !isSheared();
  }
}
