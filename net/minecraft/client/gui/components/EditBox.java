package net.minecraft.client.gui.components;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;

public class EditBox extends AbstractWidget {
  private static final WidgetSprites SPRITES = new WidgetSprites(Identifier.withDefaultNamespace("widget/text_field"), Identifier.withDefaultNamespace("widget/text_field_highlighted"));
  
  public static final int BACKWARDS = -1;
  
  public static final int FORWARDS = 1;
  
  public static final int DEFAULT_TEXT_COLOR = -2039584;
  
  public static final Style DEFAULT_HINT_STYLE = Style.EMPTY.withColor(ChatFormatting.DARK_GRAY);
  
  public static final Style SEARCH_HINT_STYLE = Style.EMPTY.applyFormats(new ChatFormatting[] { ChatFormatting.GRAY, ChatFormatting.ITALIC });
  
  private final Font font;
  
  private String value = "";
  
  private int maxLength = 32;
  
  private boolean bordered = true;
  
  private boolean canLoseFocus = true;
  
  private boolean isEditable = true;
  
  private boolean centered = false;
  
  private boolean textShadow = true;
  
  private boolean invertHighlightedTextColor = true;
  
  private int displayPos;
  
  private int cursorPos;
  
  private int highlightPos;
  
  private int textColor = -2039584;
  
  private int textColorUneditable = -9408400;
  
  private String suggestion;
  
  private Consumer<String> responder;
  
  private final List<TextFormatter> formatters = new ArrayList<>();
  
  private Component hint;
  
  private IMEPreeditOverlay preeditOverlay;
  
  private long focusedTime = Util.getMillis();
  
  private int textX;
  
  private int textY;
  
  public EditBox(Font font, Component narration) {
    this(font, 150, 20, narration);
  }
  
  public EditBox(Font font, int width, int height, Component narration) {
    this(font, 0, 0, width, height, narration);
  }
  
  public EditBox(Font font, int x, int y, int width, int height, Component narration) {
    this(font, x, y, width, height, null, narration);
  }
  
  public EditBox(Font font, int x, int y, int width, int height, EditBox oldBox, Component narration) {
    super(x, y, width, height, narration);
    this.font = font;
    if (oldBox != null)
      setValue(oldBox.getValue()); 
    updateTextPosition();
  }
  
  public void setResponder(Consumer<String> responder) {
    this.responder = responder;
  }
  
  public void addFormatter(TextFormatter formatter) {
    this.formatters.add(formatter);
  }
  
  protected MutableComponent createNarrationMessage() {
    Component message = getMessage();
    return Component.translatable("gui.narrate.editBox", new Object[] { message, this.value });
  }
  
  public void setValue(String value) {
    if (value.length() > this.maxLength) {
      this.value = value.substring(0, this.maxLength);
    } else {
      this.value = value;
    } 
    moveCursorToEnd(false);
    setHighlightPos(this.cursorPos);
    onValueChange(value);
  }
  
  public String getValue() {
    return this.value;
  }
  
  public String getHighlighted() {
    int start = Math.min(this.cursorPos, this.highlightPos);
    int end = Math.max(this.cursorPos, this.highlightPos);
    return this.value.substring(start, end);
  }
  
  public void setX(int x) {
    super.setX(x);
    updateTextPosition();
  }
  
  public void setY(int y) {
    super.setY(y);
    updateTextPosition();
  }
  
  public void insertText(String input) {
    int start = Math.min(this.cursorPos, this.highlightPos);
    int end = Math.max(this.cursorPos, this.highlightPos);
    int maxInsertionLength = this.maxLength - this.value.length() - (start - end);
    if (maxInsertionLength <= 0)
      return; 
    String text = StringUtil.filterText(input);
    int insertionLength = text.length();
    if (maxInsertionLength < insertionLength) {
      if (Character.isHighSurrogate(text.charAt(maxInsertionLength - 1)))
        maxInsertionLength--; 
      text = text.substring(0, maxInsertionLength);
      insertionLength = maxInsertionLength;
    } 
    this.value = new StringBuilder(this.value).replace(start, end, text).toString();
    setCursorPosition(start + insertionLength);
    setHighlightPos(this.cursorPos);
    onValueChange(this.value);
  }
  
  private void onValueChange(String value) {
    if (this.responder != null)
      this.responder.accept(value); 
    updateTextPosition();
  }
  
  private void deleteText(int dir, boolean wholeWord) {
    if (wholeWord) {
      deleteWords(dir);
    } else {
      deleteChars(dir);
    } 
  }
  
