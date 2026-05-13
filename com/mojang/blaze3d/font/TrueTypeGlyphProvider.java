package com.mojang.blaze3d.font;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.client.gui.font.CodepointMap;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FT_Vector;
import org.lwjgl.util.freetype.FreeType;

public class TrueTypeGlyphProvider implements GlyphProvider {
  private ByteBuffer fontMemory;
  
  private FT_Face face;
  
  private final float oversample;
  
  private final CodepointMap<GlyphEntry> glyphs;
  
  public TrueTypeGlyphProvider(ByteBuffer fontMemory, FT_Face face, float size, float oversample, float shiftX, float shiftY, String skip) {
    this.glyphs = new CodepointMap<>(x$0 -> new GlyphEntry[x$0], x$0 -> new GlyphEntry[x$0][]);
    this.fontMemory = fontMemory;
    this.face = face;
    this.oversample = oversample;
    IntArraySet intArraySet = new IntArraySet();
    Objects.requireNonNull(intArraySet);
    skip.codePoints().forEach(intArraySet::add);
    int pixelsPerEm = Math.round(size * oversample);
    FreeType.FT_Set_Pixel_Sizes(face, pixelsPerEm, pixelsPerEm);
    float transformX = shiftX * oversample;
    float transformY = -shiftY * oversample;
    try (MemoryStack stack = MemoryStack.stackPush()) {
      FT_Vector vector = FreeTypeUtil.setVector(FT_Vector.malloc(stack), transformX, transformY);
      FreeType.FT_Set_Transform(face, null, vector);
      IntBuffer indexPtr = stack.mallocInt(1);
      int codepoint = (int)FreeType.FT_Get_First_Char(face, indexPtr);
      while (true) {
        int index = indexPtr.get(0);
        if (index == 0)
          break; 
        if (!intArraySet.contains(codepoint))
          this.glyphs.put(codepoint, new GlyphEntry(index)); 
        codepoint = (int)FreeType.FT_Get_Next_Char(face, (long)codepoint, indexPtr);
      } 
    } 
  }
  
  public UnbakedGlyph getGlyph(int codepoint) {
    GlyphEntry entry = this.glyphs.get(codepoint);
    return (entry != null) ? getOrLoadGlyphInfo(codepoint, entry) : null;
  }
  
  private UnbakedGlyph getOrLoadGlyphInfo(int codepoint, GlyphEntry entry) {
    UnbakedGlyph result = entry.glyph;
    if (result == null) {
      FT_Face face = validateFontOpen();
      synchronized (face) {
        result = entry.glyph;
        if (result == null) {
          result = loadGlyph(codepoint, face, entry.index);
          entry.glyph = result;
        } 
      } 
    } 
    return result;
  }
  
  private UnbakedGlyph loadGlyph(int codepoint, FT_Face face, int index) {
    int errorCode = FreeType.FT_Load_Glyph(face, index, 4194312);
    if (errorCode != 0)
      FreeTypeUtil.assertError(errorCode, String.format(Locale.ROOT, "Loading glyph U+%06X", codepoint)); 
    FT_GlyphSlot glyph = face.glyph();
    if (glyph == null)
      throw new NullPointerException(String.format(Locale.ROOT, "Glyph U+%06X not initialized", codepoint)); 
    float scaledAdvance = FreeTypeUtil.x(glyph.advance());
    FT_Bitmap bitmap = glyph.bitmap();
    int left = glyph.bitmap_left();
    int top = glyph.bitmap_top();
    int width = bitmap.width();
    int height = bitmap.rows();
    if (width <= 0 || height <= 0)
      return new EmptyGlyph(scaledAdvance / this.oversample); 
    return new Glyph((float)left, (float)top, width, height, scaledAdvance, index);
  }
  
  private FT_Face validateFontOpen() {
    if (this.fontMemory == null || this.face == null)
      throw new IllegalStateException("Provider already closed"); 
    return this.face;
  }
  
  public void close() {
    if (this.face != null) {
      synchronized (FreeTypeUtil.LIBRARY_LOCK) {
        FreeTypeUtil.checkError(FreeType.FT_Done_Face(this.face), "Deleting face");
      } 
      this.face = null;
    } 
    MemoryUtil.memFree(this.fontMemory);
    this.fontMemory = null;
  }
  
  public IntSet getSupportedGlyphs() {
    return this.glyphs.keySet();
  }
  
  private static class GlyphEntry {
    private final int index;
    
    private volatile UnbakedGlyph glyph;
    
    private GlyphEntry(int index) {
      this.index = index;
    }
  }
  
  private class Glyph implements UnbakedGlyph {
    private final int width;
    
    private final int height;
    
    private final float bearingX;
    
    private final float bearingY;
    
    private final GlyphInfo info;
    
    private final int index;
    
    private Glyph(float left, float top, int width, int height, float advance, int index) {
      this.width = width;
      this.height = height;
      this.info = GlyphInfo.simple(advance / TrueTypeGlyphProvider.this.oversample);
      this.bearingX = left / TrueTypeGlyphProvider.this.oversample;
      this.bearingY = top / TrueTypeGlyphProvider.this.oversample;
      this.index = index;
    }
    
    public GlyphInfo info() {
      return this.info;
    }
    
    public BakedGlyph bake(UnbakedGlyph.Stitcher stitcher) {
      return stitcher.stitch(this.info, new GlyphBitmap() {
            public int getPixelWidth() {
              return Glyph.this.width;
            }
            
            public int getPixelHeight() {
              return Glyph.this.height;
            }
            
            public float getOversample() {
              return TrueTypeGlyphProvider.this.oversample;
            }
            
            public float getBearingLeft() {
              return Glyph.this.bearingX;
            }
            
            public float getBearingTop() {
              return Glyph.this.bearingY;
            }
            
            public void upload(int x, int y, GpuTexture texture) {
              FT_Face face = TrueTypeGlyphProvider.this.validateFontOpen();
              try (NativeImage image = new NativeImage(NativeImage.Format.LUMINANCE, Glyph.this.width, Glyph.this.height, false)) {
                if (image.copyFromFont(face, Glyph.this.index))
                  RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image, 0, 0, x, y, Glyph.this.width, Glyph.this.height, 0, 0); 
              } 
            }
            
            public boolean isColored() {
              return false;
            }
          });
    }
  }
}
