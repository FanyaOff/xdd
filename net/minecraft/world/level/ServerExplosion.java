package net.minecraft.world.level;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ServerExplosion implements Explosion {
  private static final ExplosionDamageCalculator EXPLOSION_DAMAGE_CALCULATOR = new ExplosionDamageCalculator();
  
  private static final int MAX_DROPS_PER_COMBINED_STACK = 16;
  
  private static final float LARGE_EXPLOSION_RADIUS = 2.0F;
  
  private final boolean fire;
  
  private final Explosion.BlockInteraction blockInteraction;
  
  private final ServerLevel level;
  
  private final Vec3 center;
  
  private final Entity source;
  
  private final float radius;
  
  private final DamageSource damageSource;
  
  private final ExplosionDamageCalculator damageCalculator;
  
  private final Map<Player, Vec3> hitPlayers = new HashMap<>();
  
  public ServerExplosion(ServerLevel level, Entity source, DamageSource damageSource, ExplosionDamageCalculator damageCalculator, Vec3 center, float radius, boolean fire, Explosion.BlockInteraction blockInteraction) {
    this.level = level;
    this.source = source;
    this.radius = radius;
    this.center = center;
    this.fire = fire;
    this.blockInteraction = blockInteraction;
    this.damageSource = (damageSource == null) ? level.damageSources().explosion(this) : damageSource;
    this.damageCalculator = (damageCalculator == null) ? makeDamageCalculator(source) : damageCalculator;
  }
  
  private ExplosionDamageCalculator makeDamageCalculator(Entity source) {
    return (source == null) ? EXPLOSION_DAMAGE_CALCULATOR : new EntityBasedExplosionDamageCalculator(source);
  }
  
  public static float getSeenPercent(Vec3 center, Entity entity) {
    AABB bb = entity.getBoundingBox();
    double xs = 1.0D / ((bb.maxX - bb.minX) * 2.0D + 1.0D);
    double ys = 1.0D / ((bb.maxY - bb.minY) * 2.0D + 1.0D);
    double zs = 1.0D / ((bb.maxZ - bb.minZ) * 2.0D + 1.0D);
    double xOffset = (1.0D - Math.floor(1.0D / xs) * xs) / 2.0D;
    double zOffset = (1.0D - Math.floor(1.0D / zs) * zs) / 2.0D;
    if (xs < 0.0D || ys < 0.0D || zs < 0.0D)
      return 0.0F; 
    int hits = 0;
    int count = 0;
    for (double xx = 0.0D; xx <= 1.0D; xx += xs) {
      for (double yy = 0.0D; yy <= 1.0D; yy += ys) {
        for (double zz = 0.0D; zz <= 1.0D; zz += zs) {
          double x = Mth.lerp(xx, bb.minX, bb.maxX);
          double y = Mth.lerp(yy, bb.minY, bb.maxY);
          double z = Mth.lerp(zz, bb.minZ, bb.maxZ);
          Vec3 from = new Vec3(x + xOffset, y, z + zOffset);
          if (entity.level().clip(new ClipContext(from, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS)
            hits++; 
          count++;
        } 
      } 
    } 
    return (float)hits / (float)count;
  }
  
  public float radius() {
    return this.radius;
  }
  
  public Vec3 center() {
    return this.center;
  }
  
  private List<BlockPos> calculateExplodedPositions() {
    Set<BlockPos> toBlowSet = new HashSet<>();
    int size = 16;
    for (int xx = 0; xx < 16; xx++) {
      for (int yy = 0; yy < 16; yy++) {
        for (int zz = 0; zz < 16; zz++) {
          if (xx == 0 || xx == 15 || yy == 0 || yy == 15 || zz == 0 || zz == 15) {
            double xd = (double)((float)xx / 15.0F * 2.0F - 1.0F);
            double yd = (double)((float)yy / 15.0F * 2.0F - 1.0F);
            double zd = (double)((float)zz / 15.0F * 2.0F - 1.0F);
            double d = Math.sqrt(xd * xd + yd * yd + zd * zd);
            xd /= d;
            yd /= d;
            zd /= d;
            float remainingPower = this.radius * (0.7F + this.level.random.nextFloat() * 0.6F);
            double xp = this.center.x;
            double yp = this.center.y;
            double zp = this.center.z;
            float stepSize = 0.3F;
            while (remainingPower > 0.0F) {
              BlockPos pos = BlockPos.containing(xp, yp, zp);
              BlockState block = this.level.getBlockState(pos);
              FluidState fluid = this.level.getFluidState(pos);
              if (!this.level.isInWorldBounds(pos))
                break; 
              Optional<Float> resistance = this.damageCalculator.getBlockExplosionResistance(this, this.level, pos, block, fluid);
              if (resistance.isPresent())
                remainingPower -= (resistance.get() + 0.3F) * 0.3F; 
              if (remainingPower > 0.0F && this.damageCalculator.shouldBlockExplode(this, this.level, pos, block, remainingPower))
                toBlowSet.add(pos); 
              xp += xd * 0.30000001192092896D;
              yp += yd * 0.30000001192092896D;
              zp += zd * 0.30000001192092896D;
              remainingPower -= 0.22500001F;
            } 
          } 
        } 
      } 
    } 
    return new ObjectArrayList(toBlowSet);
  }
  
  private void hurtEntities() {
    if (this.radius < 1.0E-5F)
      return; 
    float doubleRadius = this.radius * 2.0F;
    int x0 = Mth.floor(this.center.x - (double)doubleRadius - 1.0D);
    int x1 = Mth.floor(this.center.x + (double)doubleRadius + 1.0D);
    int y0 = Mth.floor(this.center.y - (double)doubleRadius - 1.0D);
    int y1 = Mth.floor(this.center.y + (double)doubleRadius + 1.0D);
    int z0 = Mth.floor(this.center.z - (double)doubleRadius - 1.0D);
    int z1 = Mth.floor(this.center.z + (double)doubleRadius + 1.0D);
    List<Entity> entities = this.level.getEntities(this.source, new AABB((double)x0, (double)y0, (double)z0, (double)x1, (double)y1, (double)z1));
    for (Entity entity : entities) {
      if (entity.ignoreExplosion(this))
        continue; 
      double dist = Math.sqrt(entity.distanceToSqr(this.center)) / (double)doubleRadius;
      if (dist > 1.0D)
        continue; 
      Vec3 entityOrigin = (entity instanceof net.minecraft.world.entity.item.PrimedTnt) ? entity.position() : entity.getEyePosition();
      Vec3 direction = entityOrigin.subtract(this.center).normalize();
      boolean shouldDamageEntity = this.damageCalculator.shouldDamageEntity(this, entity);
      float knockbackMultiplier = this.damageCalculator.getKnockbackMultiplier(entity);
      float exposure = (shouldDamageEntity || knockbackMultiplier != 0.0F) ? getSeenPercent(this.center, entity) : 0.0F;
      if (shouldDamageEntity)
        entity.hurtServer(this.level, this.damageSource, this.damageCalculator.getEntityDamageAmount(this, entity, exposure)); 
      LivingEntity livingEntity = (LivingEntity)entity;
      double knockbackResistance = (entity instanceof LivingEntity) ? livingEntity.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE) : 0.0D;
      double knockbackPower = (1.0D - dist) * (double)exposure * (double)knockbackMultiplier * (1.0D - knockbackResistance);
      Vec3 knockback = direction.scale(knockbackPower);
      entity.push(knockback);
      if (entity.is(EntityTypeTags.REDIRECTABLE_PROJECTILE) && entity instanceof Projectile) {
        Projectile projectile = (Projectile)entity;
        projectile.setOwner(this.damageSource.getEntity());
      } else if (entity instanceof Player) {
        Player player = (Player)entity;
        if (!player.isSpectator() && (!player.isCreative() || !(player.getAbilities()).flying))
          this.hitPlayers.put(player, knockback); 
      } 
      entity.onExplosionHit(this.source);
    } 
  }
  
  private void interactWithBlocks(List<BlockPos> targetBlocks) {
    List<StackCollector> stacks = new ArrayList<>();
    Util.shuffle(targetBlocks, this.level.random);
    for (BlockPos pos : targetBlocks)
      this.level.getBlockState(pos).onExplosionHit(this.level, pos, this, (stack, position) -> addOrAppendStack(stacks, stack, position)); 
    for (StackCollector stack : stacks)
      Block.popResource(this.level, stack.pos, stack.stack); 
  }
  
  private void createFire(List<BlockPos> targetBlocks) {
    for (BlockPos pos : targetBlocks) {
      if (this.level.random.nextInt(3) == 0 && this.level.getBlockState(pos).isAir() && this.level.getBlockState(pos.below()).isSolidRender())
        this.level.setBlockAndUpdate(pos, BaseFireBlock.getState(this.level, pos)); 
    } 
  }
  
  public int explode() {
    this.level.gameEvent(this.source, GameEvent.EXPLODE, this.center);
    List<BlockPos> toBlow = calculateExplodedPositions();
    hurtEntities();
    if (interactsWithBlocks()) {
      ProfilerFiller profiler = Profiler.get();
      profiler.push("explosion_blocks");
      interactWithBlocks(toBlow);
      profiler.pop();
    } 
    if (this.fire)
      createFire(toBlow); 
    return toBlow.size();
  }
  
  private static class StackCollector {
    private final BlockPos pos;
    
    private ItemStack stack;
    
    private StackCollector(BlockPos pos, ItemStack stack) {
      this.pos = pos;
      this.stack = stack;
    }
    
    public void tryMerge(ItemStack input) {
      if (ItemEntity.areMergable(this.stack, input))
        this.stack = ItemEntity.merge(this.stack, input, 16); 
    }
  }
  
  private static void addOrAppendStack(List<StackCollector> stacks, ItemStack stack, BlockPos pos) {
    for (StackCollector stackCollector : stacks) {
      stackCollector.tryMerge(stack);
      if (stack.isEmpty())
        return; 
    } 
    stacks.add(new StackCollector(pos, stack));
  }
  
  private boolean interactsWithBlocks() {
    return (this.blockInteraction != Explosion.BlockInteraction.KEEP);
  }
  
  public Map<Player, Vec3> getHitPlayers() {
    return this.hitPlayers;
  }
  
  public ServerLevel level() {
    return this.level;
  }
  
  public LivingEntity getIndirectSourceEntity() {
    return Explosion.getIndirectSourceEntity(this.source);
  }
  
  public Entity getDirectSourceEntity() {
    return this.source;
  }
  
  public DamageSource getDamageSource() {
    return this.damageSource;
  }
  
  public Explosion.BlockInteraction getBlockInteraction() {
    return this.blockInteraction;
  }
  
  public boolean canTriggerBlocks() {
    if (this.blockInteraction != Explosion.BlockInteraction.TRIGGER_BLOCK)
      return false; 
    if (this.source != null && this.source.is(EntityTypes.BREEZE_WIND_CHARGE))
      return this.level.getGameRules().get(GameRules.MOB_GRIEFING); 
    return true;
  }
  
  public boolean shouldAffectBlocklikeEntities() {
    boolean mobGriefingEnabled = this.level.getGameRules().get(GameRules.MOB_GRIEFING);
    boolean isNotWindCharge = (this.source == null || (!this.source.is(EntityTypes.BREEZE_WIND_CHARGE) && !this.source.is(EntityTypes.WIND_CHARGE)));
    if (mobGriefingEnabled)
      return isNotWindCharge; 
    return (this.blockInteraction.shouldAffectBlocklikeEntities() && isNotWindCharge);
  }
  
  public boolean isSmall() {
    return (this.radius < 2.0F || !interactsWithBlocks());
  }
}
