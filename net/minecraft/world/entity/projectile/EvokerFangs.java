package net.minecraft.world.entity.projectile;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EvokerFangs extends Entity implements TraceableEntity {
  public static final int ATTACK_DURATION = 20;
  
  public static final int LIFE_OFFSET = 2;
  
  public static final int ATTACK_TRIGGER_TICKS = 14;
  
  private static final int DEFAULT_WARMUP_DELAY = 0;
  
  private int warmupDelayTicks = 0;
  
  private boolean sentSpikeEvent;
  
  private int lifeTicks = 22;
  
  private boolean clientSideAttackStarted;
  
  private EntityReference<LivingEntity> owner;
  
  public EvokerFangs(EntityType<? extends EvokerFangs> type, Level level) {
    super(type, level);
  }
  
  public EvokerFangs(Level level, double x, double y, double z, float rotaionRadians, int warmupDelayTicks, LivingEntity owner) {
    this(EntityTypes.EVOKER_FANGS, level);
    this.warmupDelayTicks = warmupDelayTicks;
    setOwner(owner);
    setYRot(rotaionRadians * 57.295776F);
    setPos(x, y, z);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
  
  public void setOwner(LivingEntity owner) {
    this.owner = EntityReference.of(owner);
  }
  
  public LivingEntity getOwner() {
    return EntityReference.getLivingEntity(this.owner, level());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    this.warmupDelayTicks = input.getIntOr("Warmup", 0);
    this.owner = EntityReference.read(input, "Owner");
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.putInt("Warmup", this.warmupDelayTicks);
    EntityReference.store(this.owner, output, "Owner");
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide()) {
      if (this.clientSideAttackStarted) {
        this.lifeTicks--;
        if (this.lifeTicks == 14)
          for (int i = 0; i < 12; i++) {
            double x = getX() + (this.random.nextDouble() * 2.0D - 1.0D) * (double)getBbWidth() * 0.5D;
            double y = getY() + 0.05D + this.random.nextDouble();
            double z = getZ() + (this.random.nextDouble() * 2.0D - 1.0D) * (double)getBbWidth() * 0.5D;
            double xd = (this.random.nextDouble() * 2.0D - 1.0D) * 0.3D;
            double yd = 0.3D + this.random.nextDouble() * 0.3D;
            double zd = (this.random.nextDouble() * 2.0D - 1.0D) * 0.3D;
            level().addParticle(ParticleTypes.CRIT, x, y + 1.0D, z, xd, yd, zd);
          }  
      } 
    } else if (--this.warmupDelayTicks < 0) {
      if (this.warmupDelayTicks == -8) {
        List<LivingEntity> entities = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.2D, 0.0D, 0.2D));
        for (LivingEntity entity : entities)
          dealDamageTo(entity); 
      } 
      if (!this.sentSpikeEvent) {
        level().broadcastEntityEvent(this, (byte)4);
        this.sentSpikeEvent = true;
      } 
      if (--this.lifeTicks < 0)
        discard(); 
    } 
  }
  
  private void dealDamageTo(LivingEntity entity) {
    LivingEntity currentOwner = getOwner();
    if (!entity.isAlive() || entity.isInvulnerable() || entity == currentOwner)
      return; 
    if (currentOwner == null) {
      entity.hurt(damageSources().magic(), 6.0F);
    } else {
      if (currentOwner.isAlliedTo(entity))
        return; 
      DamageSource damageSource = damageSources().indirectMagic(this, currentOwner);
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        if (entity.hurtServer(serverLevel, damageSource, 6.0F))
          EnchantmentHelper.doPostAttackEffects(serverLevel, entity, damageSource); 
      } 
    } 
  }
  
  public void handleEntityEvent(byte id) {
    super.handleEntityEvent(id);
    if (id == 4) {
      this.clientSideAttackStarted = true;
      if (!isSilent())
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.EVOKER_FANGS_ATTACK, getSoundSource(), 1.0F, this.random.nextFloat() * 0.2F + 0.85F, false); 
    } 
  }
  
  public float getAnimationProgress(float a) {
    if (!this.clientSideAttackStarted)
      return 0.0F; 
    int remainingLife = this.lifeTicks - 2;
    if (remainingLife <= 0)
      return 1.0F; 
    return 1.0F - ((float)remainingLife - a) / 20.0F;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
}
