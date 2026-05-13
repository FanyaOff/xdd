package net.minecraft.world.entity.projectile.throwableitemprojectile;

import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownEnderpearl extends ThrowableItemProjectile {
  private long ticketTimer = 0L;
  
  public ThrownEnderpearl(EntityType<? extends ThrownEnderpearl> type, Level level) {
    super((EntityType)type, level);
  }
  
  public ThrownEnderpearl(Level level, LivingEntity mob, ItemStack itemStack) {
    super(EntityTypes.ENDER_PEARL, mob, level, itemStack);
  }
  
  protected Item getDefaultItem() {
    return Items.ENDER_PEARL;
  }
  
  protected void setOwner(EntityReference<Entity> owner) {
    deregisterFromCurrentOwner();
    super.setOwner(owner);
    registerToCurrentOwner();
  }
  
  private void deregisterFromCurrentOwner() {
    Entity entity = getOwner();
    if (entity instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)entity;
      serverPlayer.deregisterEnderPearl(this);
    } 
  }
  
  private void registerToCurrentOwner() {
    Entity entity = getOwner();
    if (entity instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)entity;
      serverPlayer.registerEnderPearl(this);
    } 
  }
  
  public Entity getOwner() {
    ServerLevel serverLevel;
    if (this.owner != null) {
      Level level = level();
      if (level instanceof ServerLevel) {
        serverLevel = (ServerLevel)level;
      } else {
        return super.getOwner();
      } 
    } else {
      return super.getOwner();
    } 
    return this.owner.getEntity(serverLevel, Entity.class);
  }
  
  private static Entity findOwnerIncludingDeadPlayer(ServerLevel serverLevel, UUID uuid) {
    Entity owner = serverLevel.getEntityInAnyDimension(uuid);
    if (owner != null)
      return owner; 
    return serverLevel.getServer().getPlayerList().getPlayer(uuid);
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    hitResult.getEntity().hurt(damageSources().thrown(this, getOwner()), 0.0F);
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    for (int i = 0; i < 32; i++)
      level().addParticle(ParticleTypes.PORTAL, getX(), getY() + this.random.nextDouble() * 2.0D, getZ(), this.random.nextGaussian(), 0.0D, this.random.nextGaussian()); 
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (!isRemoved()) {
        Entity owner = getOwner();
        if (owner == null || !isAllowedToTeleportOwner(owner, serverLevel)) {
          discard();
          return;
        } 
        Vec3 teleportPos = oldPosition();
        if (owner instanceof ServerPlayer) {
          ServerPlayer player = (ServerPlayer)owner;
          if (player.connection.isAcceptingMessages()) {
            if (this.random.nextFloat() < 0.05F && serverLevel.isSpawningMonsters() && serverLevel.getLevelData().getDifficulty() != Difficulty.PEACEFUL) {
              Endermite endermite = EntityTypes.ENDERMITE.create(serverLevel, EntitySpawnReason.TRIGGERED);
              if (endermite != null) {
                endermite.snapTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
                serverLevel.addFreshEntity(endermite);
              } 
            } 
            if (isOnPortalCooldown())
              owner.setPortalCooldown(); 
            ServerPlayer newOwner = player.teleport(new TeleportTransition(serverLevel, teleportPos, Vec3.ZERO, 0.0F, 0.0F, Relative.union(new Set[] { Relative.ROTATION, Relative.DELTA }), TeleportTransition.DO_NOTHING));
            if (newOwner != null) {
              newOwner.resetFallDistance();
              newOwner.resetCurrentImpulseContext();
              newOwner.hurtServer(player.level(), damageSources().enderPearl(), 5.0F);
            } 
            playSound(serverLevel, teleportPos);
          } 
        } else {
          Entity newOwner = owner.teleport(new TeleportTransition(serverLevel, teleportPos, owner.getDeltaMovement(), owner.getYRot(), owner.getXRot(), TeleportTransition.DO_NOTHING));
          if (newOwner != null)
            newOwner.resetFallDistance(); 
          if (newOwner instanceof LivingEntity) {
            LivingEntity livingEntity = (LivingEntity)newOwner;
            livingEntity.resetCurrentImpulseContext();
          } 
          playSound(serverLevel, teleportPos);
        } 
        discard();
        return;
      } 
    } 
  }
  
  private static boolean isAllowedToTeleportOwner(Entity owner, Level newLevel) {
    if (owner.level().dimension() == newLevel.dimension()) {
      if (owner instanceof LivingEntity) {
        LivingEntity livingOwner = (LivingEntity)owner;
        return (livingOwner.isAlive() && !livingOwner.isSleeping());
      } 
      return owner.isAlive();
    } 
    return owner.canUsePortal(true);
  }
  
  public void tick() {
    assert false : "Decompilation failed at line #168 -> offsets [0]";
    assert false : "Decompilation failed at line #169 -> offsets [20]";
    assert false : "Decompilation failed at line #170 -> offsets [24]";
    assert false : "Decompilation failed at line #173 -> offsets [25]";
    assert false : "Decompilation failed at line #174 -> offsets [36]";
    assert false : "Decompilation failed at line #177 -> offsets [47]";
    assert false : "Decompilation failed at line #179 -> offsets [71]";
    assert false : "Decompilation failed at line #180 -> offsets [125]";
    assert false : "Decompilation failed at line #182 -> offsets [132]";
    assert false : "Decompilation failed at line #185 -> offsets [136]";
    assert false : "Decompilation failed at line #186 -> offsets [143]";
    assert false : "Decompilation failed at line #189 -> offsets [144]";
    assert false : "Decompilation failed at line #190 -> offsets [153]";
    assert false : "Decompilation failed at line #191 -> offsets [184]";
    assert false : "Decompilation failed at line #192 -> offsets [193]";
    assert false : "Decompilation failed at line #193 -> offsets [208]";
    assert false : "Decompilation failed at line #196 -> offsets [218]";
  }
  
  private void playSound(Level level, Vec3 position) {
    level.playSound(null, position.x, position.y, position.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);
  }
  
  public Entity teleport(TeleportTransition transition) {
    Entity newEntity = super.teleport(transition);
    if (newEntity != null)
      newEntity.placePortalTicket(BlockPos.containing(newEntity.position())); 
    return newEntity;
  }
  
  public boolean canTeleport(Level from, Level to) {
    if (from.dimension() == Level.END && to.dimension() == Level.OVERWORLD) {
      Entity entity = getOwner();
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        return (super.canTeleport(from, to) && player.seenCredits);
      } 
    } 
    return super.canTeleport(from, to);
  }
  
  protected void onInsideBlock(BlockState state) {
    super.onInsideBlock(state);
    if (state.is(Blocks.END_GATEWAY)) {
      Entity entity = getOwner();
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        player.onInsideBlock(state);
      } 
    } 
  }
  
  public void onRemoval(Entity.RemovalReason reason) {
    if (reason != Entity.RemovalReason.UNLOADED_WITH_PLAYER)
      deregisterFromCurrentOwner(); 
    super.onRemoval(reason);
  }
  
  public void onAboveBubbleColumn(boolean dragDown, BlockPos pos) {
    Entity.handleOnAboveBubbleColumn(this, dragDown, pos);
  }
  
  public void onInsideBubbleColumn(boolean dragDown) {
    Entity.handleOnInsideBubbleColumn(this, dragDown);
  }
}
