package net.minecraft.world.entity.animal.equine;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class TraderLlama extends Llama {
  private static final int DEFAULT_DESPAWN_DELAY = 47999;
  
  private int despawnDelay = 47999;
  
  public TraderLlama(EntityType<? extends TraderLlama> type, Level level) {
    super((EntityType)type, level);
  }
  
  public boolean isTraderLlama() {
    return true;
  }
  
  protected Llama makeNewLlama() {
    TraderLlama baby = EntityTypes.TRADER_LLAMA.create(level(), EntitySpawnReason.BREEDING);
    if (baby != null)
      baby.setPersistenceRequired(); 
    return baby;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("DespawnDelay", this.despawnDelay);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.despawnDelay = input.getIntOr("DespawnDelay", 47999);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(1, new PanicGoal(this, 2.0D));
    this.targetSelector.addGoal(1, new TraderLlamaDefendWanderingTraderGoal(this));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Zombie.class, true, (target, level) -> !target.is(EntityTypes.ZOMBIFIED_PIGLIN)));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, AbstractIllager.class, true));
  }
  
  public void setDespawnDelay(int despawnDelay) {
    this.despawnDelay = despawnDelay;
  }
  
  protected void doPlayerRide(Player player) {
    Entity leashHolder = getLeashHolder();
    if (leashHolder instanceof WanderingTrader)
      return; 
    super.doPlayerRide(player);
  }
  
  public void aiStep() {
    super.aiStep();
    if (!level().isClientSide())
      maybeDespawn(); 
  }
  
  private void maybeDespawn() {
    if (!canDespawn())
      return; 
    this.despawnDelay = isLeashedToWanderingTrader() ? (((WanderingTrader)getLeashHolder()).getDespawnDelay() - 1) : (this.despawnDelay - 1);
    if (this.despawnDelay <= 0) {
      removeLeash();
      discard();
    } 
  }
  
  private boolean canDespawn() {
    return (!isTamed() && 
      !isLeashedToSomethingOtherThanTheWanderingTrader() && 
      !hasExactlyOnePlayerPassenger() && 
      !isAgeLocked() && 
      !isPersistenceRequired());
  }
  
  private boolean isLeashedToWanderingTrader() {
    return getLeashHolder() instanceof WanderingTrader;
  }
  
  private boolean isLeashedToSomethingOtherThanTheWanderingTrader() {
    return (isLeashed() && !isLeashedToWanderingTrader());
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (spawnReason == EntitySpawnReason.EVENT)
      setAge(0); 
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(false); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected static class TraderLlamaDefendWanderingTraderGoal extends TargetGoal {
    private final Llama llama;
    
    private LivingEntity ownerLastHurtBy;
    
    private int timestamp;
    
    public TraderLlamaDefendWanderingTraderGoal(Llama tameAnimal) {
      super(tameAnimal, false);
      this.llama = tameAnimal;
      setFlags(EnumSet.of(Goal.Flag.TARGET));
    }
    
    public boolean canUse() {
      WanderingTrader owner;
      if (!this.llama.isLeashed())
        return false; 
      Entity leashHolder = this.llama.getLeashHolder();
      if (leashHolder instanceof WanderingTrader) {
        owner = (WanderingTrader)leashHolder;
      } else {
        return false;
      } 
      this.ownerLastHurtBy = owner.getLastHurtByMob();
      int timeStamp = owner.getLastHurtByMobTimestamp();
      return (timeStamp != this.timestamp && canAttack(this.ownerLastHurtBy, TargetingConditions.DEFAULT));
    }
    
    public void start() {
      this.mob.setTarget(this.ownerLastHurtBy);
      Entity leashHolder = this.llama.getLeashHolder();
      if (leashHolder instanceof WanderingTrader) {
        WanderingTrader wanderingTrader = (WanderingTrader)leashHolder;
        this.timestamp = wanderingTrader.getLastHurtByMobTimestamp();
      } 
      super.start();
    }
  }
}
