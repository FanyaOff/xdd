package net.minecraft.client.gui.screens.reporting;

import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.Optionull;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.report.ReportReason;
import net.minecraft.client.multiplayer.chat.report.ReportType;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonLinks;

public class ReportReasonSelectionScreen extends Screen {
  private static final Component REASON_TITLE = Component.translatable("gui.abuseReport.reason.title");
  
  private static final Component REASON_DESCRIPTION = Component.translatable("gui.abuseReport.reason.description");
  
  private static final Component READ_INFO_LABEL = Component.translatable("gui.abuseReport.read_info");
  
  private static final int DESCRIPTION_BOX_WIDTH = 320;
  
  private static final int DESCRIPTION_BOX_HEIGHT = 62;
  
  private static final int PADDING = 4;
  
  private final Screen lastScreen;
  
  private ReasonSelectionList reasonSelectionList;
  
  private ReportReason currentlySelectedReason;
  
  private final Consumer<ReportReason> onSelectedReason;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final ReportType reportType;
  
  public ReportReasonSelectionScreen(Screen lastScreen, ReportReason selectedReason, ReportType reportType, Consumer<ReportReason> onSelectedReason) {
    super(REASON_TITLE);
    this.lastScreen = lastScreen;
    this.currentlySelectedReason = selectedReason;
    this.onSelectedReason = onSelectedReason;
    this.reportType = reportType;
  }
  
  protected void init() {
    this.layout.addTitleHeader(REASON_TITLE, this.font);
    LinearLayout content = this.layout.<LinearLayout>addToContents(LinearLayout.vertical().spacing(4));
    this.reasonSelectionList = content.<ReasonSelectionList>addChild(new ReasonSelectionList(this.minecraft));
    Objects.requireNonNull(this.reasonSelectionList);
    ReasonSelectionList.Entry selectedEntry = Optionull.<ReportReason, ReasonSelectionList.Entry>map(this.currentlySelectedReason, this.reasonSelectionList::findEntry);
    this.reasonSelectionList.setSelected(selectedEntry);
    content.addChild(SpacerElement.height(descriptionHeight()));
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    footer.addChild(Button.builder(READ_INFO_LABEL, ConfirmLinkScreen.confirmLink(this, CommonLinks.REPORTING_HELP)).build());
    footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> {
            ReasonSelectionList.Entry selected = this.reasonSelectionList.getSelected();
            if (selected != null)
              this.onSelectedReason.accept(selected.getReason()); 
            this.minecraft.gui.setScreen(this.lastScreen);
          }).build());
    ReportReasonSelectionScreen reportReasonSelectionScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    if (this.reasonSelectionList != null)
      this.reasonSelectionList.updateSizeAndPosition(this.width, listHeight(), this.layout.getHeaderHeight()); 
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    graphics.fill(descriptionLeft(), descriptionTop(), descriptionRight(), descriptionBottom(), -16777216);
    graphics.outline(descriptionLeft(), descriptionTop(), descriptionWidth(), descriptionHeight(), -1);
    graphics.text(this.font, REASON_DESCRIPTION, descriptionLeft() + 4, descriptionTop() + 4, -1);
    ReasonSelectionList.Entry selectedEntry = this.reasonSelectionList.getSelected();
    if (selectedEntry != null) {
      int textLeft = descriptionLeft() + 4 + 16;
      int textRight = descriptionRight() - 4;
      Objects.requireNonNull(this.font);
      int textTop = descriptionTop() + 4 + 9 + 2;
      int textBottom = descriptionBottom() - 4;
      int textWidth = textRight - textLeft;
      int textHeight = textBottom - textTop;
      int contentHeight = this.font.wordWrapHeight(selectedEntry.reason.description(), textWidth);
      graphics.textWithWordWrap(this.font, selectedEntry.reason.description(), textLeft, textTop + (textHeight - contentHeight) / 2, textWidth, -1);
    } 
  }
  
  private int descriptionLeft() {
    return (this.width - 320) / 2;
  }
  
  private int descriptionRight() {
    return (this.width + 320) / 2;
  }
  
  private int descriptionTop() {
    return descriptionBottom() - descriptionHeight();
  }
  
  private int descriptionBottom() {
    return this.height - this.layout.getFooterHeight() - 4;
  }
  
  private int descriptionWidth() {
    return 320;
  }
  
  private int descriptionHeight() {
    return 62;
  }
  
  private int listHeight() {
    return this.layout.getContentHeight() - descriptionHeight() - 8;
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  public class ReasonSelectionList extends ObjectSelectionList<ReasonSelectionList.Entry> {
    public ReasonSelectionList(Minecraft minecraft) {
      super(minecraft, ReportReasonSelectionScreen.this.width, ReportReasonSelectionScreen.this.listHeight(), ReportReasonSelectionScreen.this.layout.getHeaderHeight(), 18);
      for (ReportReason reason : ReportReason.values()) {
        if (!ReportReason.getIncompatibleCategories(ReportReasonSelectionScreen.this.reportType).contains(reason))
          addEntry(new Entry(reason)); 
      } 
    }
    
    public Entry findEntry(ReportReason reason) {
      return children().stream()
        .filter(entry -> (entry.reason == reason))
        .findFirst()
        .orElse(null);
    }
    
    public int getRowWidth() {
      return 320;
    }
    
    public void setSelected(Entry selected) {
      super.setSelected(selected);
      ReportReasonSelectionScreen.this.currentlySelectedReason = (selected != null) ? selected.getReason() : null;
    }
    
    public class Entry extends ObjectSelectionList.Entry<Entry> {
      private final ReportReason reason;
      
      public Entry(ReportReason reason) {
        this.reason = reason;
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        int textX = getContentX() + 1;
        Objects.requireNonNull(ReportReasonSelectionScreen.this.font);
        int textY = getContentY() + (getContentHeight() - 9) / 2 + 1;
        graphics.text(ReportReasonSelectionScreen.this.font, this.reason.title(), textX, textY, -1);
      }
      
      public Component getNarration() {
        return Component.translatable("gui.abuseReport.reason.narration", new Object[] { this.reason.title(), this.reason.description() });
      }
      
      public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        ReasonSelectionList.this.setSelected(this);
        return super.mouseClicked(event, doubleClick);
      }
      
      public ReportReason getReason() {
        return this.reason;
      }
    }
  }
}
