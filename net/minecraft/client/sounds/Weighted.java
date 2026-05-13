package net.minecraft.client.sounds;

import net.minecraft.util.RandomSource;

public interface Weighted<T> {
  int getWeight();
  
  T getSound(RandomSource paramRandomSource);
  
  void preloadIfRequired(SoundEngine paramSoundEngine);
}
