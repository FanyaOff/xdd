package net.minecraft.world.entity.animal.camel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class CamelHusk extends Camel {
  public CamelHusk(EntityType<? extends Camel> type, Level level) {
    super(type, level);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return true;
  }
  
  public boolean isMobControlled() {
    return getFirstPassenger() instanceof net.minecraft.world.entity.Mob;
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    setPersistenceRequired();
    return super.interact(player, hand, location);
  }
  
  public boolean canBeLeashed() {
    return !isMobControlled();
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.CAMEL_HUSK_FOOD);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.CAMEL_HUSK_AMBIENT;
  }
  
  public boolean canMate(Animal partner) {
    return false;
  }
  
  public Camel getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }
  
  public boolean canFallInLove() {
    return false;
  }
  
  public boolean canBeABaby() {
    return false;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.CAMEL_HUSK_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.CAMEL_HUSK_HURT;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    if (blockState.is(BlockTags.CAMEL_SAND_STEP_SOUND_BLOCKS)) {
      playSound(SoundEvents.CAMEL_HUSK_STEP_SAND, 0.4F, 1.0F);
    } else {
      playSound(SoundEvents.CAMEL_HUSK_STEP, 0.4F, 1.0F);
    } 
  }
  
  protected SoundEvent getDashingSound() {
    return SoundEvents.CAMEL_HUSK_DASH;
  }
  
  protected SoundEvent getDashReadySound() {
    return SoundEvents.CAMEL_HUSK_DASH_READY;
  }
  
  protected SoundEvent getEatingSound() {
    return SoundEvents.CAMEL_HUSK_EAT;
  }
  
  protected SoundEvent getStandUpSound() {
    return SoundEvents.CAMEL_HUSK_STAND;
  }
  
  protected SoundEvent getSitDownSound() {
    return SoundEvents.CAMEL_HUSK_SIT;
  }
  
  protected Holder.Reference<SoundEvent> getSaddleSound() {
    return SoundEvents.CAMEL_HUSK_SADDLE;
  }
  
  public float chargeSpeedModifier() {
    return 4.0F;
  }
}
