package net.minecraft.world.entity.monster.illager;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

public class Illusioner extends SpellcasterIllager implements RangedAttackMob {
  private static final int NUM_ILLUSIONS = 4;
  
  private static final int ILLUSION_TRANSITION_TICKS = 3;
  
  public static final int ILLUSION_SPREAD = 3;
  
  private int clientSideIllusionTicks;
  
  public Illusioner(EntityType<? extends Illusioner> type, Level level) {
    super((EntityType)type, level);
    for (int i = 0; i < 4; i++) {
      this.clientSideIllusionOffsets[0][i] = Vec3.ZERO;
      this.clientSideIllusionOffsets[1][i] = Vec3.ZERO;
    } 
  }
  
  private final Vec3[][] clientSideIllusionOffsets = new Vec3[2][4];
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new SpellcasterIllager.SpellcasterCastingSpellGoal(this));
    this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Creaking.class, 8.0F, 1.0D, 1.2D));
    this.goalSelector.addGoal(4, new IllusionerMirrorSpellGoal());
    this.goalSelector.addGoal(5, new IllusionerBlindnessSpellGoal());
    this.goalSelector.addGoal(6, new RangedBowAttackGoal(this, 0.5D, 20, 15.0F));
    this.goalSelector.addGoal(8, new RandomStrollGoal(this, 0.6D));
    this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 3.0F, 1.0F));
    this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[] { Raider.class }).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<Player>(this, Player.class, true).setUnseenMemoryTicks(300));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<AbstractVillager>(this, AbstractVillager.class, false).setUnseenMemoryTicks(300));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<IronGolem>(this, IronGolem.class, false).setUnseenMemoryTicks(300));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.5D)
      .add(Attributes.FOLLOW_RANGE, 18.0D)
      .add(Attributes.MAX_HEALTH, 32.0D);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public void aiStep() {
    super.aiStep();
    if (level().isClientSide() && isInvisible()) {
      this.clientSideIllusionTicks--;
      if (this.clientSideIllusionTicks < 0)
        this.clientSideIllusionTicks = 0; 
      if (this.hurtTime == 1 || this.tickCount % 1200 == 0) {
        this.clientSideIllusionTicks = 3;
        float minSpread = -6.0F;
        int spreadSpan = 13;
        for (int j = 0; j < 4; j++) {
          this.clientSideIllusionOffsets[0][j] = this.clientSideIllusionOffsets[1][j];
          this.clientSideIllusionOffsets[1][j] = new Vec3((double)(-6.0F + (float)this.random.nextInt(13)) * 0.5D, (double)Math.max(0, this.random.nextInt(6) - 4), (double)(-6.0F + (float)this.random.nextInt(13)) * 0.5D);
        } 
        for (int i = 0; i < 16; i++)
          level().addParticle(ParticleTypes.CLOUD, getRandomX(0.5D), getRandomY(), getZ(0.5D), 0.0D, 0.0D, 0.0D); 
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, getSoundSource(), 1.0F, 1.0F, false);
      } else if (this.hurtTime == this.hurtDuration - 1) {
        this.clientSideIllusionTicks = 3;
        for (int i = 0; i < 4; i++) {
          this.clientSideIllusionOffsets[0][i] = this.clientSideIllusionOffsets[1][i];
          this.clientSideIllusionOffsets[1][i] = new Vec3(0.0D, 0.0D, 0.0D);
        } 
      } 
    } 
  }
  
  public SoundEvent getCelebrateSound() {
    return SoundEvents.ILLUSIONER_AMBIENT;
  }
  
  public Vec3[] getIllusionOffsets(float a) {
    if (this.clientSideIllusionTicks <= 0)
      return this.clientSideIllusionOffsets[1]; 
    double scale = (double)(((float)this.clientSideIllusionTicks - a) / 3.0F);
    scale = Math.pow(scale, 0.25D);
    Vec3[] offsets = new Vec3[4];
    for (int i = 0; i < 4; i++)
      offsets[i] = this.clientSideIllusionOffsets[1][i].scale(1.0D - scale).add(this.clientSideIllusionOffsets[0][i].scale(scale)); 
    return offsets;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.ILLUSIONER_AMBIENT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ILLUSIONER_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ILLUSIONER_HURT;
  }
  
  protected SoundEvent getCastingSoundEvent() {
    return SoundEvents.ILLUSIONER_CAST_SPELL;
  }
  
  public void applyRaidBuffs(ServerLevel level, int wave, boolean isCaptain) {}
  
  private class IllusionerMirrorSpellGoal extends SpellcasterIllager.SpellcasterUseSpellGoal {
    public boolean canUse() {
      if (!super.canUse())
        return false; 
      if (Illusioner.this.hasEffect(MobEffects.INVISIBILITY))
        return false; 
      return true;
    }
    
    protected int getCastingTime() {
      return 20;
    }
    
    protected int getCastingInterval() {
      return 340;
    }
    
    protected void performSpellCasting() {
      Illusioner.this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200));
    }
    
    protected SoundEvent getSpellPrepareSound() {
      return SoundEvents.ILLUSIONER_PREPARE_MIRROR;
    }
    
    protected SpellcasterIllager.IllagerSpell getSpell() {
      return SpellcasterIllager.IllagerSpell.DISAPPEAR;
    }
  }
  
  private class IllusionerBlindnessSpellGoal extends SpellcasterIllager.SpellcasterUseSpellGoal {
    private int lastTargetId;
    
    public boolean canUse() {
      if (!super.canUse())
        return false; 
      if (Illusioner.this.getTarget() == null)
        return false; 
      if (Illusioner.this.getTarget().getId() == this.lastTargetId)
        return false; 
      if (!getServerLevel(Illusioner.this).getCurrentDifficultyAt(Illusioner.this.blockPosition()).isHarderThan((float)Difficulty.NORMAL.ordinal()))
        return false; 
      return true;
    }
    
    public void start() {
      super.start();
      LivingEntity target = Illusioner.this.getTarget();
      if (target != null)
        this.lastTargetId = target.getId(); 
    }
    
    protected int getCastingTime() {
      return 20;
    }
    
    protected int getCastingInterval() {
      return 180;
    }
    
    protected void performSpellCasting() {
      Illusioner.this.getTarget().addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400), Illusioner.this);
    }
    
    protected SoundEvent getSpellPrepareSound() {
      return SoundEvents.ILLUSIONER_PREPARE_BLINDNESS;
    }
    
    protected SpellcasterIllager.IllagerSpell getSpell() {
      return SpellcasterIllager.IllagerSpell.BLINDNESS;
    }
  }
  
  public void performRangedAttack(LivingEntity target, float power) {
    ItemStack bowItem = getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, Items.BOW));
    ItemStack projectile = getProjectile(bowItem);
    AbstractArrow arrow = ProjectileUtil.getMobArrow(this, projectile, power, bowItem);
    double xd = target.getX() - getX();
    double yd = target.getY(0.3333333333333333D) - arrow.getY();
    double zd = target.getZ() - getZ();
    double distanceToTarget = Math.sqrt(xd * xd + zd * zd);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      Projectile.spawnProjectileUsingShoot(arrow, serverLevel, projectile, xd, yd + distanceToTarget * 0.20000000298023224D, zd, 1.6F, 


          
          (float)(14 - serverLevel.getDifficulty().getId() * 4));
    } 
    playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
  }
  
  public AbstractIllager.IllagerArmPose getArmPose() {
    if (isCastingSpell())
      return AbstractIllager.IllagerArmPose.SPELLCASTING; 
    if (isAggressive())
      return AbstractIllager.IllagerArmPose.BOW_AND_ARROW; 
    return AbstractIllager.IllagerArmPose.CROSSED;
  }
}
