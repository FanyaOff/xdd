package net.minecraft.client.gui.screens.options;

import java.util.Arrays;
import java.util.Objects;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

public class SoundOptionsScreen extends OptionsSubScreen {
  private static final Component TITLE = Component.translatable("options.sounds.title");
  
  public SoundOptionsScreen(Screen lastScreen, Options options) {
    super(lastScreen, options, TITLE);
  }
  
  protected void addOptions() {
    this.list.addBig(this.options.getSoundSourceOptionInstance(SoundSource.MASTER));
    this.list.addSmall(getAllSoundOptionsExceptMaster());
    this.list.addBig(this.options.soundDevice());
    this.list.addSmall(new OptionInstance[] { this.options.showSubtitles(), this.options.directionalAudio() });
    this.list.addSmall(new OptionInstance[] { this.options.musicFrequency(), this.options.musicToast() });
  }
  
  private OptionInstance<?>[] getAllSoundOptionsExceptMaster() {
    Objects.requireNonNull(this.options);
    return (OptionInstance[])Arrays.<SoundSource>stream(SoundSource.values()).filter(s -> (s != SoundSource.MASTER)).map(this.options::getSoundSourceOptionInstance).toArray(x$0 -> new OptionInstance[x$0]);
  }
}
