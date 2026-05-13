package net.minecraft.world.entity.monster.illager;

import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

public abstract class AbstractIllager extends Raider {
  public enum IllagerArmPose {
    CROSSED, ATTACKING, SPELLCASTING, BOW_AND_ARROW, CROSSBOW_HOLD, CROSSBOW_CHARGE, CELEBRATING, NEUTRAL;
  }
  
  protected AbstractIllager(EntityType<? extends AbstractIllager> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    super.registerGoals();
  }
  
  public IllagerArmPose getArmPose() {
    return IllagerArmPose.CROSSED;
  }
  
  public boolean canAttack(LivingEntity target) {
    if (target instanceof net.minecraft.world.entity.npc.villager.AbstractVillager && target.isBaby())
      return false; 
    return super.canAttack(target);
  }
  
  protected class RaiderOpenDoorGoal extends OpenDoorGoal {
    public RaiderOpenDoorGoal(Raider raider) {
      super(raider, false);
    }
    
    public boolean canUse() {
      return (super.canUse() && AbstractIllager.this.hasActiveRaid());
    }
  }
  
  protected boolean considersEntityAsAlly(Entity other) {
    if (super.considersEntityAsAlly(other))
      return true; 
    if (other.is(EntityTypeTags.ILLAGER_FRIENDS))
      return (getTeam() == null && other.getTeam() == null); 
    return false;
  }
}
