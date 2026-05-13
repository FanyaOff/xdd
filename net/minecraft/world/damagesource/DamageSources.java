package net.minecraft.world.damagesource;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.Vec3;

public class DamageSources {
  private final Registry<DamageType> damageTypes;
  
  private final DamageSource inFire;
  
  private final DamageSource campfire;
  
  private final DamageSource lightningBolt;
  
  private final DamageSource onFire;
  
  private final DamageSource lava;
  
  private final DamageSource hotFloor;
  
  private final DamageSource inWall;
  
  private final DamageSource cramming;
  
  private final DamageSource drown;
  
  private final DamageSource starve;
  
  private final DamageSource cactus;
  
  private final DamageSource fall;
  
  private final DamageSource enderPearl;
  
  private final DamageSource flyIntoWall;
  
  private final DamageSource fellOutOfWorld;
  
  private final DamageSource generic;
  
  private final DamageSource magic;
  
  private final DamageSource wither;
  
  private final DamageSource dragonBreath;
  
  private final DamageSource dryOut;
  
  private final DamageSource sweetBerryBush;
  
  private final DamageSource freeze;
  
  private final DamageSource stalagmite;
  
  private final DamageSource outsideBorder;
  
  private final DamageSource genericKill;
  
  public DamageSources(RegistryAccess registries) {
    this.damageTypes = registries.lookupOrThrow(Registries.DAMAGE_TYPE);
    this.inFire = source(DamageTypes.IN_FIRE);
    this.campfire = source(DamageTypes.CAMPFIRE);
    this.lightningBolt = source(DamageTypes.LIGHTNING_BOLT);
    this.onFire = source(DamageTypes.ON_FIRE);
    this.lava = source(DamageTypes.LAVA);
    this.hotFloor = source(DamageTypes.HOT_FLOOR);
    this.inWall = source(DamageTypes.IN_WALL);
    this.cramming = source(DamageTypes.CRAMMING);
    this.drown = source(DamageTypes.DROWN);
    this.starve = source(DamageTypes.STARVE);
    this.cactus = source(DamageTypes.CACTUS);
    this.fall = source(DamageTypes.FALL);
    this.enderPearl = source(DamageTypes.ENDER_PEARL);
    this.flyIntoWall = source(DamageTypes.FLY_INTO_WALL);
    this.fellOutOfWorld = source(DamageTypes.FELL_OUT_OF_WORLD);
    this.generic = source(DamageTypes.GENERIC);
    this.magic = source(DamageTypes.MAGIC);
    this.wither = source(DamageTypes.WITHER);
    this.dragonBreath = source(DamageTypes.DRAGON_BREATH);
    this.dryOut = source(DamageTypes.DRY_OUT);
    this.sweetBerryBush = source(DamageTypes.SWEET_BERRY_BUSH);
    this.freeze = source(DamageTypes.FREEZE);
    this.stalagmite = source(DamageTypes.STALAGMITE);
    this.outsideBorder = source(DamageTypes.OUTSIDE_BORDER);
    this.genericKill = source(DamageTypes.GENERIC_KILL);
  }
  
  private DamageSource source(ResourceKey<DamageType> key) {
    return new DamageSource(this.damageTypes.getOrThrow(key));
  }
  
  private DamageSource source(ResourceKey<DamageType> key, Entity cause) {
    return new DamageSource(this.damageTypes.getOrThrow(key), cause);
  }
  
  private DamageSource source(ResourceKey<DamageType> key, Entity directEntity, Entity causingEntity) {
    return new DamageSource(this.damageTypes.getOrThrow(key), directEntity, causingEntity);
  }
  
  public DamageSource inFire() {
    return this.inFire;
  }
  
  public DamageSource campfire() {
    return this.campfire;
  }
  
  public DamageSource lightningBolt() {
    return this.lightningBolt;
  }
  
  public DamageSource onFire() {
    return this.onFire;
  }
  
  public DamageSource lava() {
    return this.lava;
  }
  
  public DamageSource hotFloor() {
    return this.hotFloor;
  }
  
  public DamageSource inWall() {
    return this.inWall;
  }
  
  public DamageSource cramming() {
    return this.cramming;
  }
  
  public DamageSource drown() {
    return this.drown;
  }
  
  public DamageSource starve() {
    return this.starve;
  }
  
  public DamageSource cactus() {
    return this.cactus;
  }
  
  public DamageSource fall() {
    return this.fall;
  }
  
  public DamageSource enderPearl() {
    return this.enderPearl;
  }
  
