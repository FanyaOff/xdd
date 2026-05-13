package net.minecraft.client.resources.sounds;

import java.util.List;

public class SoundEventRegistration {
  private final List<Sound> sounds;
  
  private final boolean replace;
  
  private final String subtitle;
  
  public SoundEventRegistration(List<Sound> sounds, boolean replace, String subtitle) {
    this.sounds = sounds;
    this.replace = replace;
    this.subtitle = subtitle;
  }
  
  public List<Sound> getSounds() {
    return this.sounds;
  }
  
  public boolean isReplace() {
    return this.replace;
  }
  
  public String getSubtitle() {
    return this.subtitle;
  }
}
