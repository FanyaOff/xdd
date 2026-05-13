package net.minecraft.world.item;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MaceItem extends Item {
  private static final int DEFAULT_ATTACK_DAMAGE = 5;
  
  private static final float DEFAULT_ATTACK_SPEED = -3.4F;
  
  public static final float SMASH_ATTACK_FALL_THRESHOLD = 1.5F;
  
  private static final float SMASH_ATTACK_HEAVY_THRESHOLD = 5.0F;
  
  public static final float SMASH_ATTACK_KNOCKBACK_RADIUS = 3.5F;
  
  private static final float SMASH_ATTACK_KNOCKBACK_POWER = 0.7F;
  
  public MaceItem(Item.Properties properties) {
    super(properties);
  }
  
  public static ItemAttributeModifiers createAttributes() {
    return ItemAttributeModifiers.builder()
      .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 5.0D, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
      .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -3.4000000953674316D, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
      .build();
  }
  
  public static Tool createToolProperties() {
    return new Tool(List.of(), 1.0F, 2, false);
  }
  
  public void hurtEnemy(ItemStack itemStack, LivingEntity mob, LivingEntity attacker) {
    if (canSmashAttack(attacker)) {
      ServerLevel level = (ServerLevel)attacker.level();
      attacker.setDeltaMovement(attacker.getDeltaMovement().with(Direction.Axis.Y, 0.009999999776482582D));
      attacker.setIgnoreFallDamageFromCurrentImpulse(true, calculateImpactPosition(attacker));
      if (attacker instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)attacker;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
      } 
      if (mob.onGround()) {
        if (attacker instanceof ServerPlayer) {
          ServerPlayer player = (ServerPlayer)attacker;
          player.setSpawnExtraParticlesOnFall(true);
        } 
        SoundEvent sound = (attacker.fallDistance > 5.0D) ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND;
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), sound, attacker.getSoundSource(), 1.0F, 1.0F);
      } else {
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.MACE_SMASH_AIR, attacker.getSoundSource(), 1.0F, 1.0F);
      } 
      knockback(level, attacker, mob);
    } 
  }
  
  private Vec3 calculateImpactPosition(LivingEntity attacker) {
    if (attacker.isIgnoringFallDamageFromCurrentImpulse() && attacker.currentImpulseImpactPos.y <= 
      (attacker.position()).y)
      return attacker.currentImpulseImpactPos; 
    return attacker.position();
  }
  
  public void postHurtEnemy(ItemStack itemStack, LivingEntity mob, LivingEntity attacker) {
    if (canSmashAttack(attacker))
      attacker.resetFallDistance(); 
  }
  
  public float getAttackDamageBonus(Entity victim, float ignoredDamage, DamageSource damageSource) {
    LivingEntity attacker;
    double damage;
    Entity entity = damageSource.getDirectEntity();
    if (entity instanceof LivingEntity) {
      attacker = (LivingEntity)entity;
    } else {
      return 0.0F;
    } 
    if (!canSmashAttack(attacker))
      return 0.0F; 
    double fallHeightThreshold1 = 3.0D;
    double fallHeightThreshold2 = 8.0D;
    double fallDistance = attacker.fallDistance;
    if (fallDistance <= 3.0D) {
      damage = 4.0D * fallDistance;
    } else if (fallDistance <= 8.0D) {
      damage = 12.0D + 2.0D * (fallDistance - 3.0D);
    } else {
      damage = 22.0D + fallDistance - 8.0D;
    } 
    Level level = attacker.level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      return (float)(damage + (double)EnchantmentHelper.modifyFallBasedDamage(serverLevel, attacker.getWeaponItem(), victim, damageSource, 0.0F) * fallDistance);
    } 
    return (float)damage;
  }
  
  private static void knockback(Level level, Entity attacker, Entity entity) {
    level.levelEvent(2013, entity.getOnPos(), 750);
    level.<LivingEntity>getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(3.5D), knockbackPredicate(attacker, entity))
      .forEach(nearby -> {
          Vec3 direction = nearby.position().subtract(entity.position());
          double knockbackPower = getKnockbackPower(attacker, nearby, direction);
          Vec3 knockbackVector = direction.normalize().scale(knockbackPower);
          if (knockbackPower > 0.0D) {
            nearby.push(knockbackVector.x, 0.699999988079071D, knockbackVector.z);
            if (nearby instanceof ServerPlayer) {
              ServerPlayer otherPlayer = (ServerPlayer)nearby;
              otherPlayer.connection.send(new ClientboundSetEntityMotionPacket(otherPlayer));
            } 
          } 
        });
  }
  
  private static Predicate<LivingEntity> knockbackPredicate(Entity attacker, Entity entity) {
    return nearby -> {
        assert false : "Decompilation failed at line #147 -> offsets [0]";
        assert false : "Decompilation failed at line #148 -> offsets [13]";
        assert false : "Decompilation failed at line #149 -> offsets [30]";
        assert false : "Decompilation failed at line #150 -> offsets [45]";
        assert false : "Decompilation failed at line #151 -> offsets [104]";
        assert false : "Decompilation failed at line #152 -> offsets [132]";
        assert false : "Decompilation failed at line #153 -> offsets [157]";
        assert false : "Decompilation failed at line #155 -> offsets [204]";
      };
  }
  
  private static double getKnockbackPower(Entity attacker, LivingEntity nearby, Vec3 direction) {
    return (3.5D - direction.length()) * 0.699999988079071D * (double)((attacker.fallDistance > 5.0D) ? 2 : true) * (1.0D - nearby.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
  }
  
  public static boolean canSmashAttack(LivingEntity attacker) {
    return (attacker.fallDistance > 1.5D && !attacker.isFallFlying());
  }
  
  public DamageSource getItemDamageSource(LivingEntity attacker) {
    if (canSmashAttack(attacker))
      return attacker.damageSources().mace(attacker); 
    return super.getItemDamageSource(attacker);
  }
}
