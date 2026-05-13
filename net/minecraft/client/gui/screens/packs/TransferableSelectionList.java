package net.minecraft.client.gui.screens.packs;

import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.SelectableEntry;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackCompatibility;

public class TransferableSelectionList extends ObjectSelectionList<TransferableSelectionList.Entry> {
  private static final Identifier SELECT_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("transferable_list/select_highlighted");
  
  private static final Identifier SELECT_SPRITE = Identifier.withDefaultNamespace("transferable_list/select");
  
  private static final Identifier UNSELECT_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("transferable_list/unselect_highlighted");
  
  private static final Identifier UNSELECT_SPRITE = Identifier.withDefaultNamespace("transferable_list/unselect");
  
  private static final Identifier MOVE_UP_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("transferable_list/move_up_highlighted");
  
  private static final Identifier MOVE_UP_SPRITE = Identifier.withDefaultNamespace("transferable_list/move_up");
  
  private static final Identifier MOVE_DOWN_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("transferable_list/move_down_highlighted");
  
  private static final Identifier MOVE_DOWN_SPRITE = Identifier.withDefaultNamespace("transferable_list/move_down");
  
  private static final Component INCOMPATIBLE_TITLE = Component.translatable("pack.incompatible");
  
  private static final Component INCOMPATIBLE_CONFIRM_TITLE = Component.translatable("pack.incompatible.confirm.title");
  
  private static final int ENTRY_PADDING = 2;
  
  private final Component title;
  
  private final PackSelectionScreen screen;
  
  public TransferableSelectionList(Minecraft minecraft, PackSelectionScreen screen, int width, int height, Component title) {
    super(minecraft, width, height, 33, 36);
    this.screen = screen;
    this.title = title;
    this.centerListVertically = false;
  }
  
  public int getRowWidth() {
    return this.width - 4;
  }
  
  protected int scrollBarX() {
    return getRight() - scrollbarWidth();
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (getSelected() != null)
      return getSelected().keyPressed(event); 
    return super.keyPressed(event);
  }
  
  public void updateList(Stream<PackSelectionModel.Entry> entries, PackSelectionModel.EntryBase transferredEntry) {
    clearEntries();
    Component header = Component.empty().append(this.title).withStyle(new ChatFormatting[] { ChatFormatting.UNDERLINE, ChatFormatting.BOLD });
    Objects.requireNonNull(this.minecraft.font);
    addEntry(new HeaderEntry(this, this.minecraft.font, header), (int)(9.0F * 1.5F));
    setSelected(null);
    entries.forEach(e -> {
          PackEntry entry = new PackEntry(this.minecraft, this, e);
          addEntry(entry);
          if (transferredEntry != null && transferredEntry.getId().equals(e.getId())) {
            this.screen.setFocused(this);
            setFocused(entry);
          } 
        });
    refreshScrollAmount();
  }
  
  public abstract class Entry extends ObjectSelectionList.Entry<Entry> {
    public int getWidth() {
      return super.getWidth() - (TransferableSelectionList.this.scrollable() ? TransferableSelectionList.this.scrollbarWidth() : 0);
    }
    
    public abstract String getPackId();
  }
  
  public class PackEntry extends Entry implements SelectableEntry {
    private static final int MAX_DESCRIPTION_WIDTH_PIXELS = 157;
    
    public static final int ICON_SIZE = 32;
    
    private final TransferableSelectionList parent;
    
    protected final Minecraft minecraft;
    
    private final PackSelectionModel.Entry pack;
    
    private final StringWidget nameWidget;
    
    private final MultiLineTextWidget descriptionWidget;
    
    public PackEntry(Minecraft minecraft, TransferableSelectionList parent, PackSelectionModel.Entry pack) {
      this.minecraft = minecraft;
      this.pack = pack;
      this.parent = parent;
      this.nameWidget = new StringWidget(pack.getTitle(), minecraft.font);
      this.descriptionWidget = new MultiLineTextWidget(ComponentUtils.mergeStyles(pack.getExtendedDescription(), Style.EMPTY.withColor(-8355712)), minecraft.font);
      this.descriptionWidget.setMaxRows(2);
    }
    
