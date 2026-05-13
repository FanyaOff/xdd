package net.minecraft.client.resources.sounds;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

public class RidingMinecartSoundInstance extends RidingEntitySoundInstance {
  private final Player player;
  
  private final AbstractMinecart minecart;
  
  private final boolean underwaterSound;
  
  public RidingMinecartSoundInstance(Player player, AbstractMinecart minecart, boolean underwaterSound, SoundEvent soundEvent, float volumeMin, float volumeMax, float volumeAmplifier) {
    super(player, minecart, underwaterSound, soundEvent, SoundSource.NEUTRAL, volumeMin, volumeMax, volumeAmplifier);
    this.player = player;
    this.minecart = minecart;
    this.underwaterSound = underwaterSound;
  }
  
  protected boolean shouldNotPlayUnderwaterSound() {
    return (this.underwaterSound != this.player.isUnderWater());
  }
  
  protected float getEntitySpeed() {
    return (float)this.minecart.getDeltaMovement().horizontalDistance();
  }
  
  protected boolean shoudlPlaySound() {
    return (this.minecart.isOnRails() || !(this.minecart.getBehavior() instanceof net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior));
  }
}
