package net.minecraft.client.gui.font.glyphs;

import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.network.chat.Style;

public interface BakedGlyph {
  GlyphInfo info();
  
  TextRenderable.Styled createGlyph(float paramFloat1, float paramFloat2, int paramInt1, int paramInt2, Style paramStyle, float paramFloat3, float paramFloat4);
}
