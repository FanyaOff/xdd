package net.minecraft.client.gui.font;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public class GlyphStitcher implements AutoCloseable {
  private final TextureManager textureManager;
  
  private final Identifier texturePrefix;
  
  private final List<FontTexture> textures = new ArrayList<>();
  
  public GlyphStitcher(TextureManager textureManager, Identifier texturePrefix) {
    this.textureManager = textureManager;
    this.texturePrefix = texturePrefix;
  }
  
  public void reset() {
    int textureCount = this.textures.size();
    this.textures.clear();
    for (int i = 0; i < textureCount; i++)
      this.textureManager.release(textureName(i)); 
  }
  
  public void close() {
    reset();
  }
  
  public BakedSheetGlyph stitch(GlyphInfo info, GlyphBitmap glyphBitmap) {
    for (FontTexture fontTexture : this.textures) {
      BakedSheetGlyph glyph = fontTexture.add(info, glyphBitmap);
      if (glyph != null)
        return glyph; 
    } 
    int nextIndex = this.textures.size();
    Identifier name = textureName(nextIndex);
    boolean isColored = glyphBitmap.isColored();
    GlyphRenderTypes renderTypes = isColored ? GlyphRenderTypes.createForColorTexture(name) : GlyphRenderTypes.createForGrayscaleTexture(name);
    Objects.requireNonNull(name);
    FontTexture texture = new FontTexture(name::toString, renderTypes, isColored);
    this.textures.add(texture);
    this.textureManager.register(name, texture);
    return texture.add(info, glyphBitmap);
  }
  
  private Identifier textureName(int index) {
    return this.texturePrefix.withSuffix("/" + index);
  }
}