  public void deleteWords(int dir) {
    if (this.value.isEmpty())
      return; 
    if (this.highlightPos != this.cursorPos) {
      insertText("");
      return;
    } 
    deleteCharsToPos(getWordPosition(dir));
  }
  
  public void deleteChars(int dir) {
    deleteCharsToPos(getCursorPos(dir));
  }
  
  public void deleteCharsToPos(int pos) {
    if (this.value.isEmpty())
      return; 
    if (this.highlightPos != this.cursorPos) {
      insertText("");
      return;
    } 
    int start = Math.min(pos, this.cursorPos);
    int end = Math.max(pos, this.cursorPos);
    if (start == end)
      return; 
    this.value = new StringBuilder(this.value).delete(start, end).toString();
    setCursorPosition(start);
    onValueChange(this.value);
    moveCursorTo(start, false);
  }
  
  public int getWordPosition(int dir) {
    return getWordPosition(dir, getCursorPosition());
  }
  
  private int getWordPosition(int dir, int from) {
    return getWordPosition(dir, from, true);
  }
  
  private int getWordPosition(int dir, int from, boolean stripSpaces) {
    int result = from;
    boolean reverse = (dir < 0);
    int abs = Math.abs(dir);
    for (int i = 0; i < abs; i++) {
      if (reverse) {
        while (stripSpaces && result > 0 && this.value.charAt(result - 1) == ' ')
          result--; 
        while (result > 0 && this.value.charAt(result - 1) != ' ')
          result--; 
      } else {
        int length = this.value.length();
        result = this.value.indexOf(' ', result);
        if (result == -1) {
          result = length;
        } else {
          while (stripSpaces && result < length && this.value.charAt(result) == ' ')
            result++; 
        } 
      } 
    } 
    return result;
  }
  
  public void moveCursor(int dir, boolean hasShiftDown) {
    moveCursorTo(getCursorPos(dir), hasShiftDown);
  }
  
  private int getCursorPos(int dir) {
    return Util.offsetByCodepoints(this.value, this.cursorPos, dir);
  }
  
  public void moveCursorTo(int dir, boolean extendSelection) {
    setCursorPosition(dir);
    if (!extendSelection)
      setHighlightPos(this.cursorPos); 
    updateTextPosition();
  }
  
  public void setCursorPosition(int pos) {
    this.cursorPos = Mth.clamp(pos, 0, this.value.length());
    scrollTo(this.cursorPos);
  }
  
  public void moveCursorToStart(boolean hasShiftDown) {
    moveCursorTo(0, hasShiftDown);
  }
  
  public void moveCursorToEnd(boolean hasShiftDown) {
    moveCursorTo(this.value.length(), hasShiftDown);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (!isActive() || !isFocused())
      return false; 
    switch (event.key()) {
      case 263:
        if (event.hasControlDownWithQuirk()) {
          moveCursorTo(getWordPosition(-1), event.hasShiftDown());
        } else {
          moveCursor(-1, event.hasShiftDown());
        } 
        return true;
      case 262:
        if (event.hasControlDownWithQuirk()) {
          moveCursorTo(getWordPosition(1), event.hasShiftDown());
        } else {
          moveCursor(1, event.hasShiftDown());
        } 
        return true;
      case 259:
        if (this.isEditable)
          deleteText(-1, event.hasControlDownWithQuirk()); 
        return true;
      case 261:
        if (this.isEditable)
          deleteText(1, event.hasControlDownWithQuirk()); 
        return true;
      case 268:
        moveCursorToStart(event.hasShiftDown());
        return true;
      case 269:
        moveCursorToEnd(event.hasShiftDown());
        return true;
    } 
    if (event.isSelectAll()) {
      moveCursorToEnd(false);
      setHighlightPos(0);
      return true;
    } 
    if (event.isCopy()) {
      (Minecraft.getInstance()).keyboardHandler.setClipboard(getHighlighted());
      return true;
    } 
    if (event.isPaste()) {
      if (isEditable())
        insertText((Minecraft.getInstance()).keyboardHandler.getClipboard()); 
      return true;
    } 
    if (event.isCut()) {
      (Minecraft.getInstance()).keyboardHandler.setClipboard(getHighlighted());
      if (isEditable())
        insertText(""); 
      return true;
    } 
    return false;
  }
  
  public boolean canConsumeInput() {
    return (isActive() && isFocused() && isEditable());
  }
  
  public boolean charTyped(CharacterEvent event) {
    if (!canConsumeInput())
      return false; 
    if (event.isAllowedChatCharacter()) {
      if (this.isEditable)
        insertText(event.codepointAsString()); 
      return true;
    } 
    return false;
  }
  
