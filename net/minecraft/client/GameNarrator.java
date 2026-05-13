package net.minecraft.client;

import com.mojang.blaze3d.platform.MessageBox;
import com.mojang.logging.LogUtils;
import com.mojang.text2speech.Narrator;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.main.SilentInitException;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import org.slf4j.Logger;

public class GameNarrator {
  public static final Component NO_TITLE = CommonComponents.EMPTY;
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final Minecraft minecraft;
  
  private final Narrator narrator = Narrator.getNarrator();
  
  public GameNarrator(Minecraft minecraft) {
    this.minecraft = minecraft;
  }
  
  public void sayChatQueued(Component message) {
    if (getStatus().shouldNarrateChat())
      narrateNotInterruptingMessage(message); 
  }
  
  public void saySystemChatQueued(Component message) {
    if (getStatus().shouldNarrateSystemOrChat())
      narrateNotInterruptingMessage(message); 
  }
  
  public void saySystemQueued(Component message) {
    if (getStatus().shouldNarrateSystem())
      narrateNotInterruptingMessage(message); 
  }
  
  private void narrateNotInterruptingMessage(Component message) {
    String messageString = message.getString();
    if (!messageString.isEmpty()) {
      logNarratedMessage(messageString);
      narrateMessage(messageString, false);
    } 
  }
  
  public void saySystemNow(Component message) {
    saySystemNow(message.getString());
  }
  
  public void saySystemNow(String message) {
    if (getStatus().shouldNarrateSystem() && !message.isEmpty()) {
      logNarratedMessage(message);
      if (this.narrator.active()) {
        this.narrator.clear();
        narrateMessage(message, true);
      } 
    } 
  }
  
  private void narrateMessage(String message, boolean interrupt) {
    this.narrator.say(message, interrupt, this.minecraft.options.getFinalSoundSourceVolume(SoundSource.VOICE));
  }
  
  private NarratorStatus getStatus() {
    return this.minecraft.options.narrator().get();
  }
  
  private void logNarratedMessage(String message) {
    if (SharedConstants.IS_RUNNING_IN_IDE)
      LOGGER.debug("Narrating: {}", message.replaceAll("\n", "\\\\n")); 
  }
  
  public void updateNarratorStatus(NarratorStatus status) {
    clear();
    narrateMessage(Component.translatable("options.narrator").append(" : ").append(status.getName()).getString(), true);
    ToastManager toastManager = (Minecraft.getInstance()).gui.toastManager();
    if (this.narrator.active()) {
      if (status == NarratorStatus.OFF) {
        SystemToast.addOrUpdate(toastManager, SystemToast.SystemToastId.NARRATOR_TOGGLE, Component.translatable("narrator.toast.disabled"), null);
      } else {
        SystemToast.addOrUpdate(toastManager, SystemToast.SystemToastId.NARRATOR_TOGGLE, Component.translatable("narrator.toast.enabled"), status.getName());
      } 
    } else {
      SystemToast.addOrUpdate(toastManager, SystemToast.SystemToastId.NARRATOR_TOGGLE, Component.translatable("narrator.toast.disabled"), Component.translatable("options.narrator.notavailable"));
    } 
  }
  
  public boolean isActive() {
    return this.narrator.active();
  }
  
  public void clear() {
    if (getStatus() == NarratorStatus.OFF || !this.narrator.active())
      return; 
    this.narrator.clear();
  }
  
  public void destroy() {
    this.narrator.destroy();
  }
  
  public void checkStatus(boolean requiredActive) {
    if (requiredActive && !isActive() && 
      !MessageBox.errorWithContinue("Failed to initialize text-to-speech library. Do you want to continue?\nIf this problem persists, please report it at bugs.mojang.com"))
      throw new NarratorInitException("Narrator library is not active"); 
  }
  
  public static class NarratorInitException extends SilentInitException {
    public NarratorInitException(String message) {
      super(message);
    }
  }
}
