package net.minecraft.client.gui.screens.options.controls;

import com.google.common.collect.ImmutableList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.apache.commons.lang3.ArrayUtils;

public class KeyBindsList extends ContainerObjectSelectionList<KeyBindsList.Entry> {
  private static final int ITEM_HEIGHT = 20;
  
  private final KeyBindsScreen keyBindsScreen;
  
  private int maxNameWidth;
  
  public KeyBindsList(KeyBindsScreen keyBindsScreen, Minecraft minecraft) {
    super(minecraft, keyBindsScreen.width, 
        keyBindsScreen.layout.getContentHeight(), 
        keyBindsScreen.layout.getHeaderHeight(), 20);
    this.keyBindsScreen = keyBindsScreen;
    KeyMapping[] keyMappings = ArrayUtils.<KeyMapping>clone(minecraft.options.keyMappings);
    Arrays.sort(keyMappings);
    KeyMapping.Category previousCategory = null;
    for (KeyMapping key : keyMappings) {
      KeyMapping.Category category = key.getCategory();
      if (category != previousCategory) {
        previousCategory = category;
        addEntry(new CategoryEntry(category));
      } 
      Component name = Component.translatable(key.getName());
      int width = minecraft.font.width(name);
      if (width > this.maxNameWidth)
        this.maxNameWidth = width; 
      addEntry(new KeyEntry(key, name));
    } 
  }
  
  public void resetMappingAndUpdateButtons() {
    KeyMapping.resetMapping();
    refreshEntries();
  }
  
  public void refreshEntries() {
    children().forEach(Entry::refreshEntry);
  }
  
  public static abstract class Entry extends ContainerObjectSelectionList.Entry<Entry> {
    public abstract void refreshEntry();
  }
  
  public class CategoryEntry extends Entry {
    private final FocusableTextWidget categoryName;
    
    public CategoryEntry(KeyMapping.Category category) {
      this.categoryName = FocusableTextWidget.builder(category.label(), KeyBindsList.this.minecraft.font).alwaysShowBorder(false).backgroundFill(FocusableTextWidget.BackgroundFill.ON_FOCUS).build();
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      this.categoryName.setPosition(KeyBindsList.this.width / 2 - this.categoryName.getWidth() / 2, getContentBottom() - this.categoryName.getHeight());
      this.categoryName.extractRenderState(graphics, mouseX, mouseY, a);
    }
    
    public List<? extends GuiEventListener> children() {
      return List.of(this.categoryName);
    }
    
    public List<? extends NarratableEntry> narratables() {
      return List.of(this.categoryName);
    }
    
    public void refreshEntry() {}
  }
  
  public class KeyEntry extends Entry {
    private static final Component RESET_BUTTON_TITLE = Component.translatable("controls.reset");
    
    private static final int PADDING = 10;
    
    private final KeyMapping key;
    
    private final Component name;
    
    private final Button changeButton;
    
    private final Button resetButton;
    
    private boolean hasCollision = false;
    
    private KeyEntry(KeyMapping key, Component name) {
      this.key = key;
      this.name = name;
      this







        
        .changeButton = Button.builder(name, button -> {
            KeyBindsList.this.keyBindsScreen.selectedKey = key;
            KeyBindsList.this.resetMappingAndUpdateButtons();
          }).bounds(0, 0, 75, 20).createNarration(defaultNarrationSupplier -> {
            if (key.isUnbound())
              return Component.translatable("narrator.controls.unbound", new Object[] { name }); 
            return Component.translatable("narrator.controls.bound", new Object[] { name, defaultNarrationSupplier.get() });
          }).build();
      this

        
        .resetButton = Button.builder(RESET_BUTTON_TITLE, button -> {
            key.setKey(key.getDefaultKey());
            KeyBindsList.this.resetMappingAndUpdateButtons();
          }).bounds(0, 0, 50, 20).createNarration(defaultNarrationSupplier -> Component.translatable("narrator.controls.reset", new Object[] { name })).build();
      refreshEntry();
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      int resetButtonX = KeyBindsList.this.scrollBarX() - this.resetButton.getWidth() - 10;
      int buttonY = getContentY() - 2;
      this.resetButton.setPosition(resetButtonX, buttonY);
      this.resetButton.extractRenderState(graphics, mouseX, mouseY, a);
      int changeButtonX = resetButtonX - 5 - this.changeButton.getWidth();
      this.changeButton.setPosition(changeButtonX, buttonY);
      this.changeButton.extractRenderState(graphics, mouseX, mouseY, a);
      Objects.requireNonNull(KeyBindsList.this.minecraft.font);
      graphics.text(KeyBindsList.this.minecraft.font, this.name, getContentX(), getContentYMiddle() - 9 / 2, -1);
      if (this.hasCollision) {
        int stripeWidth = 3;
        int stripeLeft = this.changeButton.getX() - 6;
        graphics.fill(stripeLeft, getContentY() - 1, stripeLeft + 3, getContentBottom(), -256);
      } 
    }
    
    public List<? extends GuiEventListener> children() {
      return (List<? extends GuiEventListener>)ImmutableList.of(this.changeButton, this.resetButton);
    }
    
    public List<? extends NarratableEntry> narratables() {
      return (List<? extends NarratableEntry>)ImmutableList.of(this.changeButton, this.resetButton);
    }
    
    public void refreshEntry() {
      this.changeButton.setMessage(this.key.getTranslatedKeyMessage());
      this.resetButton.active = !this.key.isDefault();
      this.hasCollision = false;
      MutableComponent tooltip = Component.empty();
      if (!this.key.isUnbound())
        for (KeyMapping otherKey : KeyBindsList.this.minecraft.options.keyMappings) {
          if (otherKey != this.key && this.key.same(otherKey) && (!otherKey.isDefault() || !this.key.isDefault())) {
            if (this.hasCollision)
              tooltip.append(", "); 
            this.hasCollision = true;
            tooltip.append(Component.translatable(otherKey.getName()));
          } 
        }  
      if (this.hasCollision) {
        this.changeButton.setMessage(Component.literal("[ ").append(this.changeButton.getMessage().copy().withStyle(ChatFormatting.WHITE)).append(" ]").withStyle(ChatFormatting.YELLOW));
        this.changeButton.setTooltip(Tooltip.create(Component.translatable("controls.keybinds.duplicateKeybinds", new Object[] { tooltip })));
      } else {
        this.changeButton.setTooltip(null);
      } 
      if (KeyBindsList.this.keyBindsScreen.selectedKey == this.key)
        this.changeButton.setMessage(Component.literal("> ").append(this.changeButton.getMessage().copy().withStyle(new ChatFormatting[] { ChatFormatting.WHITE, ChatFormatting.UNDERLINE })).append(" <").withStyle(ChatFormatting.YELLOW)); 
    }
  }
  
  public int getRowWidth() {
    return 340;
  }
}
