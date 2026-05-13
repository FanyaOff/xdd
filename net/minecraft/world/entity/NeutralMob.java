package net.minecraft.world.entity;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public interface NeutralMob {
  public static final String TAG_ANGER_END_TIME = "anger_end_time";
  
  public static final String TAG_ANGRY_AT = "angry_at";
  
  public static final long NO_ANGER_END_TIME = -1L;
  
  long getPersistentAngerEndTime();
  
  default void setTimeToRemainAngry(long remainingTime) {
    setPersistentAngerEndTime(level().getGameTime() + remainingTime);
  }
  
  void setPersistentAngerEndTime(long paramLong);
  
  EntityReference<LivingEntity> getPersistentAngerTarget();
  
  void setPersistentAngerTarget(EntityReference<LivingEntity> paramEntityReference);
  
  void startPersistentAngerTimer();
  
  Level level();
  
  default void addPersistentAngerSaveData(ValueOutput output) {
    output.putLong("anger_end_time", getPersistentAngerEndTime());
    output.storeNullable("angry_at", EntityReference.codec(), getPersistentAngerTarget());
  }
  
  default void readPersistentAngerSaveData(Level level, ValueInput input) {
    Optional<Long> endTime = input.getLong("anger_end_time");
    if (endTime.isPresent()) {
      setPersistentAngerEndTime(endTime.get().longValue());
    } else {
      Optional<Integer> angerTime = input.getInt("AngerTime");
      if (angerTime.isPresent()) {
        setTimeToRemainAngry((long)angerTime.get());
      } else {
        setPersistentAngerEndTime(-1L);
      } 
    } 
    if (!(level instanceof ServerLevel))
      return; 
    setPersistentAngerTarget(EntityReference.read(input, "angry_at"));
    setTarget(EntityReference.getLivingEntity(getPersistentAngerTarget(), level));
  }
  
  default void updatePersistentAnger(ServerLevel level, boolean stayAngryIfTargetPresent) {
    LivingEntity previousTarget = getTargetUnchecked();
    EntityReference<LivingEntity> persistentAngerTarget = getPersistentAngerTarget();
    if (previousTarget != null && previousTarget.isDeadOrDying() && persistentAngerTarget != null && persistentAngerTarget.matches(previousTarget) && previousTarget instanceof Mob) {
      stopBeingAngry();
      return;
    } 
    LivingEntity target = getTarget();
    if (target != null) {
      boolean newTarget = (persistentAngerTarget == null || !persistentAngerTarget.matches(target));
      if (newTarget)
        setPersistentAngerTarget(EntityReference.of(target)); 
      if (newTarget || stayAngryIfTargetPresent)
        startPersistentAngerTimer(); 
    } 
    if (persistentAngerTarget != null && !isAngry() && (
      target == null || !isValidPlayerTarget(target) || !stayAngryIfTargetPresent))
      stopBeingAngry(); 
    LivingEntity persistentTarget = EntityReference.getLivingEntity(persistentAngerTarget, level);
    if (persistentTarget instanceof Player) {
      Player player = (Player)persistentTarget;
      if (player.isCreative() || player.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL)
        stopBeingAngry(); 
    } 
  }
  
  private static boolean isValidPlayerTarget(LivingEntity target) {
    assert false : "Decompilation failed at line #124 -> offsets [7, 44]";
    assert false : "Decompilation failed at line #125 -> offsets [13]";
    assert false : "Decompilation failed at line #126 -> offsets [20]";
    assert false : "Decompilation failed at line #127 -> offsets [0, 27]";
  }
  
  default boolean isAngryAt(LivingEntity entity, ServerLevel level) {
    if (!canAttack(entity))
      return false; 
    if (isValidPlayerTarget(entity) && isAngryAtAllPlayers(level))
      return true; 
    EntityReference<LivingEntity> persistentAngerTarget = getPersistentAngerTarget();
    return (persistentAngerTarget != null && persistentAngerTarget.matches(entity));
  }
  
  default boolean isAngryAtAllPlayers(ServerLevel level) {
    return (level.getGameRules().get(GameRules.UNIVERSAL_ANGER) && isAngry() && getPersistentAngerTarget() == null);
  }
  
  default boolean isAngry() {
    long endTime = getPersistentAngerEndTime();
    if (endTime > 0L) {
      long remaining = endTime - level().getGameTime();
      return (remaining > 0L);
    } 
    return false;
  }
  
  default void playerDied(ServerLevel level, Player player) {
    if (!level.getGameRules().get(GameRules.FORGIVE_DEAD_PLAYERS))
      return; 
    EntityReference<LivingEntity> persistentAngerTarget = getPersistentAngerTarget();
    if (persistentAngerTarget == null || !persistentAngerTarget.matches(player))
      return; 
    stopBeingAngry();
  }
  
  default void forgetCurrentTargetAndRefreshUniversalAnger() {
    stopBeingAngry();
    startPersistentAngerTimer();
  }
  
  default void stopBeingAngry() {
    setLastHurtByMob(null);
    setPersistentAngerTarget(null);
    setTarget(null);
    setPersistentAngerEndTime(-1L);
  }
  
  LivingEntity getLastHurtByMob();
  
  void setLastHurtByMob(LivingEntity paramLivingEntity);
  
  void setTarget(LivingEntity paramLivingEntity);
  
  boolean canAttack(LivingEntity paramLivingEntity);
  
  LivingEntity getTarget();
  
  LivingEntity getTargetUnchecked();
}
