package net.minecraft.world.entity.projectile.throwableitemprojectile;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;

public class ThrownSplashPotion extends AbstractThrownPotion {
  public ThrownSplashPotion(EntityType<? extends ThrownSplashPotion> type, Level level) {
    super((EntityType)type, level);
  }
  
  public ThrownSplashPotion(Level level, LivingEntity owner, ItemStack itemStack) {
    super(EntityTypes.SPLASH_POTION, level, owner, itemStack);
  }
  
  public ThrownSplashPotion(Level level, double x, double y, double z, ItemStack itemStack) {
    super(EntityTypes.SPLASH_POTION, level, x, y, z, itemStack);
  }
  
  protected Item getDefaultItem() {
    return Items.SPLASH_POTION;
  }
  
  public void onHitAsPotion(ServerLevel level, ItemStack potionItem, HitResult hitResult) {
    PotionContents contents = potionItem.<PotionContents>getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    float durationScale = potionItem.getOrDefault(DataComponents.POTION_DURATION_SCALE, Float.valueOf(1.0F));
    Iterable<MobEffectInstance> mobEffects = contents.getAllEffects();
    AABB potionAabb = getBoundingBox().move(hitResult.getLocation().subtract(position()));
    AABB effectAabb = potionAabb.inflate(4.0D, 2.0D, 4.0D);
    List<LivingEntity> entities = level().getEntitiesOfClass(LivingEntity.class, effectAabb);
    float margin = ProjectileUtil.computeMargin(this);
    if (!entities.isEmpty()) {
      Entity effectSource = getEffectSource();
      for (LivingEntity entity : entities) {
        if (!entity.isAffectedByPotions())
          continue; 
        double dist = potionAabb.distanceToSqr(entity.getBoundingBox().inflate((double)margin));
        if (dist < 16.0D) {
          double scale = 1.0D - Math.sqrt(dist) / 4.0D;
          for (MobEffectInstance effectInstance : mobEffects) {
            Holder<MobEffect> effect = effectInstance.getEffect();
            if (effect.value().isInstantaneous()) {
              effect.value().applyInstantaneousEffect(level, this, getOwner(), entity, effectInstance.getAmplifier(), scale);
              continue;
            } 
            int duration = effectInstance.mapDuration(d -> (int)(scale * (double)d * (double)durationScale + 0.5D));
            MobEffectInstance newEffect = new MobEffectInstance(effect, duration, effectInstance.getAmplifier(), effectInstance.isAmbient(), effectInstance.isVisible());
            if (!newEffect.endsWithin(20))
              entity.addEffect(newEffect, effectSource); 
          } 
        } 
      } 
    } 
  }
}
