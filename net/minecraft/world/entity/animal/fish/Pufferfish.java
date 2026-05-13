package net.minecraft.world.entity.animal.fish;

import java.util.List;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Pufferfish extends AbstractFish {
  private static final EntityDataAccessor<Integer> PUFF_STATE = SynchedEntityData.defineId(Pufferfish.class, EntityDataSerializers.INT);
  
  private int inflateCounter;
  
  private int deflateTimer;
  
  private static final TargetingConditions.Selector SCARY_MOB = (target, level) -> {
      if (target instanceof Player) {
        Player player = (Player)target;
        if (player.isCreative())
          return false; 
      } 
      return !target.is(EntityTypeTags.NOT_SCARY_FOR_PUFFERFISH);
    };
  
  private static final TargetingConditions TARGETING_CONDITIONS = TargetingConditions.forNonCombat().ignoreInvisibilityTesting().ignoreLineOfSight().selector(SCARY_MOB);
  
  public static final int STATE_SMALL = 0;
  
  public static final int STATE_MID = 1;
  
  public static final int STATE_FULL = 2;
  
  private static final int DEFAULT_PUFF_STATE = 0;
  
  public Pufferfish(EntityType<? extends Pufferfish> type, Level level) {
    super((EntityType)type, level);
    refreshDimensions();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(PUFF_STATE, Integer.valueOf(0));
  }
  
  public int getPuffState() {
    return this.entityData.get(PUFF_STATE);
  }
  
  public void setPuffState(int state) {
    this.entityData.set(PUFF_STATE, Integer.valueOf(state));
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (PUFF_STATE.equals(accessor))
      refreshDimensions(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("PuffState", getPuffState());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setPuffState(Math.min(input.getIntOr("PuffState", 0), 2));
  }
  
  public ItemStack getBucketItemStack() {
    return new ItemStack(Items.PUFFERFISH_BUCKET);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(1, new PufferfishPuffGoal(this));
  }
  
  public void tick() {
    if (!level().isClientSide() && isAlive() && isEffectiveAi())
      if (this.inflateCounter > 0) {
        if (getPuffState() == 0) {
          makeSound(SoundEvents.PUFFER_FISH_BLOW_UP);
          setPuffState(1);
        } else if (this.inflateCounter > 40 && getPuffState() == 1) {
          makeSound(SoundEvents.PUFFER_FISH_BLOW_UP);
          setPuffState(2);
        } 
        this.inflateCounter++;
      } else if (getPuffState() != 0) {
        if (this.deflateTimer > 60 && getPuffState() == 2) {
          makeSound(SoundEvents.PUFFER_FISH_BLOW_OUT);
          setPuffState(1);
        } else if (this.deflateTimer > 100 && getPuffState() == 1) {
          makeSound(SoundEvents.PUFFER_FISH_BLOW_OUT);
          setPuffState(0);
        } 
        this.deflateTimer++;
      }  
    super.tick();
  }
  
  public void aiStep() {
    super.aiStep();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive() && getPuffState() > 0) {
        List<Mob> mobs = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(0.3D), target -> TARGETING_CONDITIONS.test(serverLevel, this, target));
        for (Mob mob : mobs) {
          if (mob.isAlive())
            touch(serverLevel, mob); 
        } 
      } 
    } 
  }
  
  private void touch(ServerLevel level, Mob mob) {
    int puffState = getPuffState();
    if (mob.hurtServer(level, damageSources().mobAttack(this), (float)(1 + puffState))) {
      mob.addEffect(new MobEffectInstance(MobEffects.POISON, 60 * puffState, 0), this);
      playSound(SoundEvents.PUFFER_FISH_STING, 1.0F, 1.0F);
    } 
  }
  
  public void playerTouch(Player player) {
    int puffState = getPuffState();
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      if (puffState > 0 && 
        player.hurtServer(serverPlayer.level(), damageSources().mobAttack(this), (float)(1 + puffState))) {
        if (!isSilent())
          serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.PUFFER_FISH_STING, 0.0F)); 
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 60 * puffState, 0), this);
      } 
    } 
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.PUFFER_FISH_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.PUFFER_FISH_HURT;
  }
  
  protected SoundEvent getFlopSound() {
    return SoundEvents.PUFFER_FISH_FLOP;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return super.getDefaultDimensions(pose).scale(getScale(getPuffState()));
  }
  
  private static float getScale(int state) {
    switch (state) {
      case 1:
      
      case 0:
      
      default:
        break;
    } 
    return 

      
      1.0F;
  }
  
  private static class PufferfishPuffGoal extends Goal {
    private final Pufferfish fish;
    
    public PufferfishPuffGoal(Pufferfish fish) {
      this.fish = fish;
    }
    
    public boolean canUse() {
      List<LivingEntity> entities = this.fish.level().getEntitiesOfClass(LivingEntity.class, this.fish.getBoundingBox().inflate(2.0D), target -> Pufferfish.TARGETING_CONDITIONS.test(getServerLevel(this.fish), this.fish, target));
      return !entities.isEmpty();
    }
    
    public void start() {
      this.fish.inflateCounter = 1;
      this.fish.deflateTimer = 0;
    }
    
    public void stop() {
      this.fish.inflateCounter = 0;
    }
  }
}
