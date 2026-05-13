package net.minecraft.client.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.object.banner.BannerFlagModel;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.TiledBlitRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBannerResultRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBookModelRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiProfilerChartRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSkinRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.gui.GuiMetadataSection;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.ResultField;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import org.joml.Quaternionfc;
import org.joml.Vector2ic;
import org.joml.Vector3fc;

public class GuiGraphicsExtractor {
  private static final int EXTRA_SPACE_AFTER_FIRST_TOOLTIP_LINE = 2;
  
  private final Minecraft minecraft;
  
  private final Matrix3x2fStack pose;
  
  private final ScissorStack scissorStack;
  
  private final SpriteGetter sprites;
  
  private final TextureAtlas guiSprites;
  
  private final GuiRenderState guiRenderState;
  
  private CursorType pendingCursor = CursorType.DEFAULT;
  
  private final int mouseX;
  
  private final int mouseY;
  
  private Runnable deferredTooltip;
  
  private Style hoveredTextStyle;
  
  private Style clickableTextStyle;
  
  private Renderable preeditOverlay;
  
  private GuiGraphicsExtractor(Minecraft minecraft, Matrix3x2fStack pose, GuiRenderState guiRenderState, int mouseX, int mouseY) {
    this.minecraft = minecraft;
    this.pose = pose;
    this.mouseX = mouseX;
    this.mouseY = mouseY;
    AtlasManager atlasManager = minecraft.getAtlasManager();
    this.sprites = atlasManager;
    this.guiSprites = atlasManager.getAtlasOrThrow(AtlasIds.GUI);
    this.guiRenderState = guiRenderState;
    this.scissorStack = new ScissorStack(new ScreenRectangle(0, 0, guiWidth(), guiHeight()));
  }
  
  public GuiGraphicsExtractor(Minecraft minecraft, GuiRenderState guiRenderState, int mouseX, int mouseY) {
    this(minecraft, new Matrix3x2fStack(16), guiRenderState, mouseX, mouseY);
  }
  
  public void requestCursor(CursorType cursorType) {
    this.pendingCursor = cursorType;
  }
  
  public void applyCursor(Window window) {
    window.selectCursor(this.pendingCursor);
  }
  
  public int guiWidth() {
    return this.minecraft.getWindow().getGuiScaledWidth();
  }
  
  public int guiHeight() {
    return this.minecraft.getWindow().getGuiScaledHeight();
  }
  
  public Matrix3x2fStack pose() {
    return this.pose;
  }
  
  public void nextStratum() {
    this.guiRenderState.nextStratum();
  }
  
  public void blurBeforeThisStratum() {
    this.guiRenderState.blurBeforeThisStratum();
  }
  
