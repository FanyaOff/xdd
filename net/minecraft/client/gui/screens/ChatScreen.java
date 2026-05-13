package net.minecraft.client.gui.screens;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.ChatAbilities;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import org.apache.commons.lang3.StringUtils;

public class ChatScreen extends Screen {
  public static final double MOUSE_SCROLL_SPEED = 7.0D;
  
  private static final Component USAGE_TEXT = Component.translatable("chat_screen.usage");
  
  private static final Component RESTRICTED_NARRATION_TEXT = Component.translatable("chat_screen.restricted.narration");
  
  public static final int USAGE_BACKGROUND_COLOR = -805306368;
  
  private final boolean closeOnSubmit;
  
  private String historyBuffer = "";
  
  private int historyPos = -1;
  
  protected EditBox input;
  
  protected String initial;
  
  protected boolean isDraft;
  
  private ChatComponent.DisplayMode displayMode = ChatComponent.DisplayMode.FOREGROUND;
  
  protected ExitReason exitReason = ExitReason.INTERRUPTED;
  
  private CommandSuggestions commandSuggestions;
  
  public ChatScreen(String initial, boolean isDraft) {
    this(initial, isDraft, true);
  }
  
  public ChatScreen(String initial, boolean isDraft, boolean closeOnSubmit) {
    super(Component.translatable("chat_screen.title"));
    this.closeOnSubmit = closeOnSubmit;
    this.initial = initial;
    this.isDraft = isDraft;
  }
  
  protected void init() {
    this.historyPos = this.minecraft.gui.hud.getChat().getRecentChat().size();
    this.input = new EditBox(this.minecraft.fontFilterFishy, 4, this.height - 12, this.width - 4, 12, Component.translatable("chat.editBox")) {
        protected MutableComponent createNarrationMessage() {
          return super.createNarrationMessage().append(ChatScreen.this.commandSuggestions.getNarrationMessage());
        }
      };
    this.input.setMaxLength(256);
    this.input.setBordered(false);
    this.input.setValue(this.initial);
    this.input.setResponder(this::onEdited);
    this.input.addFormatter(this::formatChat);
    this.input.setCanLoseFocus(false);
    addRenderableWidget(this.input);
    this.commandSuggestions = new CommandSuggestions(this.minecraft, this, this.input, this.font, false, false, 1, 10, true, -805306368);
    this.commandSuggestions.setAllowHiding(false);
    this.commandSuggestions.setAllowSuggestions(false);
    ChatAbilities chatAbilities = this.minecraft.player.chatAbilities();
    this.displayMode = chatAbilities.hasAnyRestrictions() ? ChatComponent.DisplayMode.FOREGROUND_RESTRICTED : ChatComponent.DisplayMode.FOREGROUND;
    this.commandSuggestions.setRestrictions(chatAbilities.canSendMessages(), chatAbilities.canSendCommands());
    this.commandSuggestions.updateCommandInfo();
  }
  
  @FunctionalInterface
  public static interface ChatConstructor<T extends ChatScreen> {
    T create(String param1String, boolean param1Boolean);
  }
  
  protected void setInitialFocus() {
    setInitialFocus(this.input);
  }
  
  public void resize(int width, int height) {
    this.initial = this.input.getValue();
    init(width, height);
  }
  
  public void onClose() {
    this.exitReason = ExitReason.INTENTIONAL;
    super.onClose();
  }
  
  public void removed() {
    this.minecraft.gui.hud.getChat().resetChatScroll();
    this.initial = this.input.getValue();
    if (shouldDiscardDraft() || StringUtils.isBlank(this.initial)) {
      this.minecraft.gui.hud.getChat().discardDraft();
    } else if (!this.isDraft) {
      this.minecraft.gui.hud.getChat().saveAsDraft(this.initial);
    } 
  }
  
  protected boolean shouldDiscardDraft() {
    return (this.exitReason != ExitReason.INTERRUPTED && (this.exitReason != ExitReason.INTENTIONAL || !this.minecraft.options.saveChatDrafts().get()));
  }
  
