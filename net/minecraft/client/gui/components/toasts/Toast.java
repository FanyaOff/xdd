package net.minecraft.client.gui.components.toasts;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public interface Toast {
  public static final Object NO_TOKEN = new Object();
  
  public static final int DEFAULT_WIDTH = 160;
  
  public static final int SLOT_HEIGHT = 32;
  
  Visibility getWantedVisibility();
  
  void update(ToastManager paramToastManager, long paramLong);
  
  default SoundEvent getSoundEvent() {
    return null;
  }
  
  void extractRenderState(GuiGraphicsExtractor paramGuiGraphicsExtractor, Font paramFont, long paramLong);
  
  default Object getToken() {
    return NO_TOKEN;
  }
  
  default float xPos(int screenWidth, float visiblePortion) {
    return (float)screenWidth - (float)width() * visiblePortion;
  }
  
  default float yPos(int firstSlotIndex) {
    return (float)(firstSlotIndex * height());
  }
  
  default int width() {
    return 160;
  }
  
  default int height() {
    return 32;
  }
  
  default int occcupiedSlotCount() {
    return Mth.positiveCeilDiv(height(), 32);
  }
  
  default void onFinishedRendering() {}
  
  public enum Visibility {
    SHOW(SoundEvents.UI_TOAST_IN),
    HIDE(SoundEvents.UI_TOAST_OUT);
    
    private final SoundEvent soundEvent;
    
    Visibility(SoundEvent soundEvent) {
      this.soundEvent = soundEvent;
    }
    
    public void playSound(SoundManager manager) {
      manager.play(SimpleSoundInstance.forUI(this.soundEvent, 1.0F, 1.0F));
    }
  }
}
