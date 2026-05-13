package net.minecraft.world.entity.projectile.arrow;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

public class Arrow extends AbstractArrow {
  private static final int EXPOSED_POTION_DECAY_TIME = 600;
  
  private static final int NO_EFFECT_COLOR = -1;
  
  private static final EntityDataAccessor<Integer> ID_EFFECT_COLOR = SynchedEntityData.defineId(Arrow.class, EntityDataSerializers.INT);
  
  private static final byte EVENT_POTION_PUFF = 0;
  
  public Arrow(EntityType<? extends Arrow> type, Level level) {
    super((EntityType)type, level);
  }
  
  public Arrow(Level level, double x, double y, double z, ItemStack pickupItemStack, ItemStack firedFromWeapon) {
    super(EntityTypes.ARROW, x, y, z, level, pickupItemStack, firedFromWeapon);
    updateColor();
  }
  
  public Arrow(Level level, LivingEntity owner, ItemStack pickupItemStack, ItemStack firedFromWeapon) {
    super(EntityTypes.ARROW, owner, level, pickupItemStack, firedFromWeapon);
    updateColor();
  }
  
  private PotionContents getPotionContents() {
    return getPickupItemStackOrigin().<PotionContents>getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
  }
  
  private float getPotionDurationScale() {
    return getPickupItemStackOrigin().getOrDefault(DataComponents.POTION_DURATION_SCALE, Float.valueOf(1.0F));
  }
  
  private void setPotionContents(PotionContents potionContents) {
    getPickupItemStackOrigin().set(DataComponents.POTION_CONTENTS, potionContents);
    updateColor();
  }
  
  protected void setPickupItemStack(ItemStack itemStack) {
    super.setPickupItemStack(itemStack);
    updateColor();
  }
  
  private void updateColor() {
    PotionContents potionContents = getPotionContents();
    this.entityData.set(ID_EFFECT_COLOR, Integer.valueOf(potionContents.equals(PotionContents.EMPTY) ? -1 : potionContents.getColor()));
  }
  
  public void addEffect(MobEffectInstance effect) {
    setPotionContents(getPotionContents().withEffectAdded(effect));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(ID_EFFECT_COLOR, Integer.valueOf(-1));
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide()) {
      if (isInGround()) {
        if (this.inGroundTime % 5 == 0)
          makeParticle(1); 
      } else {
        makeParticle(2);
      } 
    } else if (isInGround() && this.inGroundTime != 0 && 
      !getPotionContents().equals(PotionContents.EMPTY) && this.inGroundTime >= 600) {
      level().broadcastEntityEvent(this, (byte)0);
      setPickupItemStack(new ItemStack(Items.ARROW));
    } 
  }
  
  private void makeParticle(int amount) {
    int colorValue = getColor();
    if (colorValue == -1 || amount <= 0)
      return; 
    for (int i = 0; i < amount; i++)
      level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, colorValue), getRandomX(0.5D), getRandomY(), getRandomZ(0.5D), 0.0D, 0.0D, 0.0D); 
  }
  
  public int getColor() {
    return this.entityData.get(ID_EFFECT_COLOR);
  }
  
  protected void doPostHurtEffects(LivingEntity mob) {
    super.doPostHurtEffects(mob);
    Entity effectSource = getEffectSource();
    PotionContents potionContents = getPotionContents();
    float durationScale = getPotionDurationScale();
    potionContents.forEachEffect(effect -> mob.addEffect(effect, effectSource), durationScale);
  }
  
  protected ItemStack getDefaultPickupItem() {
    return new ItemStack(Items.ARROW);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 0) {
      int colorValue = getColor();
      if (colorValue != -1) {
        float red = (float)(colorValue >> 16 & 0xFF) / 255.0F;
        float green = (float)(colorValue >> 8 & 0xFF) / 255.0F;
        float blue = (float)(colorValue >> 0 & 0xFF) / 255.0F;
        for (int i = 0; i < 20; i++)
          level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, red, green, blue), getRandomX(0.5D), getRandomY(), getRandomZ(0.5D), 0.0D, 0.0D, 0.0D); 
      } 
    } else {
      super.handleEntityEvent(id);
    } 
  }
}