  private void onEdited(String value) {
    this.commandSuggestions.setAllowSuggestions(true);
    this.commandSuggestions.updateCommandInfo();
    this.isDraft = false;
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.commandSuggestions.keyPressed(event))
      return true; 
    if (this.isDraft && event.key() == 259) {
      this.input.setValue("");
      this.isDraft = false;
      return true;
    } 
    if (super.keyPressed(event))
      return true; 
    if (event.isConfirmation()) {
      if (!this.commandSuggestions.hasAllowedInput())
        return true; 
      handleChatInput(this.input.getValue(), true);
      if (this.closeOnSubmit) {
        this.exitReason = ExitReason.DONE;
        this.minecraft.gui.setScreen(null);
      } else {
        this.input.setValue("");
        this.minecraft.gui.hud.getChat().resetChatScroll();
      } 
      return true;
    } 
    switch (event.key()) {
      case 265:
        moveInHistory(-1);
        break;
      case 264:
        moveInHistory(1);
        break;
      case 266:
        this.minecraft.gui.hud.getChat().scrollChat(this.minecraft.gui.hud.getChat().getLinesPerPage() - 1);
        break;
      case 267:
        this.minecraft.gui.hud.getChat().scrollChat(-this.minecraft.gui.hud.getChat().getLinesPerPage() + 1);
        break;
      default:
        return false;
    } 
    return true;
  }
  
  public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
    scrollY = Mth.clamp(scrollY, -1.0D, 1.0D);
    if (this.commandSuggestions.mouseScrolled(scrollY))
      return true; 
    if (!this.minecraft.hasShiftDown())
      scrollY *= 7.0D; 
    this.minecraft.gui.hud.getChat().scrollChat((int)scrollY);
    return true;
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (this.commandSuggestions.mouseClicked(event))
      return true; 
    if (event.button() == 0) {
      int screenHeight = this.minecraft.getWindow().getGuiScaledHeight();
      ActiveTextCollector.ClickableStyleFinder finder = new ActiveTextCollector.ClickableStyleFinder(getFont(), (int)event.x(), (int)event.y())
        .includeInsertions(insertionClickMode());
      this.minecraft.gui.hud.getChat().captureClickableText(finder, screenHeight, this.minecraft.gui.hud.getGuiTicks(), this.displayMode);
      Style clicked = finder.result();
      if (clicked != null && handleComponentClicked(clicked, insertionClickMode())) {
        this.initial = this.input.getValue();
        return true;
      } 
    } 
    return super.mouseClicked(event, doubleClick);
  }
  
  private boolean insertionClickMode() {
    return this.minecraft.hasShiftDown();
  }
  
  private boolean handleComponentClicked(Style clicked, boolean allowInsertions) {
    assert false : "Decompilation failed at line #211 -> offsets [0]";
    assert false : "Decompilation failed at line #212 -> offsets [5]";
    assert false : "Decompilation failed at line #213 -> offsets [9]";
    assert false : "Decompilation failed at line #214 -> offsets [16]";
    assert false : "Decompilation failed at line #216 -> offsets [28]";
    assert false : "Decompilation failed at line #217 -> offsets [32]";
    assert false : "Decompilation failed at line #219 -> offsets [80]";
    assert false : "Decompilation failed at line #220 -> offsets [107]";
    assert false : "Decompilation failed at line #221 -> offsets [119]";
    assert false : "Decompilation failed at line #222 -> offsets [129]";
    assert false : "Decompilation failed at line #224 -> offsets [134]";
    assert false : "Decompilation failed at line #226 -> offsets [137]";
    assert false : "Decompilation failed at line #227 -> offsets [164]";
    assert false : "Decompilation failed at line #228 -> offsets [192]";
    assert false : "Decompilation failed at line #229 -> offsets [195]";
    assert false : "Decompilation failed at line #231 -> offsets [207]";
    assert false : "Decompilation failed at line #233 -> offsets [209]";
  }
  
  public void insertText(String text, boolean replace) {
    if (replace) {
      this.input.setValue(text);
    } else {
      this.input.insertText(text);
    } 
  }
  
  public void moveInHistory(int dir) {
    int newPos = this.historyPos + dir;
    int max = this.minecraft.gui.hud.getChat().getRecentChat().size();
    newPos = Mth.clamp(newPos, 0, max);
    if (newPos == this.historyPos)
      return; 
    if (newPos == max) {
      this.historyPos = max;
      this.input.setValue(this.historyBuffer);
      return;
    } 
    if (this.historyPos == max)
      this.historyBuffer = this.input.getValue(); 
    this.input.setValue(this.minecraft.gui.hud.getChat().getRecentChat().get(newPos));
    this.commandSuggestions.setAllowSuggestions(false);
    this.historyPos = newPos;
  }
  
  private FormattedCharSequence formatChat(String text, int offset) {
    if (this.isDraft)
      return FormattedCharSequence.forward(text, Style.EMPTY.withColor(ChatFormatting.GRAY).withItalic(Boolean.valueOf(true))); 
    return null;
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    graphics.fill(2, this.height - 14, this.width - 2, this.height - 2, this.minecraft.options.getBackgroundColor(Integer.MIN_VALUE));
    this.minecraft.gui.hud.getChat().extractRenderState(graphics, this.font, this.minecraft.gui.hud.getGuiTicks(), mouseX, mouseY, this.displayMode, insertionClickMode());
    super.extractRenderState(graphics, mouseX, mouseY, a);
    this.commandSuggestions.extractRenderState(graphics, mouseX, mouseY);
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {}
  
  public boolean isPauseScreen() {
    return false;
  }
  
  public boolean isAllowedInPortal() {
    return true;
  }
  
  protected void updateNarrationState(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, getTitle());
    if (this.displayMode.showRestrictedPrompt) {
      output.add(NarratedElementType.USAGE, CommonComponents.joinForNarration(USAGE_TEXT, RESTRICTED_NARRATION_TEXT));
    } else {
      output.add(NarratedElementType.USAGE, USAGE_TEXT);
    } 
    String value = this.input.getValue();
    if (!value.isEmpty())
      output.nest().add(NarratedElementType.TITLE, Component.translatable("chat_screen.message", new Object[] { value })); 
  }
  
  public void handleChatInput(String msg, boolean addToRecent) {
    msg = normalizeChatMessage(msg);
    if (msg.isEmpty())
      return; 
    if (addToRecent)
      this.minecraft.gui.hud.getChat().addRecentChat(msg); 
    if (msg.startsWith("/")) {
      this.minecraft.player.connection.sendCommand(msg.substring(1));
    } else {
      this.minecraft.player.connection.sendChat(msg);
    } 
  }
  
  public String normalizeChatMessage(String message) {
    return StringUtil.trimChatMessage(StringUtils.normalizeSpace(message.trim()));
  }
  
  protected enum ExitReason {
    INTENTIONAL, INTERRUPTED, DONE;
  }
}
