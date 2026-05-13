package net.minecraft.client.renderer.entity.state;

import net.minecraft.world.entity.Display;

public class TextDisplayEntityRenderState extends DisplayEntityRenderState {
  public Display.TextDisplay.TextRenderState textRenderState;
  
  public Display.TextDisplay.CachedInfo cachedInfo;
  
  public boolean hasSubState() {
    return (this.textRenderState != null);
  }
}
