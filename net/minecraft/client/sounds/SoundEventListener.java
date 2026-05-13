package net.minecraft.client.sounds;

import net.minecraft.client.resources.sounds.SoundInstance;

public interface SoundEventListener {
  void onPlaySound(SoundInstance paramSoundInstance, WeighedSoundEvents paramWeighedSoundEvents, float paramFloat);
}
