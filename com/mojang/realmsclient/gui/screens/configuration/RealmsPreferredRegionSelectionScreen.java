package com.mojang.realmsclient.gui.screens.configuration;

import com.mojang.realmsclient.dto.RealmsRegion;
import com.mojang.realmsclient.dto.RegionSelectionPreference;
import com.mojang.realmsclient.dto.ServiceQuality;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class RealmsPreferredRegionSelectionScreen extends Screen {
  private static final Component REGION_SELECTION_LABEL = Component.translatable("mco.configure.world.region_preference.title");
  
  private static final int SPACING = 8;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final Screen parent;
  
  private final BiConsumer<RegionSelectionPreference, RealmsRegion> applySettings;
  
  private final Map<RealmsRegion, ServiceQuality> regionServiceQuality;
  
  private RegionSelectionList list;
  
  private RealmsSettingsTab.RegionSelection selection;
  
  private Button doneButton;
  
  public RealmsPreferredRegionSelectionScreen(Screen parent, BiConsumer<RegionSelectionPreference, RealmsRegion> applySettings, Map<RealmsRegion, ServiceQuality> regionServiceQuality, RealmsSettingsTab.RegionSelection currentSelection) {
    super(REGION_SELECTION_LABEL);
    this.parent = parent;
    this.applySettings = applySettings;
    this.regionServiceQuality = regionServiceQuality;
    this.selection = currentSelection;
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.parent);
  }
  
  protected void init() {
    LinearLayout header = this.layout.<LinearLayout>addToHeader(LinearLayout.vertical().spacing(8));
    header.defaultCellSetting().alignHorizontallyCenter();
    header.addChild(new StringWidget(getTitle(), this.font));
    this.list = this.layout.<RegionSelectionList>addToContents(new RegionSelectionList());
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    this.doneButton = footer.<Button>addChild(Button.builder(CommonComponents.GUI_DONE, button -> onDone()).build());
    footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).build());
    this.list.setSelected(this.list.children().stream().filter(e -> Objects.equals(e.regionSelection, this.selection)).findFirst().orElse(null));
    RealmsPreferredRegionSelectionScreen realmsPreferredRegionSelectionScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    if (this.list != null)
      this.list.updateSize(this.width, this.layout); 
  }
  
  private void onDone() {
    if (this.selection.region() != null)
      this.applySettings.accept(this.selection.preference(), this.selection.region()); 
    onClose();
  }
  
  private void updateButtonValidity() {
    if (this.doneButton != null && this.list != null)
      this.doneButton.active = (this.list.getSelected() != null); 
  }
  
  private class RegionSelectionList extends ObjectSelectionList<RegionSelectionList.Entry> {
    private RegionSelectionList() {
      super(RealmsPreferredRegionSelectionScreen.this.minecraft, RealmsPreferredRegionSelectionScreen.this.width, RealmsPreferredRegionSelectionScreen.this.height - 77, 40, 16);
      addEntry(new Entry(RegionSelectionPreference.AUTOMATIC_PLAYER, null));
      addEntry(new Entry(RegionSelectionPreference.AUTOMATIC_OWNER, null));
      RegionSelectionList regionSelectionList = this;
      RealmsPreferredRegionSelectionScreen.this.regionServiceQuality.keySet().stream().map(region -> new Entry(RegionSelectionPreference.MANUAL, region)).forEach(x$0 -> rec$.addEntry(x$0));
    }
    
    public void setSelected(Entry selected) {
      super.setSelected(selected);
      if (selected != null)
        RealmsPreferredRegionSelectionScreen.this.selection = selected.regionSelection; 
      RealmsPreferredRegionSelectionScreen.this.updateButtonValidity();
    }
    
    private class Entry extends ObjectSelectionList.Entry<Entry> {
      private final RealmsSettingsTab.RegionSelection regionSelection;
      
      private final Component name;
      
      public Entry(RegionSelectionPreference preference, RealmsRegion region) {
        this(new RealmsSettingsTab.RegionSelection(preference, region));
      }
      
      public Entry(RealmsSettingsTab.RegionSelection regionSelection) {
        this.regionSelection = regionSelection;
        if (regionSelection.preference() == RegionSelectionPreference.MANUAL) {
          if (regionSelection.region() != null) {
            this.name = Component.translatable((regionSelection.region()).translationKey);
          } else {
            this.name = Component.empty();
          } 
        } else {
          this.name = Component.translatable((regionSelection.preference()).translationKey);
        } 
      }
      
      public Component getNarration() {
        return Component.translatable("narrator.select", this.name);
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        graphics.text(RealmsPreferredRegionSelectionScreen.this.font, this.name, getContentX() + 5, getContentY() + 2, -1);
        if (this.regionSelection.region() != null && RealmsPreferredRegionSelectionScreen.this.regionServiceQuality.containsKey(this.regionSelection.region())) {
          ServiceQuality serviceQuality = RealmsPreferredRegionSelectionScreen.this.regionServiceQuality.getOrDefault(this.regionSelection.region(), ServiceQuality.UNKNOWN);
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, serviceQuality.getIcon(), getContentRight() - 18, getContentY() + 2, 10, 8);
        } 
      }
      
      public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        RegionSelectionList.this.setSelected(this);
        if (doubleClick) {
          RegionSelectionList.this.playDownSound(RegionSelectionList.this.minecraft.getSoundManager());
          RealmsPreferredRegionSelectionScreen.this.onDone();
          return true;
        } 
        return super.mouseClicked(event, doubleClick);
      }
      
      public boolean keyPressed(KeyEvent event) {
        if (event.isSelection()) {
          RegionSelectionList.this.playDownSound(RegionSelectionList.this.minecraft.getSoundManager());
          RealmsPreferredRegionSelectionScreen.this.onDone();
          return true;
        } 
        return super.keyPressed(event);
      }
    }
  }
}
