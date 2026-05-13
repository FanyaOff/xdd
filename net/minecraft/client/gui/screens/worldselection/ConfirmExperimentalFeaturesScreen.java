package net.minecraft.client.gui.screens.worldselection;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.Collection;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.Style;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.world.flag.FeatureFlags;

public class ConfirmExperimentalFeaturesScreen extends Screen {
  private static final Component TITLE = Component.translatable("selectWorld.experimental.title");
  
  private static final Component MESSAGE = Component.translatable("selectWorld.experimental.message");
  
  private static final Component DETAILS_BUTTON = Component.translatable("selectWorld.experimental.details");
  
  private static final int COLUMN_SPACING = 10;
  
  private static final int DETAILS_BUTTON_WIDTH = 100;
  
  private final BooleanConsumer callback;
  
  private final Collection<Pack> enabledPacks;
  
  private final GridLayout layout = new GridLayout().columnSpacing(10).rowSpacing(20);
  
  public ConfirmExperimentalFeaturesScreen(Collection<Pack> enabledPacks, BooleanConsumer callback) {
    super(TITLE);
    this.enabledPacks = enabledPacks;
    this.callback = callback;
  }
  
  public Component getNarrationMessage() {
    return CommonComponents.joinForNarration(super.getNarrationMessage(), MESSAGE);
  }
  
  protected void init() {
    super.init();
    GridLayout.RowHelper helper = this.layout.createRowHelper(2);
    LayoutSettings centered = helper.newCellSettings().alignHorizontallyCenter();
    helper.addChild(new StringWidget(this.title, this.font), 2, centered);
    MultiLineTextWidget messageLabel = helper.<MultiLineTextWidget>addChild(new MultiLineTextWidget(MESSAGE, this.font).setCentered(true), 2, centered);
    messageLabel.setMaxWidth(310);
    helper.addChild(Button.builder(DETAILS_BUTTON, paramButton -> this.minecraft.gui.setScreen(new DetailsScreen())).width(100).build(), 2, centered);
    helper.addChild(Button.builder(CommonComponents.GUI_PROCEED, button -> this.callback.accept(true)).build());
    helper.addChild(Button.builder(CommonComponents.GUI_BACK, button -> this.callback.accept(false)).build());
    ConfirmExperimentalFeaturesScreen confirmExperimentalFeaturesScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    this.layout.arrangeElements();
    repositionElements();
  }
  
  protected void repositionElements() {
    FrameLayout.alignInRectangle(this.layout, 0, 0, this.width, this.height, 0.5F, 0.5F);
  }
  
  public void onClose() {
    this.callback.accept(false);
  }
  
  private class DetailsScreen extends Screen {
    private static final Component TITLE = Component.translatable("selectWorld.experimental.details.title");
    
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    
    private PackList list;
    
    private DetailsScreen() {
      super(TITLE);
    }
    
    protected void init() {
      this.layout.addTitleHeader(TITLE, this.font);
      this.list = this.layout.<PackList>addToContents(new PackList(this, this.minecraft, ConfirmExperimentalFeaturesScreen.this.enabledPacks));
      this.layout.addToFooter(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).build());
      DetailsScreen detailsScreen = this;
      this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
      repositionElements();
    }
    
    protected void repositionElements() {
      if (this.list != null)
        this.list.updateSize(this.width, this.layout); 
      this.layout.arrangeElements();
    }
    
    public void onClose() {
      this.minecraft.gui.setScreen(ConfirmExperimentalFeaturesScreen.this);
    }
    
    private class PackList extends ObjectSelectionList<PackListEntry> {
      public PackList(ConfirmExperimentalFeaturesScreen.DetailsScreen this$0, Minecraft minecraft, Collection<Pack> selectedPacks) {
        super(minecraft, this$0.width, this$0.layout.getContentHeight(), this$0.layout.getHeaderHeight(), (9 + 2) * 3);
        for (Pack pack : selectedPacks) {
          String nonVanillaFeatures = FeatureFlags.printMissingFlags(FeatureFlags.VANILLA_SET, pack.getRequestedFeatures());
          if (!nonVanillaFeatures.isEmpty()) {
            Component title = ComponentUtils.mergeStyles(pack.getTitle(), Style.EMPTY.withBold(Boolean.valueOf(true)));
            Component message = Component.translatable("selectWorld.experimental.details.entry", new Object[] { nonVanillaFeatures });
            addEntry(new ConfirmExperimentalFeaturesScreen.DetailsScreen.PackListEntry(title, message, MultiLineLabel.create(this$0.font, message, getRowWidth())));
          } 
        } 
      }
      
      public int getRowWidth() {
        return this.width * 3 / 4;
      }
    }
    
    private class PackListEntry extends ObjectSelectionList.Entry<PackListEntry> {
      private final Component packId;
      
      private final Component message;
      
      private final MultiLineLabel splitMessage;
      
      private PackListEntry(Component packId, Component message, MultiLineLabel splitMessage) {
        this.packId = packId;
        this.message = message;
        this.splitMessage = splitMessage;
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        ActiveTextCollector textRenderer = graphics.textRenderer();
        graphics.text(DetailsScreen.this.minecraft.font, this.packId, getContentX(), getContentY(), -1);
        Objects.requireNonNull(DetailsScreen.this.font);
        this.splitMessage.visitLines(TextAlignment.LEFT, getContentX(), getContentY() + 12, 9, textRenderer);
      }
      
      public Component getNarration() {
        return Component.translatable("narrator.select", new Object[] { CommonComponents.joinForNarration(this.packId, this.message) });
      }
    }
  }
}