  public boolean preeditUpdated(PreeditEvent event) {
    Objects.requireNonNull(this.font);
    this.preeditOverlay = (event != null) ? new IMEPreeditOverlay(event, this.font, 9 + 1) : null;
    return true;
  }
  
  private int findClickedPositionInText(MouseButtonEvent event) {
    int positionInText = Math.min(Mth.floor(event.x()) - this.textX, getInnerWidth());
    String displayed = this.value.substring(this.displayPos);
    return this.displayPos + this.font.plainSubstrByWidth(displayed, positionInText).length();
  }
  
  private void selectWord(MouseButtonEvent event) {
    int clickedPosition = findClickedPositionInText(event);
    int wordStart = getWordPosition(-1, clickedPosition);
    int wordEnd = getWordPosition(1, clickedPosition);
    moveCursorTo(wordStart, false);
    moveCursorTo(wordEnd, true);
  }
  
  public void onClick(MouseButtonEvent event, boolean doubleClick) {
    if (doubleClick) {
      selectWord(event);
    } else {
      moveCursorTo(findClickedPositionInText(event), event.hasShiftDown());
    } 
  }
  
  protected void onDrag(MouseButtonEvent event, double dx, double dy) {
    moveCursorTo(findClickedPositionInText(event), true);
  }
  
