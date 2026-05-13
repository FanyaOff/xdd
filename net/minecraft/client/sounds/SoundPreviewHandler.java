package net.minecraft.client.sounds;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class SoundPreviewHandler {
  private static SoundInstance activePreview;
  
  private static SoundSource previousCategory;
  
  public static void preview(SoundManager soundManager, SoundSource category, float volume) {
    stopOtherCategoryPreview(soundManager, category);
    if (canPlaySound(soundManager)) {
      switch (category) {
        case RECORDS:
        
        case WEATHER:
        
        case BLOCKS:
        
        case HOSTILE:
        
        case NEUTRAL:
        
        case PLAYERS:
        
        case AMBIENT:
        
        case UI:
        
        default:
          break;
      } 
      SoundEvent previewSound = SoundEvents.EMPTY;
      if (previewSound != SoundEvents.EMPTY) {
        activePreview = SimpleSoundInstance.forUI(previewSound, 1.0F, volume);
        soundManager.play(activePreview);
      } 
    } 
  }
  
  private static void stopOtherCategoryPreview(SoundManager soundManager, SoundSource category) {
    if (previousCategory != category) {
      previousCategory = category;
      if (activePreview != null)
        soundManager.stop(activePreview); 
    } 
  }
  
  private static boolean canPlaySound(SoundManager soundManager) {
    return (activePreview == null || !soundManager.isActive(activePreview));
  }
}
