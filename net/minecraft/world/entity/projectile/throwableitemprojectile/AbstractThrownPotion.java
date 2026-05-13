package net.minecraft.world.entity.projectile.throwableitemprojectile;

import it.unimi.dsi.fastutil.doubles.DoubleDoubleImmutablePair;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public abstract class AbstractThrownPotion extends ThrowableItemProjectile {
  public static final double SPLASH_RANGE = 4.0D;
  
  protected static final double SPLASH_RANGE_SQ = 16.0D;
  
  public static final Predicate<LivingEntity> WATER_SENSITIVE_OR_ON_FIRE = livingEntity -> (livingEntity.isSensitiveToWater() || livingEntity.isOnFire());
  
  public AbstractThrownPotion(EntityType<? extends AbstractThrownPotion> type, Level level) {
    super((EntityType)type, level);
  }
  
  public AbstractThrownPotion(EntityType<? extends AbstractThrownPotion> type, Level level, LivingEntity owner, ItemStack itemStack) {
    super((EntityType)type, owner, level, itemStack);
  }
  
  public AbstractThrownPotion(EntityType<? extends AbstractThrownPotion> type, Level level, double x, double y, double z, ItemStack itemStack) {
    super((EntityType)type, x, y, z, level, itemStack);
  }
  
  protected double getDefaultGravity() {
    return 0.05D;
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    super.onHitBlock(hitResult);
    if (level().isClientSide())
      return; 
    ItemStack potionItemStack = getItem();
    Direction hitDirection = hitResult.getDirection();
    BlockPos blockHitPos = hitResult.getBlockPos();
    BlockPos blockEffectPos = blockHitPos.relative(hitDirection);
    PotionContents potion = potionItemStack.<PotionContents>getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    if (potion.is(Potions.WATER)) {
      dowseFire(blockEffectPos);
      dowseFire(blockEffectPos.relative(hitDirection.getOpposite()));
      for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL)
        dowseFire(blockEffectPos.relative(direction)); 
    } 
  }
  
  protected void onHit(HitResult hitResult) {
    ServerLevel level;
    super.onHit(hitResult);
    Level level1 = level();
    if (level1 instanceof ServerLevel) {
      level = (ServerLevel)level1;
    } else {
      return;
    } 
    ItemStack potionItemStack = getItem();
    PotionContents potion = potionItemStack.<PotionContents>getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    if (potion.is(Potions.WATER)) {
      onHitAsWater(level);
    } else if (potion.hasEffects()) {
      onHitAsPotion(level, potionItemStack, hitResult);
    } 
    int type = (potion.potion().isPresent() && potion.potion().get().value().hasInstantEffects()) ? 2007 : 2002;
    level.levelEvent(type, blockPosition(), potion.getColor());
    discard();
  }
  
  private void onHitAsWater(ServerLevel level) {
    AABB aabb = getBoundingBox().inflate(4.0D, 2.0D, 4.0D);
    List<LivingEntity> burningOrWaterSensitiveEntities = level().getEntitiesOfClass(LivingEntity.class, aabb, WATER_SENSITIVE_OR_ON_FIRE);
    for (LivingEntity entity : burningOrWaterSensitiveEntities) {
      double dist = distanceToSqr(entity);
      if (dist < 16.0D) {
        if (entity.isSensitiveToWater())
          entity.hurtServer(level, damageSources().indirectMagic(this, getOwner()), 1.0F); 
        if (entity.isOnFire() && entity.isAlive())
          entity.extinguishFire(); 
      } 
    } 
    List<Axolotl> axolotlEntities = level().getEntitiesOfClass(Axolotl.class, aabb);
    for (Axolotl axolotl : axolotlEntities)
      axolotl.rehydrate(); 
  }
  
  private void dowseFire(BlockPos pos) {
    BlockState blockState = level().getBlockState(pos);
    if (blockState.is(BlockTags.FIRE)) {
      level().destroyBlock(pos, false, this);
    } else if (AbstractCandleBlock.isLit(blockState)) {
      AbstractCandleBlock.extinguish(null, blockState, level(), pos);
    } else if (CampfireBlock.isLitCampfire(blockState)) {
      level().levelEvent(null, 1009, pos, 0);
      CampfireBlock.dowse(getOwner(), level(), pos, blockState);
      level().setBlockAndUpdate(pos, blockState.setValue(CampfireBlock.LIT, Boolean.valueOf(false)));
    } 
  }
  
  public DoubleDoubleImmutablePair calculateHorizontalHurtKnockbackDirection(LivingEntity hurtEntity, DamageSource damageSource) {
    double dx = (hurtEntity.position()).x - (position()).x;
    double dz = (hurtEntity.position()).z - (position()).z;
    return DoubleDoubleImmutablePair.of(dx, dz);
  }
  
  protected abstract void onHitAsPotion(ServerLevel paramServerLevel, ItemStack paramItemStack, HitResult paramHitResult);
}