  public void playDownSound(SoundManager soundManager) {}
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (!isVisible())
      return; 
    if (isBordered()) {
      Identifier sprite = SPRITES.get(isActive(), isFocused());
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getX(), getY(), getWidth(), getHeight());
    } 
    int color = this.isEditable ? this.textColor : this.textColorUneditable;
    int relCursorPos = this.cursorPos - this.displayPos;
    String displayed = this.font.plainSubstrByWidth(this.value.substring(this.displayPos), getInnerWidth());
    boolean cursorOnScreen = (relCursorPos >= 0 && relCursorPos <= displayed.length());
    boolean showCursor = (isFocused() && TextCursorUtils.isCursorVisible(Util.getMillis() - this.focusedTime) && cursorOnScreen);
    int drawX = this.textX;
    int relHighlightPos = Mth.clamp(this.highlightPos - this.displayPos, 0, displayed.length());
    if (!displayed.isEmpty()) {
      String half = cursorOnScreen ? displayed.substring(0, relCursorPos) : displayed;
      FormattedCharSequence charSequence = applyFormat(half, this.displayPos);
      graphics.text(this.font, charSequence, drawX, this.textY, color, this.textShadow);
      drawX += this.font.width(charSequence) + 1;
    } 
    boolean insert = (this.cursorPos < this.value.length() || this.value.length() >= getMaxLength());
    int cursorX = drawX;
    if (!cursorOnScreen) {
      cursorX = (relCursorPos > 0) ? (this.textX + this.width) : this.textX;
    } else if (insert) {
      cursorX--;
      drawX--;
    } 
    if (!displayed.isEmpty() && cursorOnScreen && relCursorPos < displayed.length())
      graphics.text(this.font, applyFormat(displayed.substring(relCursorPos), this.cursorPos), drawX, this.textY, color, this.textShadow); 
    if (this.hint != null && displayed.isEmpty() && !isFocused())
      graphics.text(this.font, this.hint, drawX, this.textY, color); 
    if (!insert && this.suggestion != null)
      graphics.text(this.font, this.suggestion, cursorX - 1, this.textY, -8355712, this.textShadow); 
    if (relHighlightPos != relCursorPos) {
      int highlightX = this.textX + this.font.width(displayed.substring(0, relHighlightPos));
      Objects.requireNonNull(this.font);
      graphics.textHighlight(Math.min(cursorX, getX() + this.width), this.textY - 1, Math.min(highlightX - 1, getX() + this.width), this.textY + 1 + 9, this.invertHighlightedTextColor);
    } 
    if (showCursor)
      if (insert) {
        Objects.requireNonNull(this.font);
        TextCursorUtils.extractInsertCursor(graphics, cursorX, this.textY, color, 9 + 1);
      } else {
        TextCursorUtils.extractAppendCursor(graphics, this.font, cursorX, this.textY, color, this.textShadow);
      }  
    if (isHovered())
      graphics.requestCursor(isEditable() ? CursorTypes.IBEAM : CursorTypes.NOT_ALLOWED); 
    if (this.preeditOverlay != null) {
      this.preeditOverlay.updateInputPosition(cursorX, this.textY);
      graphics.setPreeditOverlay(this.preeditOverlay);
    } 
  }
  
  private FormattedCharSequence applyFormat(String text, int offset) {
    for (TextFormatter formatter : this.formatters) {
      FormattedCharSequence formattedCharSequence = formatter.format(text, offset);
      if (formattedCharSequence != null)
        return formattedCharSequence; 
    } 
    return FormattedCharSequence.forward(text, Style.EMPTY);
  }
  
  private void updateTextPosition() {
    if (this.font == null)
      return; 
    String displayed = this.font.plainSubstrByWidth(this.value.substring(this.displayPos), getInnerWidth());
    this.textX = getX() + (isCentered() ? ((getWidth() - this.font.width(displayed)) / 2) : (this.bordered ? 4 : 0));
    this.textY = this.bordered ? (getY() + (this.height - 8) / 2) : getY();
  }
  
  public void setMaxLength(int maxLength) {
    this.maxLength = maxLength;
    if (this.value.length() > maxLength) {
      this.value = this.value.substring(0, maxLength);
      onValueChange(this.value);
    } 
  }
  
  private int getMaxLength() {
    return this.maxLength;
  }
  
  public int getCursorPosition() {
    return this.cursorPos;
  }
  
  public boolean isBordered() {
    return this.bordered;
  }
  
  public void setBordered(boolean bordered) {
    this.bordered = bordered;
    updateTextPosition();
  }
  
  public void setTextColor(int textColor) {
    this.textColor = textColor;
  }
  
  public void setTextColorUneditable(int textColorUneditable) {
    this.textColorUneditable = textColorUneditable;
  }
  
  public void setFocused(boolean focused) {
    if (!this.canLoseFocus && !focused)
      return; 
    super.setFocused(focused);
    if (focused)
      this.focusedTime = Util.getMillis(); 
    if (isEditable())
      Minecraft.getInstance().onTextInputFocusChange(this, focused); 
  }
  
  private boolean isEditable() {
    return this.isEditable;
  }
  
  public void setEditable(boolean isEditable) {
    if (isFocused())
      Minecraft.getInstance().onTextInputFocusChange(this, isEditable); 
    this.isEditable = isEditable;
  }
  
  private boolean isCentered() {
    return this.centered;
  }
  
  public void setCentered(boolean centered) {
    this.centered = centered;
    updateTextPosition();
  }
  
  public void setTextShadow(boolean textShadow) {
    this.textShadow = textShadow;
  }
  
  public void setInvertHighlightedTextColor(boolean invertHighlightedTextColor) {
    this.invertHighlightedTextColor = invertHighlightedTextColor;
  }
  
  public int getInnerWidth() {
    return isBordered() ? (this.width - 8) : this.width;
  }
  
  public void setHighlightPos(int pos) {
    this.highlightPos = Mth.clamp(pos, 0, this.value.length());
    scrollTo(this.highlightPos);
  }
  
  private void scrollTo(int pos) {
    if (this.font == null)
      return; 
    this.displayPos = Math.min(this.displayPos, this.value.length());
    int innerWidth = getInnerWidth();
    String displayed = this.font.plainSubstrByWidth(this.value.substring(this.displayPos), innerWidth);
    int lastPos = displayed.length() + this.displayPos;
    if (pos == this.displayPos)
      this.displayPos -= this.font.plainSubstrByWidth(this.value, innerWidth, true).length(); 
    if (pos > lastPos) {
      this.displayPos += pos - lastPos;
    } else if (pos <= this.displayPos) {
      this.displayPos -= this.displayPos - pos;
    } 
    this.displayPos = Mth.clamp(this.displayPos, 0, this.value.length());
  }
  
  public void setCanLoseFocus(boolean canLoseFocus) {
    this.canLoseFocus = canLoseFocus;
  }
  
  public boolean isVisible() {
    return this.visible;
  }
  
  public void setVisible(boolean visible) {
    this.visible = visible;
  }
  
  public void setSuggestion(String suggestion) {
    this.suggestion = suggestion;
  }
  
  public int getScreenX(int charIndex) {
    if (charIndex > this.value.length())
      return getX(); 
    return getX() + this.font.width(this.value.substring(0, charIndex));
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, createNarrationMessage());
  }
  
  public void setHint(Component hint) {
    boolean hasNoStyle = hint.getStyle().equals(Style.EMPTY);
    this.hint = hasNoStyle ? hint.copy().withStyle(DEFAULT_HINT_STYLE) : hint;
  }
  
  @FunctionalInterface
  public static interface TextFormatter {
    FormattedCharSequence format(String param1String, int param1Int);
  }
}