  public DamageSource flyIntoWall() {
    return this.flyIntoWall;
  }
  
  public DamageSource fellOutOfWorld() {
    return this.fellOutOfWorld;
  }
  
  public DamageSource generic() {
    return this.generic;
  }
  
  public DamageSource magic() {
    return this.magic;
  }
  
  public DamageSource wither() {
    return this.wither;
  }
  
  public DamageSource dragonBreath() {
    return this.dragonBreath;
  }
  
  public DamageSource dryOut() {
    return this.dryOut;
  }
  
  public DamageSource sweetBerryBush() {
    return this.sweetBerryBush;
  }
  
  public DamageSource freeze() {
    return this.freeze;
  }
  
  public DamageSource stalagmite() {
    return this.stalagmite;
  }
  
  public DamageSource fallingBlock(Entity entity) {
    return source(DamageTypes.FALLING_BLOCK, entity);
  }
  
  public DamageSource anvil(Entity entity) {
    return source(DamageTypes.FALLING_ANVIL, entity);
  }
  
  public DamageSource fallingStalactite(Entity entity) {
    return source(DamageTypes.FALLING_STALACTITE, entity);
  }
  
  public DamageSource sting(LivingEntity mob) {
    return source(DamageTypes.STING, mob);
  }
  
  public DamageSource mobAttack(LivingEntity mob) {
    return source(DamageTypes.MOB_ATTACK, mob);
  }
  
  public DamageSource noAggroMobAttack(LivingEntity mob) {
    return source(DamageTypes.MOB_ATTACK_NO_AGGRO, mob);
  }
  
  public DamageSource playerAttack(Player player) {
    return source(DamageTypes.PLAYER_ATTACK, player);
  }
  
  public DamageSource arrow(AbstractArrow arrow, Entity owner) {
    return source(DamageTypes.ARROW, arrow, owner);
  }
  
  public DamageSource trident(Entity trident, Entity owner) {
    return source(DamageTypes.TRIDENT, trident, owner);
  }
  
  public DamageSource mobProjectile(Entity entity, LivingEntity mob) {
    return source(DamageTypes.MOB_PROJECTILE, entity, mob);
  }
  
  public DamageSource spit(Entity entity, LivingEntity mob) {
    return source(DamageTypes.SPIT, entity, mob);
  }
  
  public DamageSource windCharge(Entity entity, LivingEntity mob) {
    return source(DamageTypes.WIND_CHARGE, entity, mob);
  }
  
  public DamageSource fireworks(FireworkRocketEntity rocket, Entity owner) {
    return source(DamageTypes.FIREWORKS, rocket, owner);
  }
  
  public DamageSource fireball(Fireball fireball, Entity owner) {
    if (owner == null)
      return source(DamageTypes.UNATTRIBUTED_FIREBALL, fireball); 
    return source(DamageTypes.FIREBALL, fireball, owner);
  }
  
  public DamageSource witherSkull(WitherSkull witherSkull, Entity owner) {
    return source(DamageTypes.WITHER_SKULL, witherSkull, owner);
  }
  
  public DamageSource thrown(Entity entity, Entity owner) {
    return source(DamageTypes.THROWN, entity, owner);
  }
  
  public DamageSource indirectMagic(Entity entity, Entity owner) {
    return source(DamageTypes.INDIRECT_MAGIC, entity, owner);
  }
  
  public DamageSource thorns(Entity source) {
    return source(DamageTypes.THORNS, source);
  }
  
  public DamageSource explosion(Explosion explosion) {
    return (explosion != null) ? explosion(explosion.getDirectSourceEntity(), explosion.getIndirectSourceEntity()) : explosion(null, null);
  }
  
  public DamageSource explosion(Entity entity, Entity cause) {
    return source((cause != null && entity != null) ? DamageTypes.PLAYER_EXPLOSION : DamageTypes.EXPLOSION, entity, cause);
  }
  
  public DamageSource sonicBoom(Entity entity) {
    return source(DamageTypes.SONIC_BOOM, entity);
  }
  
  public DamageSource badRespawnPointExplosion(Vec3 boomPos) {
    return new DamageSource(this.damageTypes.getOrThrow(DamageTypes.BAD_RESPAWN_POINT), boomPos);
  }
  
  public DamageSource outOfBorder() {
    return this.outsideBorder;
  }
  
  public DamageSource genericKill() {
    return this.genericKill;
  }
  
  public DamageSource mace(Entity owner) {
    return source(DamageTypes.MACE_SMASH, owner);
  }
}
