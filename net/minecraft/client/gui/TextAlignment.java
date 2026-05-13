package net.minecraft.client.gui;

import net.minecraft.util.FormattedCharSequence;

public enum TextAlignment {
  LEFT {
    public int calculateLeft(int anchor, int width) {
      return anchor;
    }
    
    public int calculateLeft(int anchor, Font font, FormattedCharSequence text) {
      return anchor;
    }
  },
  CENTER {
    public int calculateLeft(int anchor, int width) {
      return anchor - width / 2;
    }
  },
  RIGHT {
    public int calculateLeft(int anchor, int width) {
      return anchor - width;
    }
  };
  
  public int calculateLeft(int anchor, Font font, FormattedCharSequence text) {
    return calculateLeft(anchor, font.width(text));
  }
  
  public abstract int calculateLeft(int paramInt1, int paramInt2);
}
