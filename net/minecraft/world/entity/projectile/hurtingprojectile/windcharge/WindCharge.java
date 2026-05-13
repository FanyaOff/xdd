package net.minecraft.world.entity.projectile.hurtingprojectile.windcharge;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;

public class WindCharge extends AbstractWindCharge {
  private static final ExplosionDamageCalculator EXPLOSION_DAMAGE_CALCULATOR = new SimpleExplosionDamageCalculator(true, false, 

      
      Optional.of(Float.valueOf(1.22F)), 
      BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity()));
  
  private static final float RADIUS = 1.2F;
  
  private static final float MIN_CAMERA_DISTANCE_SQUARED = Mth.square(3.5F);
  
  private int noDeflectTicks = 5;
  
  public WindCharge(EntityType<? extends AbstractWindCharge> type, Level level) {
    super(type, level);
  }
  
  public WindCharge(Player player, Level level, double x, double y, double z) {
    super(EntityTypes.WIND_CHARGE, level, player, x, y, z);
  }
  
  public WindCharge(Level level, double x, double y, double z, Vec3 direction) {
    super(EntityTypes.WIND_CHARGE, x, y, z, direction, level);
  }
  
  public void tick() {
    super.tick();
    if (this.noDeflectTicks > 0)
      this.noDeflectTicks--; 
  }
  
  public boolean deflect(ProjectileDeflection deflection, Entity deflectingEntity, EntityReference<Entity> newOwner, boolean byAttack) {
    if (this.noDeflectTicks > 0)
      return false; 
    return super.deflect(deflection, deflectingEntity, newOwner, byAttack);
  }
  
  protected void explode(Vec3 position) {
    level().explode(this, null, EXPLOSION_DAMAGE_CALCULATOR, position.x(), position.y(), position.z(), 1.2F, false, Level.ExplosionInteraction.TRIGGER, ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_LARGE, WeightedList.of(), SoundEvents.WIND_CHARGE_BURST);
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    if (this.tickCount < 2 && distance < (double)MIN_CAMERA_DISTANCE_SQUARED)
      return false; 
    return super.shouldRenderAtSqrDistance(distance);
  }
}