    public Component getNarration() {
      return Component.translatable("narrator.select", new Object[] { this.pack.getTitle() });
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      PackCompatibility compatibility = this.pack.getCompatibility();
      if (!compatibility.isCompatible()) {
        int x0 = getContentX() - 1;
        int y0 = getContentY() - 1;
        int x1 = getContentRight() + 1;
        int y1 = getContentBottom() + 1;
        graphics.fill(x0, y0, x1, y1, -8978432);
      } 
      graphics.blit(RenderPipelines.GUI_TEXTURED, this.pack.getIconTexture(), getContentX(), getContentY(), 0.0F, 0.0F, 32, 32, 32, 32);
      if (!this.nameWidget.getMessage().equals(this.pack.getTitle()))
        this.nameWidget.setMessage(this.pack.getTitle()); 
      if (!this.descriptionWidget.getMessage().getContents().equals(this.pack.getExtendedDescription().getContents()))
        this.descriptionWidget.setMessage(ComponentUtils.mergeStyles(this.pack.getExtendedDescription(), Style.EMPTY.withColor(-8355712))); 
      if (showHoverOverlay() && (hovered || (this.parent.getSelected() == this && this.parent.isFocused()))) {
        graphics.fill(getContentX(), getContentY(), getContentX() + 32, getContentY() + 32, -1601138544);
        int relX = mouseX - getContentX();
        int relY = mouseY - getContentY();
        if (!this.pack.getCompatibility().isCompatible()) {
          this.nameWidget.setMessage(TransferableSelectionList.INCOMPATIBLE_TITLE);
          this.descriptionWidget.setMessage(this.pack.getCompatibility().getDescription());
        } 
        if (this.pack.canSelect()) {
          if (mouseOverIcon(relX, relY, 32)) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.SELECT_HIGHLIGHTED_SPRITE, getContentX(), getContentY(), 32, 32);
            TransferableSelectionList.this.handleCursor(graphics);
          } else {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.SELECT_SPRITE, getContentX(), getContentY(), 32, 32);
          } 
        } else {
          if (this.pack.canUnselect())
            if (mouseOverLeftHalf(relX, relY, 32)) {
              graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.UNSELECT_HIGHLIGHTED_SPRITE, getContentX(), getContentY(), 32, 32);
              TransferableSelectionList.this.handleCursor(graphics);
            } else {
              graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.UNSELECT_SPRITE, getContentX(), getContentY(), 32, 32);
            }  
          if (this.pack.canMoveUp())
            if (mouseOverTopRightQuarter(relX, relY, 32)) {
              graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.MOVE_UP_HIGHLIGHTED_SPRITE, getContentX(), getContentY(), 32, 32);
              TransferableSelectionList.this.handleCursor(graphics);
            } else {
              graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.MOVE_UP_SPRITE, getContentX(), getContentY(), 32, 32);
            }  
          if (this.pack.canMoveDown())
            if (mouseOverBottomRightQuarter(relX, relY, 32)) {
              graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.MOVE_DOWN_HIGHLIGHTED_SPRITE, getContentX(), getContentY(), 32, 32);
              TransferableSelectionList.this.handleCursor(graphics);
            } else {
              graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TransferableSelectionList.MOVE_DOWN_SPRITE, getContentX(), getContentY(), 32, 32);
            }  
        } 
      } 
      this.nameWidget.setMaxWidth(157 - (TransferableSelectionList.this.scrollable() ? 6 : 0));
      this.nameWidget.setPosition(getContentX() + 32 + 2, getContentY() + 1);
      this.nameWidget.extractRenderState(graphics, mouseX, mouseY, a);
      this.descriptionWidget.setMaxWidth(157 - (TransferableSelectionList.this.scrollable() ? 6 : 0));
      this.descriptionWidget.setPosition(getContentX() + 32 + 2, getContentY() + 12);
      this.descriptionWidget.extractRenderState(graphics, mouseX, mouseY, a);
    }
    
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (showHoverOverlay()) {
        int relX = (int)event.x() - getContentX();
        int relY = (int)event.y() - getContentY();
        if (this.pack.canSelect() && mouseOverIcon(relX, relY, 32)) {
          handlePackSelection();
          return true;
        } 
        if (this.pack.canUnselect() && mouseOverLeftHalf(relX, relY, 32)) {
          this.pack.unselect();
          return true;
        } 
        if (this.pack.canMoveUp() && mouseOverTopRightQuarter(relX, relY, 32)) {
          this.pack.moveUp();
          return true;
        } 
        if (this.pack.canMoveDown() && mouseOverBottomRightQuarter(relX, relY, 32)) {
          this.pack.moveDown();
          return true;
        } 
      } 
      return super.mouseClicked(event, doubleClick);
    }
    
    public boolean keyPressed(KeyEvent event) {
      if (event.isConfirmation()) {
        keyboardSelection();
        return true;
      } 
      if (event.hasShiftDown()) {
        if (event.isUp()) {
          keyboardMoveUp();
          return true;
        } 
        if (event.isDown()) {
          keyboardMoveDown();
          return true;
        } 
      } 
      return super.keyPressed(event);
    }
    
    private boolean showHoverOverlay() {
      return (!this.pack.isFixedPosition() || !this.pack.isRequired());
    }
    
    public void keyboardSelection() {
      if (this.pack.canSelect()) {
        handlePackSelection();
      } else if (this.pack.canUnselect()) {
        this.pack.unselect();
      } 
    }
    
    private void keyboardMoveUp() {
      if (this.pack.canMoveUp())
        this.pack.moveUp(); 
    }
    
    private void keyboardMoveDown() {
      if (this.pack.canMoveDown())
        this.pack.moveDown(); 
    }
    
    private void handlePackSelection() {
      if (this.pack.getCompatibility().isCompatible()) {
        this.pack.select();
      } else {
        Component reason = this.pack.getCompatibility().getConfirmation();
        this.minecraft.gui.setScreen(new ConfirmScreen(result -> {
                this.minecraft.gui.setScreen(this.parent.screen);
                if (result)
                  this.pack.select(); 
              }, TransferableSelectionList.INCOMPATIBLE_CONFIRM_TITLE, reason));
      } 
    }
    
    public String getPackId() {
      return this.pack.getId();
    }
    
    public boolean shouldTakeFocusAfterInteraction() {
      return TransferableSelectionList.this.children().stream().anyMatch(entry -> entry.getPackId().equals(getPackId()));
    }
  }
  
  public class HeaderEntry extends Entry {
    private final Font font;
    
    private final Component text;
    
    public HeaderEntry(TransferableSelectionList this$0, Font font, Component text) {
      super(this$0);
      this.font = font;
      this.text = text;
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      Objects.requireNonNull(this.font);
      graphics.centeredText(this.font, this.text, getX() + getWidth() / 2, getContentYMiddle() - 9 / 2, -1);
    }
    
    public Component getNarration() {
      return this.text;
    }
    
    public String getPackId() {
      return "";
    }
  }
}
