package net.minecraft.world.effect;

import java.util.function.ToIntFunction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

class InfestedMobEffect extends MobEffect {
  private final float chanceToSpawn;
  
  private final ToIntFunction<RandomSource> spawnedCount;
  
  protected InfestedMobEffect(MobEffectCategory category, int color, float chanceToSpawn, ToIntFunction<RandomSource> spawnedCount) {
    super(category, color, ParticleTypes.INFESTED);
    this.chanceToSpawn = chanceToSpawn;
    this.spawnedCount = spawnedCount;
  }
  
  public void onMobHurt(ServerLevel level, LivingEntity mob, int amplifier, DamageSource source, float damage) {
    if (mob.getRandom().nextFloat() <= this.chanceToSpawn) {
      int count = this.spawnedCount.applyAsInt(mob.getRandom());
      for (int i = 0; i < count; i++)
        spawnSilverfish(level, mob, mob.getX(), mob.getY() + (double)mob.getBbHeight() / 2.0D, mob.getZ()); 
    } 
  }
  
  private void spawnSilverfish(ServerLevel level, LivingEntity mob, double x, double y, double z) {
    Silverfish silverfish = EntityTypes.SILVERFISH.create(level, EntitySpawnReason.TRIGGERED);
    if (silverfish == null)
      return; 
    RandomSource random = mob.getRandom();
    float angle = 1.5707964F;
    float randomAngle = Mth.randomBetween(random, -1.5707964F, 1.5707964F);
    Vector3f viewDirection = mob.getLookAngle().toVector3f().mul(0.3F).mul(1.0F, 1.5F, 1.0F).rotateY(randomAngle);
    silverfish.snapTo(x, y, z, level.getRandom().nextFloat() * 360.0F, 0.0F);
    silverfish.setDeltaMovement(new Vec3((Vector3fc)viewDirection));
    level.addFreshEntity(silverfish);
    silverfish.playSound(SoundEvents.SILVERFISH_HURT);
  }
}
