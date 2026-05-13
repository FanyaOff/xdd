package net.minecraft.client.gui.screens.options;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class LanguageSelectScreen extends OptionsSubScreen {
  private static final Component WARNING_LABEL = Component.translatable("options.languageAccuracyWarning").withColor(-4539718);
  
  private static final int FOOTER_HEIGHT = 53;
  
  private static final Component SEARCH_HINT = Component.translatable("gui.language.search").withStyle(EditBox.SEARCH_HINT_STYLE);
  
  private static final int SEARCH_BOX_HEIGHT = 15;
  
  private final LanguageManager languageManager;
  
  private LanguageSelectionList languageSelectionList;
  
  private EditBox search;
  
  public LanguageSelectScreen(Screen lastScreen, Options options, LanguageManager languageManager) {
    super(lastScreen, options, Component.translatable("options.language.title"));
    this.languageManager = languageManager;
    this.layout.setFooterHeight(53);
  }
  
  protected void addTitle() {
    LinearLayout header = this.layout.<LinearLayout>addToHeader(LinearLayout.vertical().spacing(4));
    header.defaultCellSetting().alignHorizontallyCenter();
    header.addChild(new StringWidget(this.title, this.font));
    this.search = header.<EditBox>addChild(new EditBox(this.font, 0, 0, 200, 15, Component.empty()));
    this.search.setHint(SEARCH_HINT);
    this.search.setResponder(string -> {
          if (this.languageSelectionList != null)
            this.languageSelectionList.filterEntries(string); 
        });
    Objects.requireNonNull(this.font);
    this.layout.setHeaderHeight((int)(12.0D + 9.0D + 15.0D));
  }
  
  protected void setInitialFocus() {
    if (this.search != null) {
      setInitialFocus(this.search);
    } else {
      super.setInitialFocus();
    } 
  }
  
  protected void addContents() {
    this.languageSelectionList = this.layout.<LanguageSelectionList>addToContents(new LanguageSelectionList(this.minecraft));
  }
  
  protected void addOptions() {}
  
  protected void addFooter() {
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.vertical()).spacing(8);
    footer.defaultCellSetting().alignHorizontallyCenter();
    footer.addChild(new StringWidget(WARNING_LABEL, this.font));
    LinearLayout bottomButtons = footer.<LinearLayout>addChild(LinearLayout.horizontal().spacing(8));
    bottomButtons.addChild(Button.builder(Component.translatable("options.font"), paramButton -> this.minecraft.gui.setScreen(new FontOptionsScreen(this, this.options))).build());
    bottomButtons.addChild(Button.builder(CommonComponents.GUI_DONE, button -> onDone()).build());
  }
  
  protected void repositionElements() {
    super.repositionElements();
    if (this.languageSelectionList != null)
      this.languageSelectionList.updateSize(this.width, this.layout); 
  }
  
  private void onDone() {
    if (this.languageSelectionList != null && this.languageSelectionList.getSelected() != null) {
      LanguageSelectionList.Entry selectedEntry = this.languageSelectionList.getSelected();
      if (!selectedEntry.code.equals(this.languageManager.getSelected())) {
        this.languageManager.setSelected(selectedEntry.code);
        this.options.languageCode = selectedEntry.code;
        this.minecraft.reloadResourcePacks();
      } 
    } 
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  protected boolean panoramaShouldSpin() {
    return !(this.lastScreen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen);
  }
  
  private class LanguageSelectionList extends ObjectSelectionList<LanguageSelectionList.Entry> {
    public LanguageSelectionList(Minecraft minecraft) {
      super(minecraft, LanguageSelectScreen.this.width, LanguageSelectScreen.this.height - 33 - 53, 33, 18);
      String selectedLanguage = LanguageSelectScreen.this.languageManager.getSelected();
      LanguageSelectScreen.this.languageManager.getLanguages().forEach((code, info) -> {
            Entry entry = new Entry(code, info);
            addEntry(entry);
            if (selectedLanguage.equals(code))
              setSelected(entry); 
          });
      if (getSelected() != null)
        centerScrollOn(getSelected()); 
    }
    
    private void filterEntries(String filter) {
      SortedMap<String, LanguageInfo> languages = LanguageSelectScreen.this.languageManager.getLanguages();
      List<Entry> filteredEntries = languages.entrySet().stream()
        .filter(entry -> 
          (filter.isEmpty() || ((LanguageInfo)
          entry.getValue()).name().toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)) || ((LanguageInfo)
          entry.getValue()).region().toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))))
        .map(entry -> new Entry((String)entry.getKey(), (LanguageInfo)entry.getValue()))
        .toList();
      replaceEntries(filteredEntries);
      refreshScrollAmount();
    }
    
    public int getRowWidth() {
      return super.getRowWidth() + 50;
    }
    
    public class Entry extends ObjectSelectionList.Entry<Entry> {
      private final String code;
      
      private final Component language;
      
      public Entry(String code, LanguageInfo language) {
        this.code = code;
        this.language = language.toComponent();
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        Objects.requireNonNull(LanguageSelectScreen.this.font);
        graphics.centeredText(LanguageSelectScreen.this.font, this.language, LanguageSelectionList.this.width / 2, getContentYMiddle() - 9 / 2, -1);
      }
      
      public boolean keyPressed(KeyEvent event) {
        if (event.isSelection()) {
          select();
          LanguageSelectScreen.this.onDone();
          return true;
        } 
        return super.keyPressed(event);
      }
      
      public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        select();
        if (doubleClick)
          LanguageSelectScreen.this.onDone(); 
        return super.mouseClicked(event, doubleClick);
      }
      
      private void select() {
        LanguageSelectionList.this.setSelected(this);
      }
      
      public Component getNarration() {
        return Component.translatable("narrator.select", this.language);
      }
    }
  }
}
