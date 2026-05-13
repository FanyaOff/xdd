package net.minecraft.client.gui.font.glyphs;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.UnbakedGlyph;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.network.chat.Style;

public class EmptyGlyph implements UnbakedGlyph {
  private final GlyphInfo info;
  
  public EmptyGlyph(float advance) {
    this.info = GlyphInfo.simple(advance);
  }
  
  public GlyphInfo info() {
    return this.info;
  }
  
  public BakedGlyph bake(UnbakedGlyph.Stitcher stitcher) {
    return new BakedGlyph() {
        public GlyphInfo info() {
          return EmptyGlyph.this.info;
        }
        
        public TextRenderable.Styled createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
          return null;
        }
      };
  }
}
