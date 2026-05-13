package net.minecraft.world.entity.monster.illager;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.scores.PlayerTeam;

public class Evoker extends SpellcasterIllager {
  private Sheep wololoTarget;
  
  public Evoker(EntityType<? extends Evoker> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new EvokerCastingSpellGoal());
    this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 8.0F, 0.6D, 1.0D));
    this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Creaking.class, 8.0F, 0.6D, 1.0D));
    this.goalSelector.addGoal(4, new EvokerSummonSpellGoal());
    this.goalSelector.addGoal(5, new EvokerAttackSpellGoal());
    this.goalSelector.addGoal(6, new EvokerWololoSpellGoal());
    this.goalSelector.addGoal(8, new RandomStrollGoal(this, 0.6D));
    this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 3.0F, 1.0F));
    this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[] { Raider.class }).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<Player>(this, Player.class, true).setUnseenMemoryTicks(300));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<AbstractVillager>(this, AbstractVillager.class, false).setUnseenMemoryTicks(300));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, false));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.5D)
      .add(Attributes.FOLLOW_RANGE, 12.0D)
      .add(Attributes.MAX_HEALTH, 24.0D);
  }
  
  public SoundEvent getCelebrateSound() {
    return SoundEvents.EVOKER_CELEBRATE;
  }
  
  protected boolean considersEntityAsAlly(Entity other) {
    if (other == this)
      return true; 
    if (super.considersEntityAsAlly(other))
      return true; 
    if (other instanceof Vex) {
      Vex vex = (Vex)other;
      if (vex.getOwner() != null)
        return considersEntityAsAlly(vex.getOwner()); 
    } 
    return false;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.EVOKER_AMBIENT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.EVOKER_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.EVOKER_HURT;
  }
  
  private void setWololoTarget(Sheep wololoTarget) {
    this.wololoTarget = wololoTarget;
  }
  
  private Sheep getWololoTarget() {
    return this.wololoTarget;
  }
  
  protected SoundEvent getCastingSoundEvent() {
    return SoundEvents.EVOKER_CAST_SPELL;
  }
  
  public void applyRaidBuffs(ServerLevel level, int wave, boolean isCaptain) {}
  
  private class EvokerCastingSpellGoal extends SpellcasterIllager.SpellcasterCastingSpellGoal {
    public void tick() {
      if (Evoker.this.getTarget() != null) {
        Evoker.this.getLookControl().setLookAt(Evoker.this.getTarget(), (float)Evoker.this.getMaxHeadYRot(), (float)Evoker.this.getMaxHeadXRot());
      } else if (Evoker.this.getWololoTarget() != null) {
        Evoker.this.getLookControl().setLookAt(Evoker.this.getWololoTarget(), (float)Evoker.this.getMaxHeadYRot(), (float)Evoker.this.getMaxHeadXRot());
      } 
    }
  }
  
  private class EvokerAttackSpellGoal extends SpellcasterIllager.SpellcasterUseSpellGoal {
    protected int getCastingTime() {
      return 40;
    }
    
    protected int getCastingInterval() {
      return 100;
    }
    
    protected void performSpellCasting() {
      LivingEntity target = Evoker.this.getTarget();
      double minY = Math.min(target.getY(), Evoker.this.getY());
      double maxY = Math.max(target.getY(), Evoker.this.getY()) + 1.0D;
      float angleTowardsTarget = (float)Mth.atan2(target.getZ() - Evoker.this.getZ(), target.getX() - Evoker.this.getX());
      if (Evoker.this.distanceToSqr(target) < 9.0D) {
        for (int j = 0; j < 5; j++) {
          float angle = angleTowardsTarget + (float)j * 3.1415927F * 0.4F;
          createSpellEntity(Evoker.this.getX() + (double)Mth.cos((double)angle) * 1.5D, Evoker.this.getZ() + (double)Mth.sin((double)angle) * 1.5D, minY, maxY, angle, 0);
        } 
        for (int i = 0; i < 8; i++) {
          float angle = angleTowardsTarget + (float)i * 3.1415927F * 2.0F / 8.0F + 1.2566371F;
          createSpellEntity(Evoker.this.getX() + (double)Mth.cos((double)angle) * 2.5D, Evoker.this.getZ() + (double)Mth.sin((double)angle) * 2.5D, minY, maxY, angle, 3);
        } 
      } else {
        for (int i = 0; i < 16; i++) {
          double reach = 1.25D * (double)(i + 1);
          int spellSpeed = 1 * i;
          createSpellEntity(Evoker.this.getX() + (double)Mth.cos((double)angleTowardsTarget) * reach, Evoker.this.getZ() + (double)Mth.sin((double)angleTowardsTarget) * reach, minY, maxY, angleTowardsTarget, spellSpeed);
        } 
      } 
    }
    
    private void createSpellEntity(double x, double z, double minY, double maxY, float angle, int delayTicks) {
      BlockPos pos = BlockPos.containing(x, maxY, z);
      boolean success = false;
      double topOffset = 0.0D;
      do {
        BlockPos below = pos.below();
        BlockState belowState = Evoker.this.level().getBlockState(below);
        if (belowState.isFaceSturdy(Evoker.this.level(), below, Direction.UP)) {
          if (!Evoker.this.level().isEmptyBlock(pos)) {
            BlockState blockState = Evoker.this.level().getBlockState(pos);
            VoxelShape shape = blockState.getCollisionShape(Evoker.this.level(), pos);
            if (!shape.isEmpty())
              topOffset = shape.max(Direction.Axis.Y); 
          } 
          success = true;
          break;
        } 
        pos = pos.below();
      } while (pos.getY() >= Mth.floor(minY) - 1);
      if (success) {
        Evoker.this.level().addFreshEntity(new EvokerFangs(Evoker.this.level(), x, (double)pos.getY() + topOffset, z, angle, delayTicks, Evoker.this));
        Evoker.this.level().gameEvent(GameEvent.ENTITY_PLACE, new Vec3(x, (double)pos.getY() + topOffset, z), GameEvent.Context.of(Evoker.this));
      } 
    }
    
    protected SoundEvent getSpellPrepareSound() {
      return SoundEvents.EVOKER_PREPARE_ATTACK;
    }
    
    protected SpellcasterIllager.IllagerSpell getSpell() {
      return SpellcasterIllager.IllagerSpell.FANGS;
    }
  }
  
  private class EvokerSummonSpellGoal extends SpellcasterIllager.SpellcasterUseSpellGoal {
    private final TargetingConditions vexCountTargeting;
    
    private EvokerSummonSpellGoal() {
      this.vexCountTargeting = TargetingConditions.forNonCombat().range(16.0D).ignoreLineOfSight().ignoreInvisibilityTesting();
    }
    
    public boolean canUse() {
      if (!super.canUse())
        return false; 
      int vexes = getServerLevel(Evoker.this.level()).<Vex>getNearbyEntities(Vex.class, this.vexCountTargeting, Evoker.this, Evoker.this.getBoundingBox().inflate(16.0D)).size();
      return (Evoker.this.random.nextInt(8) + 1 > vexes);
    }
    
    protected int getCastingTime() {
      return 100;
    }
    
    protected int getCastingInterval() {
      return 340;
    }
    
    protected void performSpellCasting() {
      ServerLevel serverLevel = (ServerLevel)Evoker.this.level();
      PlayerTeam evokerTeam = Evoker.this.getTeam();
      for (int i = 0; i < 3; i++) {
        BlockPos pos = Evoker.this.blockPosition().offset(-2 + Evoker.this.random.nextInt(5), 1, -2 + Evoker.this.random.nextInt(5));
        Vex vex = EntityTypes.VEX.create(Evoker.this.level(), EntitySpawnReason.MOB_SUMMONED);
        if (vex != null) {
          vex.snapTo(pos, 0.0F, 0.0F);
          vex.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(pos), EntitySpawnReason.MOB_SUMMONED, null);
          vex.setOwner(Evoker.this);
          vex.setBoundOrigin(pos);
          vex.setLimitedLife(20 * (30 + Evoker.this.random.nextInt(90)));
          if (evokerTeam != null)
            serverLevel.getScoreboard().addPlayerToTeam(vex.getScoreboardName(), evokerTeam); 
          serverLevel.addFreshEntityWithPassengers(vex);
          serverLevel.gameEvent(GameEvent.ENTITY_PLACE, pos, GameEvent.Context.of(Evoker.this));
        } 
      } 
    }
    
    protected SoundEvent getSpellPrepareSound() {
      return SoundEvents.EVOKER_PREPARE_SUMMON;
    }
    
    protected SpellcasterIllager.IllagerSpell getSpell() {
      return SpellcasterIllager.IllagerSpell.SUMMON_VEX;
    }
  }
  
  public class EvokerWololoSpellGoal extends SpellcasterIllager.SpellcasterUseSpellGoal {
    private final TargetingConditions wololoTargeting;
    
    public EvokerWololoSpellGoal() {
      this.wololoTargeting = TargetingConditions.forNonCombat().range(16.0D).selector((target, level) -> (((Sheep)target).getColor() == DyeColor.BLUE));
    }
    
    public boolean canUse() {
      if (Evoker.this.getTarget() != null)
        return false; 
      if (Evoker.this.isCastingSpell())
        return false; 
      if (Evoker.this.tickCount < this.nextAttackTickCount)
        return false; 
      ServerLevel level = getServerLevel(Evoker.this.level());
      if (!level.getGameRules().get(GameRules.MOB_GRIEFING))
        return false; 
      List<Sheep> entities = level.getNearbyEntities(Sheep.class, this.wololoTargeting, Evoker.this, Evoker.this.getBoundingBox().inflate(16.0D, 4.0D, 16.0D));
      if (entities.isEmpty())
        return false; 
      Evoker.this.setWololoTarget(entities.get(Evoker.this.random.nextInt(entities.size())));
      return true;
    }
    
    public boolean canContinueToUse() {
      return (Evoker.this.getWololoTarget() != null && this.attackWarmupDelay > 0);
    }
    
    public void stop() {
      super.stop();
      Evoker.this.setWololoTarget(null);
    }
    
    protected void performSpellCasting() {
      Sheep wololoTarget = Evoker.this.getWololoTarget();
      if (wololoTarget != null && wololoTarget.isAlive())
        wololoTarget.setColor(DyeColor.RED); 
    }
    
    protected int getCastWarmupTime() {
      return 40;
    }
    
    protected int getCastingTime() {
      return 60;
    }
    
    protected int getCastingInterval() {
      return 140;
    }
    
    protected SoundEvent getSpellPrepareSound() {
      return SoundEvents.EVOKER_PREPARE_WOLOLO;
    }
    
    protected SpellcasterIllager.IllagerSpell getSpell() {
      return SpellcasterIllager.IllagerSpell.WOLOLO;
    }
  }
}