  public void enableScissor(int x0, int y0, int x1, int y1) {
    ScreenRectangle rectangle = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0)
      .transformAxisAligned((Matrix3x2fc)this.pose);
    this.scissorStack.push(rectangle);
  }
  
  public void disableScissor() {
    this.scissorStack.pop();
  }
  
  public boolean containsPointInScissor(int x, int y) {
    return this.scissorStack.containsPoint(x, y);
  }
  
  public void horizontalLine(int x0, int x1, int y, int col) {
    if (x1 < x0) {
      int tmp = x0;
      x0 = x1;
      x1 = tmp;
    } 
    fill(x0, y, x1 + 1, y + 1, col);
  }
  
  public void verticalLine(int x, int y0, int y1, int col) {
    if (y1 < y0) {
      int tmp = y0;
      y0 = y1;
      y1 = tmp;
    } 
    fill(x, y0 + 1, x + 1, y1, col);
  }
  
  public void fill(int x0, int y0, int x1, int y1, int col) {
    fill(RenderPipelines.GUI, x0, y0, x1, y1, col);
  }
  
  public void fill(RenderPipeline pipeline, int x0, int y0, int x1, int y1, int col) {
    if (x0 < x1) {
      int tmp = x0;
      x0 = x1;
      x1 = tmp;
    } 
    if (y0 < y1) {
      int tmp = y0;
      y0 = y1;
      y1 = tmp;
    } 
    innerFill(pipeline, TextureSetup.noTexture(), x0, y0, x1, y1, col, null);
  }
  
  public void fillGradient(int x0, int y0, int x1, int y1, int col1, int col2) {
    innerFill(RenderPipelines.GUI, TextureSetup.noTexture(), x0, y0, x1, y1, col1, Integer.valueOf(col2));
  }
  
  public void fill(RenderPipeline renderPipeline, TextureSetup textureSetup, int x0, int y0, int x1, int y1) {
    innerFill(renderPipeline, textureSetup, x0, y0, x1, y1, -1, null);
  }
  
  public void outline(int x, int y, int width, int height, int color) {
    fill(x, y, x + width, y + 1, color);
    fill(x, y + height - 1, x + width, y + height, color);
    fill(x, y + 1, x + 1, y + height - 1, color);
    fill(x + width - 1, y + 1, x + width, y + height - 1, color);
  }
  
  private void innerFill(RenderPipeline renderPipeline, TextureSetup textureSetup, int x0, int y0, int x1, int y1, int color1, Integer color2) {
    this.guiRenderState.addGuiElement(new ColoredRectangleRenderState(renderPipeline, textureSetup, new Matrix3x2f((Matrix3x2fc)this.pose), x0, y0, x1, y1, color1, 




          
          (color2 != null) ? color2 : color1, 
          this.scissorStack.peek()));
  }
  
  public void textHighlight(int x0, int y0, int x1, int y1, boolean invertText) {
    if (invertText)
      fill(RenderPipelines.GUI_INVERT, x0, y0, x1, y1, -1); 
    fill(RenderPipelines.GUI_TEXT_HIGHLIGHT, x0, y0, x1, y1, -16776961);
  }
  
  public void text(Font font, String str, int x, int y, int color) {
    text(font, str, x, y, color, true);
  }
  
  public void text(Font font, String str, int x, int y, int color, boolean dropShadow) {
    if (str == null)
      return; 
    text(font, Language.getInstance().getVisualOrder(FormattedText.of(str)), x, y, color, dropShadow);
  }
  
  public void text(Font font, FormattedCharSequence str, int x, int y, int color) {
    text(font, str, x, y, color, true);
  }
  
  public void text(Font font, FormattedCharSequence str, int x, int y, int color, boolean dropShadow) {
    if (ARGB.alpha(color) == 0)
      return; 
    this.guiRenderState.addText(new GuiTextRenderState(font, str, new Matrix3x2f((Matrix3x2fc)this.pose), x, y, color, 0, dropShadow, false, this.scissorStack.peek()));
  }
  
  public void text(Font font, Component str, int x, int y, int color) {
    text(font, str, x, y, color, true);
  }
  
  public void text(Font font, Component str, int x, int y, int color, boolean dropShadow) {
    text(font, str.getVisualOrderText(), x, y, color, dropShadow);
  }
  
  public void centeredText(Font font, String str, int x, int y, int color) {
    text(font, str, x - font.width(str) / 2, y, color);
  }
  
  public void centeredText(Font font, Component text, int x, int y, int color) {
    FormattedCharSequence toRender = text.getVisualOrderText();
    text(font, toRender, x - font.width(toRender) / 2, y, color);
  }
  
  public void centeredText(Font font, FormattedCharSequence text, int x, int y, int color) {
    text(font, text, x - font.width(text) / 2, y, color);
  }
  
  public void textWithWordWrap(Font font, FormattedText string, int x, int y, int width, int col) {
    textWithWordWrap(font, string, x, y, width, col, true);
  }
  
  public void textWithWordWrap(Font font, FormattedText string, int x, int y, int width, int col, boolean dropShadow) {
    for (FormattedCharSequence line : font.split(string, width)) {
      text(font, line, x, y, col, dropShadow);
      Objects.requireNonNull(font);
      y += 9;
    } 
  }
  
  public void textWithBackdrop(Font font, Component str, int textX, int textY, int textWidth, int textColor) {
    int backgroundColor = this.minecraft.options.getBackgroundColor(0.0F);
    if (backgroundColor != 0) {
      int padding = 2;
      Objects.requireNonNull(font);
      fill(textX - 2, textY - 2, textX + textWidth + 2, textY + 9 + 2, ARGB.multiply(backgroundColor, textColor));
    } 
    text(font, str, textX, textY, textColor, true);
  }
  
  public void blit(RenderPipeline renderPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color) {
    blit(renderPipeline, texture, x, y, u, v, width, height, width, height, textureWidth, textureHeight, color);
  }
  
  public void blit(RenderPipeline renderPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
    blit(renderPipeline, texture, x, y, u, v, width, height, width, height, textureWidth, textureHeight);
  }
  
  public void blit(RenderPipeline renderPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int srcWidth, int srcHeight, int textureWidth, int textureHeight) {
    blit(renderPipeline, texture, x, y, u, v, width, height, srcWidth, srcHeight, textureWidth, textureHeight, -1);
  }
  
  public void blit(RenderPipeline renderPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int srcWidth, int srcHeight, int textureWidth, int textureHeight, int color) {
    innerBlit(renderPipeline, texture, x, x + width, y, y + height, (u + 0.0F) / (float)textureWidth, (u + (float)srcWidth) / (float)textureWidth, (v + 0.0F) / (float)textureHeight, (v + (float)srcHeight) / (float)textureHeight, color);
  }
  
  public void blit(Identifier location, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
    innerBlit(RenderPipelines.GUI_TEXTURED, location, x0, x1, y0, y1, u0, u1, v0, v1, -1);
  }
  
  public void blit(GpuTextureView textureView, GpuSampler sampler, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
    innerBlit(RenderPipelines.GUI_TEXTURED, textureView, sampler, x0, y0, x1, y1, u0, u1, v0, v1, -1);
  }
  
  public void blitSprite(RenderPipeline renderPipeline, Identifier location, int x, int y, int width, int height) {
    blitSprite(renderPipeline, location, x, y, width, height, -1);
  }
  
  public void blitSprite(RenderPipeline renderPipeline, Identifier location, int x, int y, int width, int height, float alpha) {
    blitSprite(renderPipeline, location, x, y, width, height, ARGB.white(alpha));
  }
  
  public void blitSprite(RenderPipeline renderPipeline, Identifier location, int x, int y, int width, int height, int color) {
    assert false : "Decompilation failed at line #339 -> offsets [0]";
    assert false : "Decompilation failed at line #340 -> offsets [10]";
    assert false : "Decompilation failed at line #341 -> offsets [17]";
    assert false : "Decompilation failed at line #342 -> offsets [64]";
    assert false : "Decompilation failed at line #343 -> offsets [71]";
    assert false : "Decompilation failed at line #344 -> offsets [90]";
    assert false : "Decompilation failed at line #345 -> offsets [97]";
    assert false : "Decompilation failed at line #346 -> offsets [138]";
    assert false : "Decompilation failed at line #347 -> offsets [145]";
    assert false : "Decompilation failed at line #351 -> offsets [166]";
  }
  
  public void blitSprite(RenderPipeline renderPipeline, Identifier location, int spriteWidth, int spriteHeight, int textureX, int textureY, int x, int y, int width, int height) {
    blitSprite(renderPipeline, location, spriteWidth, spriteHeight, textureX, textureY, x, y, width, height, -1);
  }
  
  public void blitSprite(RenderPipeline renderPipeline, Identifier location, int spriteWidth, int spriteHeight, int textureX, int textureY, int x, int y, int width, int height, int color) {
    TextureAtlasSprite sprite = this.guiSprites.getSprite(location);
    GuiSpriteScaling scaling = getSpriteScaling(sprite);
    if (scaling instanceof GuiSpriteScaling.Stretch) {
      blitSprite(renderPipeline, sprite, spriteWidth, spriteHeight, textureX, textureY, x, y, width, height, color);
    } else {
      enableScissor(x, y, x + width, y + height);
      blitSprite(renderPipeline, location, x - textureX, y - textureY, spriteWidth, spriteHeight, color);
      disableScissor();
    } 
  }
  
  public void blitSprite(RenderPipeline renderPipeline, TextureAtlasSprite sprite, int x, int y, int width, int height) {
    blitSprite(renderPipeline, sprite, x, y, width, height, -1);
  }
  
  public void blitSprite(RenderPipeline renderPipeline, TextureAtlasSprite sprite, int x, int y, int width, int height, int color) {
    if (width == 0 || height == 0)
      return; 
    innerBlit(renderPipeline, 
        sprite.atlasLocation(), x, x + width, y, y + height, 

        
        sprite.getU0(), sprite.getU1(), 
        sprite.getV0(), sprite.getV1(), color);
  }
  
  private void blitSprite(RenderPipeline renderPipeline, TextureAtlasSprite sprite, int spriteWidth, int spriteHeight, int textureX, int textureY, int x, int y, int width, int height, int color) {
    if (width == 0 || height == 0)
      return; 
    innerBlit(renderPipeline, 
        sprite.atlasLocation(), x, x + width, y, y + height, 

        
        sprite.getU((float)textureX / (float)spriteWidth), 
        sprite.getU((float)(textureX + width) / (float)spriteWidth), 
        sprite.getV((float)textureY / (float)spriteHeight), 
        sprite.getV((float)(textureY + height) / (float)spriteHeight), color);
  }
  
  private void blitNineSlicedSprite(RenderPipeline renderPipeline, TextureAtlasSprite sprite, GuiSpriteScaling.NineSlice nineSlice, int x, int y, int width, int height, int color) {
    GuiSpriteScaling.NineSlice.Border border = nineSlice.border();
    int borderLeft = Math.min(border.left(), width / 2);
    int borderRight = Math.min(border.right(), width / 2);
    int borderTop = Math.min(border.top(), height / 2);
    int borderBottom = Math.min(border.bottom(), height / 2);
    if (width == nineSlice.width() && height == nineSlice.height()) {
      blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), 0, 0, x, y, width, height, color);
      return;
    } 
    if (height == nineSlice.height()) {
      blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), 0, 0, x, y, borderLeft, height, color);
      blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x + borderLeft, y, width - borderRight - borderLeft, height, borderLeft, 0, nineSlice.width() - borderRight - borderLeft, nineSlice.height(), nineSlice.width(), nineSlice.height(), color);
      blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), nineSlice.width() - borderRight, 0, x + width - borderRight, y, borderRight, height, color);
      return;
    } 
    if (width == nineSlice.width()) {
      blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), 0, 0, x, y, width, borderTop, color);
      blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x, y + borderTop, width, height - borderBottom - borderTop, 0, borderTop, nineSlice.width(), nineSlice.height() - borderBottom - borderTop, nineSlice.width(), nineSlice.height(), color);
      blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), 0, nineSlice.height() - borderBottom, x, y + height - borderBottom, width, borderBottom, color);
      return;
    } 
    blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), 0, 0, x, y, borderLeft, borderTop, color);
    blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x + borderLeft, y, width - borderRight - borderLeft, borderTop, borderLeft, 0, nineSlice.width() - borderRight - borderLeft, borderTop, nineSlice.width(), nineSlice.height(), color);
    blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), nineSlice.width() - borderRight, 0, x + width - borderRight, y, borderRight, borderTop, color);
    blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), 0, nineSlice.height() - borderBottom, x, y + height - borderBottom, borderLeft, borderBottom, color);
    blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x + borderLeft, y + height - borderBottom, width - borderRight - borderLeft, borderBottom, borderLeft, nineSlice.height() - borderBottom, nineSlice.width() - borderRight - borderLeft, borderBottom, nineSlice.width(), nineSlice.height(), color);
    blitSprite(renderPipeline, sprite, nineSlice.width(), nineSlice.height(), nineSlice.width() - borderRight, nineSlice.height() - borderBottom, x + width - borderRight, y + height - borderBottom, borderRight, borderBottom, color);
    blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x, y + borderTop, borderLeft, height - borderBottom - borderTop, 0, borderTop, borderLeft, nineSlice.height() - borderBottom - borderTop, nineSlice.width(), nineSlice.height(), color);
    blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x + borderLeft, y + borderTop, width - borderRight - borderLeft, height - borderBottom - borderTop, borderLeft, borderTop, nineSlice.width() - borderRight - borderLeft, nineSlice.height() - borderBottom - borderTop, nineSlice.width(), nineSlice.height(), color);
    blitNineSliceInnerSegment(renderPipeline, nineSlice, sprite, x + width - borderRight, y + borderTop, borderRight, height - borderBottom - borderTop, nineSlice.width() - borderRight, borderTop, borderRight, nineSlice.height() - borderBottom - borderTop, nineSlice.width(), nineSlice.height(), color);
  }
  
  private void blitNineSliceInnerSegment(RenderPipeline renderPipeline, GuiSpriteScaling.NineSlice nineSlice, TextureAtlasSprite sprite, int x, int y, int width, int height, int textureX, int textureY, int textureWidth, int textureHeight, int spriteWidth, int spriteHeight, int color) {
    if (width <= 0 || height <= 0)
      return; 
    if (nineSlice.stretchInner()) {
      innerBlit(renderPipeline, 
          sprite.atlasLocation(), x, x + width, y, y + height, 

          
          sprite.getU((float)textureX / (float)spriteWidth), 
          sprite.getU((float)(textureX + textureWidth) / (float)spriteWidth), 
          sprite.getV((float)textureY / (float)spriteHeight), 
          sprite.getV((float)(textureY + textureHeight) / (float)spriteHeight), color);
    } else {
      blitTiledSprite(renderPipeline, sprite, x, y, width, height, textureX, textureY, textureWidth, textureHeight, spriteWidth, spriteHeight, color);
    } 
  }
  
  private void blitTiledSprite(RenderPipeline renderPipeline, TextureAtlasSprite sprite, int x, int y, int width, int height, int textureX, int textureY, int tileWidth, int tileHeight, int spriteWidth, int spriteHeight, int color) {
    if (width <= 0 || height <= 0)
      return; 
    if (tileWidth <= 0 || tileHeight <= 0)
      throw new IllegalArgumentException("Tile size must be positive, got " + tileWidth + "x" + tileHeight); 
    AbstractTexture spriteTexture = this.minecraft.getTextureManager().getTexture(sprite.atlasLocation());
    GpuTextureView texture = spriteTexture.getTextureView();
    innerTiledBlit(renderPipeline, texture, spriteTexture.getSampler(), tileWidth, tileHeight, x, y, x + width, y + height, 

        
        sprite.getU((float)textureX / (float)spriteWidth), 
        sprite.getU((float)(textureX + tileWidth) / (float)spriteWidth), 
        sprite.getV((float)textureY / (float)spriteHeight), 
        sprite.getV((float)(textureY + tileHeight) / (float)spriteHeight), color);
  }
  
  private void innerBlit(RenderPipeline renderPipeline, Identifier location, int x0, int x1, int y0, int y1, float u0, float u1, float v0, float v1, int color) {
    AbstractTexture texture = this.minecraft.getTextureManager().getTexture(location);
    innerBlit(renderPipeline, texture.getTextureView(), texture.getSampler(), x0, y0, x1, y1, u0, u1, v0, v1, color);
  }
  
  private void innerBlit(RenderPipeline pipeline, GpuTextureView textureView, GpuSampler sampler, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1, int color) {
    this.guiRenderState.addGuiElement(new BlitRenderState(pipeline, TextureSetup.singleTexture(textureView, sampler), new Matrix3x2f((Matrix3x2fc)this.pose), x0, y0, x1, y1, u0, u1, v0, v1, color, this.scissorStack.peek()));
  }
  
  private void innerTiledBlit(RenderPipeline pipeline, GpuTextureView textureView, GpuSampler sampler, int tileWidth, int tileHeight, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1, int color) {
    this.guiRenderState.addGuiElement(new TiledBlitRenderState(pipeline, TextureSetup.singleTexture(textureView, sampler), new Matrix3x2f((Matrix3x2fc)this.pose), tileWidth, tileHeight, x0, y0, x1, y1, u0, u1, v0, v1, color, this.scissorStack.peek()));
  }
  
  private static GuiSpriteScaling getSpriteScaling(TextureAtlasSprite sprite) {
    return sprite.contents().<GuiMetadataSection>getAdditionalMetadata(GuiMetadataSection.TYPE).orElse(GuiMetadataSection.DEFAULT).scaling();
  }
  
  public void item(ItemStack itemStack, int x, int y) {
    item(this.minecraft.player, this.minecraft.level, itemStack, x, y, 0);
  }
  
  public void item(ItemStack itemStack, int x, int y, int seed) {
    item(this.minecraft.player, this.minecraft.level, itemStack, x, y, seed);
  }
  
  public void item(LivingEntity owner, ItemStack itemStack, int x, int y, int seed) {
    item(owner, owner.level(), itemStack, x, y, seed);
  }
  
  private void item(LivingEntity owner, Level level, ItemStack itemStack, int x, int y, int seed) {
    if (itemStack.isEmpty())
      return; 
    TrackingItemStackRenderState itemStackRenderState = new TrackingItemStackRenderState();
    this.minecraft.getItemModelResolver().updateForTopItem(itemStackRenderState, itemStack, ItemDisplayContext.GUI, level, owner, seed);
    try {
      this.guiRenderState.addItem(new GuiItemRenderState(new Matrix3x2f((Matrix3x2fc)this.pose), itemStackRenderState, x, y, 


            
            this.scissorStack.peek()));
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Rendering item");
      CrashReportCategory category = report.addCategory("Item being rendered");
      category.setDetail("Item Type", (CrashReportDetail<String>)(() -> String.valueOf(itemStack.getItem())));
      category.setDetail("Item Components", (CrashReportDetail<String>)(() -> String.valueOf(itemStack.getComponents())));
      category.setDetail("Item Foil", (CrashReportDetail<String>)(() -> String.valueOf(itemStack.hasFoil())));
      throw new ReportedException(report);
    } 
  }
  
  public void fakeItem(ItemStack itemStack, int x, int y) {
    fakeItem(itemStack, x, y, 0);
  }
  
  public void fakeItem(ItemStack itemStack, int x, int y, int seed) {
    item(null, this.minecraft.level, itemStack, x, y, seed);
  }
  
  public void itemDecorations(Font font, ItemStack itemStack, int x, int y) {
    itemDecorations(font, itemStack, x, y, null);
  }
  
  public void itemDecorations(Font font, ItemStack itemStack, int x, int y, String countText) {
    if (itemStack.isEmpty())
      return; 
    this.pose.pushMatrix();
    itemBar(itemStack, x, y);
    itemCooldown(itemStack, x, y);
    itemCount(font, itemStack, x, y, countText);
    this.pose.popMatrix();
  }
  
  private void itemBar(ItemStack itemStack, int x, int y) {
    if (itemStack.isBarVisible()) {
      int left = x + 2;
      int top = y + 13;
      fill(RenderPipelines.GUI, left, top, left + 13, top + 2, -16777216);
      fill(RenderPipelines.GUI, left, top, left + itemStack.getBarWidth(), top + 1, ARGB.opaque(itemStack.getBarColor()));
    } 
  }
  
  private void itemCount(Font font, ItemStack itemStack, int x, int y, String countText) {
    if (itemStack.getCount() != 1 || countText != null) {
      String amount = (countText == null) ? String.valueOf(itemStack.getCount()) : countText;
      text(font, amount, x + 19 - 2 - font.width(amount), y + 6 + 3, -1, true);
    } 
  }
  
  private void itemCooldown(ItemStack itemStack, int x, int y) {
    LocalPlayer player = this.minecraft.player;
    float cooldown = (player == null) ? 0.0F : player.getCooldowns().getCooldownPercent(itemStack, this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
    if (cooldown > 0.0F) {
      int top = y + Mth.floor(16.0F * (1.0F - cooldown));
      int bottom = top + Mth.ceil(16.0F * cooldown);
      fill(RenderPipelines.GUI, x, top, x + 16, bottom, Integer.MAX_VALUE);
    } 
  }
  
  public void map(MapRenderState mapRenderState) {
    Minecraft minecraft = Minecraft.getInstance();
    TextureManager textureManager = minecraft.getTextureManager();
    AbstractTexture texture = textureManager.getTexture(mapRenderState.texture);
    innerBlit(RenderPipelines.GUI_TEXTURED, texture.getTextureView(), texture.getSampler(), 0, 0, 128, 128, 0.0F, 1.0F, 0.0F, 1.0F, -1);
    for (MapRenderState.MapDecorationRenderState decoration : mapRenderState.decorations) {
      if (!decoration.renderOnFrame)
        continue; 
      this.pose.pushMatrix();
      this.pose.translate((float)decoration.x / 2.0F + 64.0F, (float)decoration.y / 2.0F + 64.0F);
      this.pose.rotate(0.017453292F * (float)decoration.rot * 360.0F / 16.0F);
      this.pose.scale(4.0F, 4.0F);
      this.pose.translate(-0.125F, 0.125F);
      TextureAtlasSprite atlasSprite = decoration.atlasSprite;
      if (atlasSprite != null) {
        AbstractTexture decorationTexture = textureManager.getTexture(atlasSprite.atlasLocation());
        innerBlit(RenderPipelines.GUI_TEXTURED, decorationTexture.getTextureView(), decorationTexture.getSampler(), -1, -1, 1, 1, atlasSprite.getU0(), atlasSprite.getU1(), atlasSprite.getV1(), atlasSprite.getV0(), -1);
      } 
      this.pose.popMatrix();
      if (decoration.name != null) {
        Font font = minecraft.font;
        float width = (float)font.width(decoration.name);
        Objects.requireNonNull(font);
        float scale = Mth.clamp(25.0F / width, 0.0F, 6.0F / 9.0F);
        this.pose.pushMatrix();
        this.pose.translate((float)decoration.x / 2.0F + 64.0F - width * scale / 2.0F, (float)decoration.y / 2.0F + 64.0F + 4.0F);
        this.pose.scale(scale, scale);
        this.guiRenderState.addText(new GuiTextRenderState(font, decoration.name.getVisualOrderText(), new Matrix3x2f((Matrix3x2fc)this.pose), 0, 0, -1, Integer.MIN_VALUE, false, false, this.scissorStack.peek()));
        this.pose.popMatrix();
      } 
    } 
  }
  
  public void entity(EntityRenderState renderState, float scale, Vector3fc translation, Quaternionfc rotation, Quaternionfc overrideCameraAngle, int x0, int y0, int x1, int y1) {
    renderState.lightCoords = 15728880;
    this.guiRenderState.addPicturesInPictureState(new GuiEntityRenderState(renderState, translation, rotation, overrideCameraAngle, x0, y0, x1, y1, scale, this.scissorStack.peek()));
  }
  
  public void skin(Model.Simple playerModel, Identifier texture, float scale, float rotationX, float rotationY, float pivotY, int x0, int y0, int x1, int y1) {
    this.guiRenderState.addPicturesInPictureState(new GuiSkinRenderState(playerModel, texture, rotationX, rotationY, pivotY, x0, y0, x1, y1, scale, this.scissorStack.peek()));
  }
  
  public void book(BookModel bookModel, Identifier texture, float scale, float open, float flip, int x0, int y0, int x1, int y1) {
    this.guiRenderState.addPicturesInPictureState(new GuiBookModelRenderState(bookModel, texture, open, flip, x0, y0, x1, y1, scale, this.scissorStack.peek()));
  }
  
  public void bannerPattern(BannerFlagModel flag, DyeColor baseColor, BannerPatternLayers resultBannerPatterns, int x0, int y0, int x1, int y1) {
    this.guiRenderState.addPicturesInPictureState(new GuiBannerResultRenderState(flag, baseColor, resultBannerPatterns, x0, y0, x1, y1, this.scissorStack.peek()));
  }
  
  public void profilerChart(List<ResultField> chartData, int x0, int y0, int x1, int y1) {
    this.guiRenderState.addPicturesInPictureState(new GuiProfilerChartRenderState(chartData, x0, y0, x1, y1, this.scissorStack.peek()));
  }
  
  public void setTooltipForNextFrame(Component component, int x, int y) {
    setTooltipForNextFrame(List.of(component.getVisualOrderText()), x, y);
  }
  
  public void setTooltipForNextFrame(List<FormattedCharSequence> formattedCharSequences, int x, int y) {
    setTooltipForNextFrame(this.minecraft.font, formattedCharSequences, DefaultTooltipPositioner.INSTANCE, x, y, false);
  }
  
  public void setTooltipForNextFrame(Font font, ItemStack itemStack, int xo, int yo) {
    setTooltipForNextFrame(font, Screen.getTooltipFromItem(this.minecraft, itemStack), itemStack.getTooltipImage(), xo, yo, itemStack.<Identifier>get(DataComponents.TOOLTIP_STYLE));
  }
  
  public void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> optionalImage, int xo, int yo) {
    setTooltipForNextFrame(font, texts, optionalImage, xo, yo, null);
  }
  
  public void setTooltipForNextFrame(Font font, List<Component> texts, Optional<TooltipComponent> optionalImage, int xo, int yo, Identifier style) {
    List<ClientTooltipComponent> components = (List<ClientTooltipComponent>)texts.stream()
      .map(Component::getVisualOrderText)
      .map(ClientTooltipComponent::create)
      .collect(Util.toMutableList());
    optionalImage.ifPresent(image -> components.add(components.isEmpty() ? 0 : 1, ClientTooltipComponent.create(image)));
    setTooltipForNextFrameInternal(font, components, xo, yo, DefaultTooltipPositioner.INSTANCE, style, false);
  }
  
  public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> tooltip, Optional<TooltipComponent> component, ClientTooltipPositioner positioner, int xo, int yo, boolean replaceExisting, Identifier style) {
    List<ClientTooltipComponent> components = (List<ClientTooltipComponent>)tooltip.stream().map(ClientTooltipComponent::create).collect(Collectors.toList());
    component.ifPresent(tooltipComponent -> components.add(components.isEmpty() ? 0 : 1, ClientTooltipComponent.create(tooltipComponent)));
    setTooltipForNextFrameInternal(font, components, xo, yo, positioner, style, replaceExisting);
  }
  
  public void setTooltipForNextFrame(Font font, Component text, int xo, int yo) {
    setTooltipForNextFrame(font, text, xo, yo, null);
  }
  
  public void setTooltipForNextFrame(Font font, Component text, int xo, int yo, Identifier style) {
    setTooltipForNextFrame(font, List.of(text.getVisualOrderText()), xo, yo, style);
  }
  
  public void setComponentTooltipForNextFrame(Font font, List<Component> lines, int xo, int yo) {
    setComponentTooltipForNextFrame(font, lines, xo, yo, null);
  }
  
  public void setComponentTooltipForNextFrame(Font font, List<Component> lines, int xo, int yo, Identifier style) {
    setTooltipForNextFrameInternal(font, lines.stream().map(Component::getVisualOrderText).map(ClientTooltipComponent::create).toList(), xo, yo, DefaultTooltipPositioner.INSTANCE, style, false);
  }
  
  public void setTooltipForNextFrame(Font font, List<? extends FormattedCharSequence> lines, int xo, int yo) {
    setTooltipForNextFrame(font, lines, xo, yo, null);
  }
  
  public void setTooltipForNextFrame(Font font, List<? extends FormattedCharSequence> lines, int xo, int yo, Identifier style) {
    setTooltipForNextFrameInternal(font, (List<ClientTooltipComponent>)lines.stream().map(ClientTooltipComponent::create).collect(Collectors.toList()), xo, yo, DefaultTooltipPositioner.INSTANCE, style, false);
  }
  
  public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> tooltip, ClientTooltipPositioner positioner, int xo, int yo, boolean replaceExisting) {
    setTooltipForNextFrameInternal(font, (List<ClientTooltipComponent>)tooltip.stream().map(ClientTooltipComponent::create).collect(Collectors.toList()), xo, yo, positioner, null, replaceExisting);
  }
  
  private void setTooltipForNextFrameInternal(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style, boolean replaceExisting) {
    if (lines.isEmpty())
      return; 
    if (this.deferredTooltip == null || replaceExisting)
      this.deferredTooltip = (() -> tooltip(font, lines, xo, yo, positioner, style)); 
  }
  
  public void tooltip(Font font, List<ClientTooltipComponent> lines, int xo, int yo, ClientTooltipPositioner positioner, Identifier style) {
    int textWidth = 0;
    int tempHeight = (lines.size() == 1) ? -2 : 0;
    for (ClientTooltipComponent line : lines) {
      int lineWidth = line.getWidth(font);
      if (lineWidth > textWidth)
        textWidth = lineWidth; 
      tempHeight += line.getHeight(font);
    } 
    int w = textWidth;
    int h = tempHeight;
    Vector2ic positionedTooltip = positioner.positionTooltip(guiWidth(), guiHeight(), xo, yo, w, h);
    int x = positionedTooltip.x();
    int y = positionedTooltip.y();
    this.pose.pushMatrix();
    TooltipRenderUtil.extractTooltipBackground(this, x, y, w, h, style);
    int localY = y;
    for (int j = 0; j < lines.size(); j++) {
      ClientTooltipComponent line = lines.get(j);
      line.extractText(this, font, x, localY);
      localY += line.getHeight(font) + ((j == 0) ? 2 : 0);
    } 
    localY = y;
    for (int i = 0; i < lines.size(); i++) {
      ClientTooltipComponent line = lines.get(i);
      line.extractImage(font, x, localY, w, h, this);
      localY += line.getHeight(font) + ((i == 0) ? 2 : 0);
    } 
    this.pose.popMatrix();
  }
  
  public void setPreeditOverlay(Renderable preeditOverlay) {
    this.preeditOverlay = preeditOverlay;
  }
  
  public void extractDeferredElements(int mouseX, int mouseY, float a) {
    if (this.hoveredTextStyle != null)
      componentHoverEffect(this.minecraft.font, this.hoveredTextStyle, mouseX, mouseY); 
    if (this.clickableTextStyle != null && this.clickableTextStyle.getClickEvent() != null)
      requestCursor(CursorTypes.POINTING_HAND); 
    if (this.preeditOverlay != null) {
      nextStratum();
      this.preeditOverlay.extractRenderState(this, mouseX, mouseY, a);
    } 
    if (this.deferredTooltip != null) {
      nextStratum();
      this.deferredTooltip.run();
      this.deferredTooltip = null;
    } 
  }
  
  private void componentHoverEffect(Font font, Style hoveredStyle, int xMouse, int yMouse) {
    assert false : "Decompilation failed at line #783 -> offsets [0]";
    assert false : "Decompilation failed at line #784 -> offsets [7]";
    assert false : "Decompilation failed at line #785 -> offsets [56]";
    assert false : "Decompilation failed at line #786 -> offsets [74]";
    assert false : "Decompilation failed at line #787 -> offsets [90]";
    assert false : "Decompilation failed at line #788 -> offsets [108]";
    assert false : "Decompilation failed at line #789 -> offsets [121]";
    assert false : "Decompilation failed at line #792 -> offsets [137, 187]";
    assert false : "Decompilation failed at line #793 -> offsets [155]";
    assert false : "Decompilation failed at line #795 -> offsets [184]";
    assert false : "Decompilation failed at line #798 -> offsets [204]";
  }
  
  public TextureAtlasSprite getSprite(SpriteId sprite) {
    return this.sprites.get(sprite);
  }
  
  public ActiveTextCollector textRendererForWidget(AbstractWidget owner, HoveredTextEffects hoveredTextEffects) {
    return new RenderingTextCollector(createDefaultTextParameters(owner.getAlpha()), hoveredTextEffects, null);
  }
  
  public ActiveTextCollector textRenderer() {
    return textRenderer(HoveredTextEffects.TOOLTIP_ONLY);
  }
  
  public ActiveTextCollector textRenderer(HoveredTextEffects hoveredTextEffects) {
    return textRenderer(hoveredTextEffects, null);
  }
  
  public ActiveTextCollector textRenderer(HoveredTextEffects hoveredTextEffects, Consumer<Style> additionalHoverStyleConsumer) {
    return new RenderingTextCollector(createDefaultTextParameters(1.0F), hoveredTextEffects, additionalHoverStyleConsumer);
  }
  
  private ActiveTextCollector.Parameters createDefaultTextParameters(float opacity) {
    return new ActiveTextCollector.Parameters(new Matrix3x2f((Matrix3x2fc)this.pose), opacity, this.scissorStack.peek());
  }
  
  private static class ScissorStack {
    private final ScreenRectangle screenSize;
    
    private final Deque<ScreenRectangle> stack = new ArrayDeque<>();
    
    private ScissorStack(ScreenRectangle screenSize) {
      this.screenSize = screenSize;
    }
    
    public void push(ScreenRectangle rectangle) {
      ScreenRectangle lastRectangle = Objects.<ScreenRectangle>requireNonNullElse(this.stack.peekLast(), this.screenSize);
      ScreenRectangle intersection = Objects.<ScreenRectangle>requireNonNullElse(rectangle.intersection(lastRectangle), ScreenRectangle.empty());
      this.stack.addLast(intersection);
    }
    
    public void pop() {
      if (this.stack.isEmpty())
        throw new IllegalStateException("Scissor stack underflow"); 
      this.stack.removeLast();
    }
    
    public ScreenRectangle peek() {
      return this.stack.peekLast();
    }
    
    public boolean containsPoint(int x, int y) {
      if (this.stack.isEmpty())
        return true; 
      return this.stack.peek().containsPoint(x, y);
    }
  }
  
  public enum HoveredTextEffects {
    NONE(false, false),
    TOOLTIP_ONLY(true, false),
    TOOLTIP_AND_CURSOR(true, true);
    
    public final boolean allowTooltip;
    
    public final boolean allowCursorChanges;
    
    HoveredTextEffects(boolean allowTooltip, boolean allowCursorChanges) {
      this.allowTooltip = allowTooltip;
      this.allowCursorChanges = allowCursorChanges;
    }
    
    public static HoveredTextEffects notClickable(boolean canTooltip) {
      return canTooltip ? TOOLTIP_ONLY : NONE;
    }
  }
  
  private class RenderingTextCollector implements ActiveTextCollector, Consumer<Style> {
    private ActiveTextCollector.Parameters defaultParameters;
    
    private final GuiGraphicsExtractor.HoveredTextEffects hoveredTextEffects;
    
    private final Consumer<Style> additionalConsumer;
    
    private RenderingTextCollector(ActiveTextCollector.Parameters initialParameters, GuiGraphicsExtractor.HoveredTextEffects hoveredTextEffects, Consumer<Style> additonalConsumer) {
      this.defaultParameters = initialParameters;
      this.hoveredTextEffects = hoveredTextEffects;
      this.additionalConsumer = additonalConsumer;
    }
    
    public ActiveTextCollector.Parameters defaultParameters() {
      return this.defaultParameters;
    }
    
    public void defaultParameters(ActiveTextCollector.Parameters newParameters) {
      this.defaultParameters = newParameters;
    }
    
    public void accept(Style style) {
      if (this.hoveredTextEffects.allowTooltip && style.getHoverEvent() != null)
        GuiGraphicsExtractor.this.hoveredTextStyle = style; 
      if (this.hoveredTextEffects.allowCursorChanges && style.getClickEvent() != null)
        GuiGraphicsExtractor.this.clickableTextStyle = style; 
      if (this.additionalConsumer != null)
        this.additionalConsumer.accept(style); 
    }
    
    public void accept(TextAlignment alignment, int anchorX, int y, ActiveTextCollector.Parameters parameters, FormattedCharSequence text) {
      boolean needsFullStyleScan = (this.hoveredTextEffects.allowCursorChanges || this.hoveredTextEffects.allowTooltip || this.additionalConsumer != null);
      int leftX = alignment.calculateLeft(anchorX, GuiGraphicsExtractor.this.minecraft.font, text);
      GuiTextRenderState renderState = new GuiTextRenderState(GuiGraphicsExtractor.this.minecraft.font, text, parameters.pose(), leftX, y, ARGB.white(parameters.opacity()), 0, true, needsFullStyleScan, parameters.scissor());
      if (ARGB.as8BitChannel(parameters.opacity()) != 0)
        GuiGraphicsExtractor.this.guiRenderState.addText(renderState); 
      if (needsFullStyleScan)
        ActiveTextCollector.findElementUnderCursor(renderState, (float)GuiGraphicsExtractor.this.mouseX, (float)GuiGraphicsExtractor.this.mouseY, this); 
    }
    
    public void acceptScrolling(Component message, int centerX, int left, int right, int top, int bottom, ActiveTextCollector.Parameters parameters) {
      int lineWidth = GuiGraphicsExtractor.this.minecraft.font.width(message);
      Objects.requireNonNull(GuiGraphicsExtractor.this.minecraft.font);
      int lineHeight = 9;
      defaultScrollingHelper(message, centerX, left, right, top, bottom, lineWidth, lineHeight, parameters);
    }
  }
}
