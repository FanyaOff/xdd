package net.minecraft.world.entity.projectile.hurtingprojectile;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SmallFireball extends Fireball {
  public SmallFireball(EntityType<? extends SmallFireball> type, Level level) {
    super((EntityType)type, level);
  }
  
  public SmallFireball(Level level, LivingEntity mob, Vec3 direction) {
    super(EntityTypes.SMALL_FIREBALL, mob, direction, level);
  }
  
  public SmallFireball(Level level, double x, double y, double z, Vec3 direction) {
    super(EntityTypes.SMALL_FIREBALL, x, y, z, direction, level);
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    ServerLevel serverLevel;
    super.onHitEntity(hitResult);
    Level level = level();
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return;
    } 
    Entity entity = hitResult.getEntity();
    Entity owner = getOwner();
    int remainingFireTicks = entity.getRemainingFireTicks();
    entity.igniteForSeconds(5.0F);
    DamageSource damageSource = damageSources().fireball(this, owner);
    if (!entity.hurtServer(serverLevel, damageSource, 5.0F)) {
      entity.setRemainingFireTicks(remainingFireTicks);
    } else {
      EnchantmentHelper.doPostAttackEffects(serverLevel, entity, damageSource);
    } 
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    ServerLevel serverLevel;
    super.onHitBlock(hitResult);
    Level level = level();
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return;
    } 
    Entity owner = getOwner();
    if (!(owner instanceof net.minecraft.world.entity.Mob) || serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
      BlockPos pos = hitResult.getBlockPos().relative(hitResult.getDirection());
      if (level().isEmptyBlock(pos))
        level().setBlockAndUpdate(pos, BaseFireBlock.getState(level(), pos)); 
    } 
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    if (!level().isClientSide())
      discard(); 
  }
}
