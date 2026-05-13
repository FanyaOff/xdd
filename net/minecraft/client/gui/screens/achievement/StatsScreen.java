package net.minecraft.client.gui.screens.achievement;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.ItemDisplayWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.LoadingTab;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public class StatsScreen extends Screen {
  private static final Component TITLE = Component.translatable("gui.stats");
  
  private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
  
  private static final Identifier HEADER_SPRITE = Identifier.withDefaultNamespace("statistics/header");
  
  private static final Identifier SORT_UP_SPRITE = Identifier.withDefaultNamespace("statistics/sort_up");
  
  private static final Identifier SORT_DOWN_SPRITE = Identifier.withDefaultNamespace("statistics/sort_down");
  
  private static final Component PENDING_TEXT = Component.translatable("multiplayer.downloadingStats");
  
  private static final Component NO_VALUE_DISPLAY = Component.translatable("stats.none");
  
  private static final Component GENERAL_BUTTON = Component.translatable("stat.generalButton");
  
  private static final Component ITEMS_BUTTON = Component.translatable("stat.itemsButton");
  
  private static final Component MOBS_BUTTON = Component.translatable("stat.mobsButton");
  
  protected final Screen lastScreen;
  
  private static final int LIST_WIDTH = 280;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final TabManager tabManager;
  
  private MenuTabBar tabNavigationBar;
  
  private final StatsCounter stats;
  
  private boolean isLoading;
  
  public StatsScreen(Screen lastScreen, StatsCounter stats) {
    super(TITLE);
    StatsScreen statsScreen = this;
    statsScreen = this;
    this.tabManager = new TabManager(x$0 -> rec$.addRenderableWidget(x$0), x$0 -> rec$.removeWidget(x$0));
    this.isLoading = true;
    this.lastScreen = lastScreen;
    this.stats = stats;
  }
  
  protected void init() {
    Component loadingTitle = PENDING_TEXT;
    this



      
      .tabNavigationBar = MenuTabBar.builder(this.tabManager, this.width).addTabs(new LoadingTab(getFont(), GENERAL_BUTTON, loadingTitle), new LoadingTab(getFont(), ITEMS_BUTTON, loadingTitle), new LoadingTab(getFont(), MOBS_BUTTON, loadingTitle)).build();
    addRenderableWidget(this.tabNavigationBar);
    this.layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
    this.tabNavigationBar.setTabActiveState(0, true);
    this.tabNavigationBar.setTabActiveState(1, false);
    this.tabNavigationBar.setTabActiveState(2, false);
    this.layout.visitWidgets(button -> {
          button.setTabOrderGroup(1);
          addRenderableWidget(button);
        });
    this.tabNavigationBar.selectTab(0, false);
    repositionElements();
    this.minecraft.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
  }
  
  public void onStatsUpdated() {
    if (this.isLoading) {
      if (this.tabNavigationBar != null)
        removeWidget(this.tabNavigationBar); 
      this



        
        .tabNavigationBar = MenuTabBar.builder(this.tabManager, this.width).addTabs(new StatisticsTab(GENERAL_BUTTON, new GeneralStatisticsList(this.minecraft)), new StatisticsTab(ITEMS_BUTTON, new ItemStatisticsList(this.minecraft)), new StatisticsTab(MOBS_BUTTON, new MobsStatisticsList(this.minecraft))).build();
      setFocused(this.tabNavigationBar);
      addRenderableWidget(this.tabNavigationBar);
      setTabActiveStateAndTooltip(1);
      setTabActiveStateAndTooltip(2);
      this.tabNavigationBar.selectTab(0, false);
      repositionElements();
      this.isLoading = false;
    } 
  }
  
  private void setTabActiveStateAndTooltip(int index) {
    assert false : "Decompilation failed at line #134 -> offsets [0]";
    assert false : "Decompilation failed at line #135 -> offsets [7]";
    assert false : "Decompilation failed at line #137 -> offsets [8]";
    assert false : "Decompilation failed at line #138 -> offsets [58]";
    assert false : "Decompilation failed at line #139 -> offsets [67]";
    assert false : "Decompilation failed at line #140 -> offsets [71]";
    assert false : "Decompilation failed at line #142 -> offsets [83]";
    assert false : "Decompilation failed at line #144 -> offsets [99]";
  }
  
  protected void repositionElements() {
    if (this.tabNavigationBar == null)
      return; 
    this.tabNavigationBar.arrangeElements(this.width);
    int tabAreaTop = this.tabNavigationBar.getRectangle().bottom();
    ScreenRectangle tabArea = new ScreenRectangle(0, tabAreaTop, this.width, this.height - this.layout.getFooterHeight() - tabAreaTop);
    this.tabNavigationBar.getTabs().forEach(tab -> tab.visitChildren(child -> child.setHeight(tabArea.height())));
    this.tabManager.setTabArea(tabArea);
    this.layout.setHeaderHeight(tabAreaTop);
    this.layout.arrangeElements();
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.tabNavigationBar != null && this.tabNavigationBar.keyPressed(event))
      return true; 
    return super.keyPressed(event);
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int xm, int ym, float a) {
    super.extractRenderState(graphics, xm, ym, a);
    graphics.blit(RenderPipelines.GUI_TEXTURED, Screen.FOOTER_SEPARATOR, 0, this.height - this.layout.getFooterHeight(), 0.0F, 0.0F, this.width, 2, 32, 2);
  }
  
  protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
    graphics.blit(RenderPipelines.GUI_TEXTURED, CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0.0F, 0.0F, this.width, this.layout.getHeaderHeight(), 16, 16);
    extractMenuBackground(graphics, 0, this.layout.getHeaderHeight(), this.width, this.height);
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  private class StatisticsTab extends GridLayoutTab {
    protected final AbstractSelectionList<?> list;
    
    public StatisticsTab(Component title, AbstractSelectionList<?> list) {
      super(title);
      this.layout.addChild(list, 1, 1);
      this.list = list;
    }
    
    public void doLayout(ScreenRectangle screenRectangle) {
      this.list.updateSizeAndPosition(StatsScreen.this.width, StatsScreen.this.layout.getContentHeight(), StatsScreen.this.layout.getHeaderHeight());
      super.doLayout(screenRectangle);
    }
  }
  
  private class GeneralStatisticsList extends ObjectSelectionList<GeneralStatisticsList.Entry> {
    public GeneralStatisticsList(Minecraft minecraft) {
      super(minecraft, StatsScreen.this.width, StatsScreen.this.layout.getContentHeight(), 33, 14);
      ObjectArrayList<Stat<Identifier>> stats = new ObjectArrayList(Stats.CUSTOM.iterator());
      stats.sort(Comparator.comparing(k -> I18n.get(StatsScreen.getTranslationKey(k))));
      for (ObjectListIterator<Stat<Identifier>> objectListIterator = stats.iterator(); objectListIterator.hasNext(); ) {
        Stat<Identifier> stat = objectListIterator.next();
        addEntry(new Entry(stat));
      } 
    }
    
    public int getRowWidth() {
      return 280;
    }
    
    protected void extractListBackground(GuiGraphicsExtractor graphics) {}
    
    protected void extractListSeparators(GuiGraphicsExtractor graphics) {}
    
    private class Entry extends ObjectSelectionList.Entry<Entry> {
      private final Stat<Identifier> stat;
      
      private final Component statDisplay;
      
      private Entry(Stat<Identifier> stat) {
        this.stat = stat;
        this.statDisplay = Component.translatable(StatsScreen.getTranslationKey(stat));
      }
      
      private String getValueText() {
        return this.stat.format(StatsScreen.this.stats.getValue(this.stat));
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        Objects.requireNonNull(StatsScreen.this.font);
        int y = getContentYMiddle() - 9 / 2;
        int index = GeneralStatisticsList.this.children().indexOf(this);
        int color = (index % 2 == 0) ? -1 : -4539718;
        graphics.text(StatsScreen.this.font, this.statDisplay, getContentX() + 2, y, color);
        String msg = getValueText();
        graphics.text(StatsScreen.this.font, msg, getContentRight() - StatsScreen.this.font.width(msg) - 4, y, color);
      }
      
      public Component getNarration() {
        return Component.translatable("narrator.select", new Object[] { Component.empty().append(this.statDisplay).append(CommonComponents.SPACE).append(getValueText()) });
      }
    }
  }
  
  private class Entry extends ObjectSelectionList.Entry<GeneralStatisticsList.Entry> {
    private final Stat<Identifier> stat;
    
    private final Component statDisplay;
    
    private Entry(Stat<Identifier> stat) {
      this.stat = stat;
      this.statDisplay = Component.translatable(StatsScreen.getTranslationKey(stat));
    }
    
    private String getValueText() {
      return this.stat.format(StatsScreen.this.stats.getValue(this.stat));
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      Objects.requireNonNull(StatsScreen.this.font);
      int y = getContentYMiddle() - 9 / 2;
      int index = GeneralStatisticsList.this.children().indexOf(this);
      int color = (index % 2 == 0) ? -1 : -4539718;
      graphics.text(StatsScreen.this.font, this.statDisplay, getContentX() + 2, y, color);
      String msg = getValueText();
      graphics.text(StatsScreen.this.font, msg, getContentRight() - StatsScreen.this.font.width(msg) - 4, y, color);
    }
    
    public Component getNarration() {
      return Component.translatable("narrator.select", new Object[] { Component.empty().append(this.statDisplay).append(CommonComponents.SPACE).append(getValueText()) });
    }
  }
  
  private static String getTranslationKey(Stat<Identifier> stat) {
    return "stat." + stat.getValue().toString().replace(':', '.');
  }
  
  private class ItemStatisticsList extends ContainerObjectSelectionList<ItemStatisticsList.Entry> {
    private static final int SLOT_BG_SIZE = 18;
    
    private static final int SLOT_STAT_HEIGHT = 22;
    
    private static final int SLOT_BG_Y = 1;
    
    private static final int SORT_NONE = 0;
    
    private static final int SORT_DOWN = -1;
    
    private static final int SORT_UP = 1;
    
    protected final List<StatType<Block>> blockColumns;
    
    protected final List<StatType<Item>> itemColumns;
    
    protected final Comparator<ItemRow> itemStatSorter = new ItemRowComparator();
    
    protected StatType<?> sortColumn;
    
    protected int sortOrder;
    
    public ItemStatisticsList(Minecraft minecraft) {
      super(minecraft, StatsScreen.this.width, StatsScreen.this.layout.getContentHeight(), 33, 22);
      this.blockColumns = Lists.newArrayList();
      this.blockColumns.add(Stats.BLOCK_MINED);
      this.itemColumns = Lists.newArrayList(new StatType[] { Stats.ITEM_BROKEN, Stats.ITEM_CRAFTED, Stats.ITEM_USED, Stats.ITEM_PICKED_UP, Stats.ITEM_DROPPED });
      Set<Item> items = Sets.newIdentityHashSet();
      for (Item item : BuiltInRegistries.ITEM) {
        boolean addToList = false;
        for (StatType<Item> type : this.itemColumns) {
          if (type.contains(item) && StatsScreen.this.stats.getValue(type.get(item)) > 0)
            addToList = true; 
        } 
        if (addToList)
          items.add(item); 
      } 
      for (Block block : BuiltInRegistries.BLOCK) {
        boolean addToList = false;
        for (StatType<Block> type : this.blockColumns) {
          if (type.contains(block) && StatsScreen.this.stats.getValue(type.get(block)) > 0)
            addToList = true; 
        } 
        if (addToList)
          items.add(block.asItem()); 
      } 
      items.remove(Items.AIR);
      if (!items.isEmpty()) {
        addEntry(new HeaderEntry());
        for (Item item : items)
          addEntry(new ItemRow(item)); 
      } 
    }
    
    protected void extractListBackground(GuiGraphicsExtractor graphics) {}
    
    private int getColumnX(int col) {
      return 75 + 40 * col;
    }
    
    public int getRowWidth() {
      return 280;
    }
    
    private StatType<?> getColumn(int i) {
      return (i < this.blockColumns.size()) ? this.blockColumns.get(i) : this.itemColumns.get(i - this.blockColumns.size());
    }
    
    private int getColumnIndex(StatType<?> column) {
      int i = this.blockColumns.indexOf(column);
      if (i >= 0)
        return i; 
      int j = this.itemColumns.indexOf(column);
      if (j >= 0)
        return j + this.blockColumns.size(); 
      return -1;
    }
    
    protected void sortByColumn(StatType<?> column) {
      if (column != this.sortColumn) {
        this.sortColumn = column;
        this.sortOrder = -1;
      } else if (this.sortOrder == -1) {
        this.sortOrder = 1;
      } else {
        this.sortColumn = null;
        this.sortOrder = 0;
      } 
      sortItems(this.itemStatSorter);
    }
    
    protected void sortItems(Comparator<ItemRow> comparator) {
      List<ItemRow> itemRows = getItemRows();
      itemRows.sort(comparator);
      clearEntriesExcept(children().getFirst());
      for (ItemRow newChild : itemRows)
        addEntry(newChild); 
    }
    
    private List<ItemRow> getItemRows() {
      List<ItemRow> itemRows = new ArrayList<>();
      children().forEach(entry -> {
            if (entry instanceof ItemRow) {
              ItemRow itemRow = (ItemRow)entry;
              itemRows.add(itemRow);
            } 
          });
      return itemRows;
    }
    
    private class ItemRowComparator implements Comparator<ItemRow> {
      public int compare(StatsScreen.ItemStatisticsList.ItemRow one, StatsScreen.ItemStatisticsList.ItemRow two) {
        int key1, key2;
        Item item1 = one.getItem();
        Item item2 = two.getItem();
        if (ItemStatisticsList.this.sortColumn == null) {
          key1 = 0;
          key2 = 0;
        } else if (ItemStatisticsList.this.blockColumns.contains(ItemStatisticsList.this.sortColumn)) {
          StatType<Block> type = (StatType)ItemStatisticsList.this.sortColumn;
          BlockItem blockItem = (BlockItem)item1;
          key1 = (item1 instanceof BlockItem) ? StatsScreen.this.stats.<Block>getValue(type, blockItem.getBlock()) : -1;
          blockItem = (BlockItem)item2;
          key2 = (item2 instanceof BlockItem) ? StatsScreen.this.stats.<Block>getValue(type, blockItem.getBlock()) : -1;
        } else {
          StatType<Item> type = (StatType)ItemStatisticsList.this.sortColumn;
          key1 = StatsScreen.this.stats.getValue(type, item1);
          key2 = StatsScreen.this.stats.getValue(type, item2);
        } 
        if (key1 == key2)
          return ItemStatisticsList.this.sortOrder * Integer.compare(Item.getId(item1), Item.getId(item2)); 
        return ItemStatisticsList.this.sortOrder * Integer.compare(key1, key2);
      }
    }
    
    protected void extractListSeparators(GuiGraphicsExtractor graphics) {}
    
    private static abstract class Entry extends ContainerObjectSelectionList.Entry<Entry> {}
    
    private class ItemRow extends Entry {
      private final Item item;
      
      private final ItemRowWidget itemRowWidget;
      
      private ItemRow(Item item) {
        this.item = item;
        this.itemRowWidget = new ItemRowWidget(item.getDefaultInstance());
      }
      
      protected Item getItem() {
        return this.item;
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        this.itemRowWidget.setPosition(getContentX(), getContentY());
        this.itemRowWidget.extractRenderState(graphics, mouseX, mouseY, a);
        StatsScreen.ItemStatisticsList itemStatsList = ItemStatisticsList.this;
        int index = itemStatsList.children().indexOf(this);
        for (int i = 0; i < itemStatsList.blockColumns.size(); i++) {
          Stat<Block> stat;
          Item item = this.item;
          if (item instanceof BlockItem) {
            BlockItem blockItem = (BlockItem)item;
            stat = itemStatsList.blockColumns.get(i).get(blockItem.getBlock());
          } else {
            stat = null;
          } 
          Objects.requireNonNull(StatsScreen.this.font);
          extractStat(graphics, stat, getContentX() + ItemStatisticsList.this.getColumnX(i), getContentYMiddle() - 9 / 2, (index % 2 == 0));
        } 
        for (int col = 0; col < itemStatsList.itemColumns.size(); 
          extractStat(graphics, itemStatsList.itemColumns.get(col).get(this.item), getContentX() + ItemStatisticsList.this.getColumnX(col + itemStatsList.blockColumns.size()), 
            getContentYMiddle() - 9 / 2, (index % 2 == 0)), col++)
          Objects.requireNonNull(StatsScreen.this.font); 
      }
      
      protected void extractStat(GuiGraphicsExtractor graphics, Stat<?> stat, int x, int y, boolean shaded) {
        Component msg = (stat == null) ? StatsScreen.NO_VALUE_DISPLAY : Component.literal(stat.format(StatsScreen.this.stats.getValue(stat)));
        graphics.text(StatsScreen.this.font, msg, x - StatsScreen.this.font.width(msg), y, shaded ? -1 : -4539718);
      }
      
      public List<? extends NarratableEntry> narratables() {
        return List.of(this.itemRowWidget);
      }
      
      public List<? extends GuiEventListener> children() {
        return List.of(this.itemRowWidget);
      }
      
      private class ItemRowWidget extends ItemDisplayWidget {
        private ItemRowWidget(ItemStack itemStack) {
          super(ItemStatisticsList.this.minecraft, 1, 1, 18, 18, itemStack.getHoverName(), itemStack, false, true);
        }
        
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, StatsScreen.SLOT_SPRITE, ItemRow.this.getContentX(), ItemRow.this.getContentY(), 18, 18);
          super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
        }
        
        protected void extractTooltip(GuiGraphicsExtractor graphics, int x, int y) {
          super.extractTooltip(graphics, ItemRow.this.getContentX() + 18, ItemRow.this.getContentY() + 18);
        }
      }
    }
    
    private class HeaderEntry extends Entry {
      private static final Identifier BLOCK_MINED_SPRITE = Identifier.withDefaultNamespace("statistics/block_mined");
      
      private static final Identifier ITEM_BROKEN_SPRITE = Identifier.withDefaultNamespace("statistics/item_broken");
      
      private static final Identifier ITEM_CRAFTED_SPRITE = Identifier.withDefaultNamespace("statistics/item_crafted");
      
      private static final Identifier ITEM_USED_SPRITE = Identifier.withDefaultNamespace("statistics/item_used");
      
      private static final Identifier ITEM_PICKED_UP_SPRITE = Identifier.withDefaultNamespace("statistics/item_picked_up");
      
      private static final Identifier ITEM_DROPPED_SPRITE = Identifier.withDefaultNamespace("statistics/item_dropped");
      
      private final StatSortButton blockMined;
      
      private final StatSortButton itemBroken;
      
      private final StatSortButton itemCrafted;
      
      private final StatSortButton itemUsed;
      
      private final StatSortButton itemPickedUp;
      
      private final StatSortButton itemDropped;
      
      private final List<AbstractWidget> children = new ArrayList<>();
      
      private HeaderEntry() {
        this.blockMined = new StatSortButton(this, 0, BLOCK_MINED_SPRITE);
        this.itemBroken = new StatSortButton(this, 1, ITEM_BROKEN_SPRITE);
        this.itemCrafted = new StatSortButton(this, 2, ITEM_CRAFTED_SPRITE);
        this.itemUsed = new StatSortButton(this, 3, ITEM_USED_SPRITE);
        this.itemPickedUp = new StatSortButton(this, 4, ITEM_PICKED_UP_SPRITE);
        this.itemDropped = new StatSortButton(this, 5, ITEM_DROPPED_SPRITE);
        this.children.addAll(List.of(this.blockMined, this.itemBroken, this.itemCrafted, this.itemUsed, this.itemPickedUp, this.itemDropped));
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        this.blockMined.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(0) - 18, getContentY() + 1);
        this.blockMined.extractRenderState(graphics, mouseX, mouseY, a);
        this.itemBroken.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(1) - 18, getContentY() + 1);
        this.itemBroken.extractRenderState(graphics, mouseX, mouseY, a);
        this.itemCrafted.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(2) - 18, getContentY() + 1);
        this.itemCrafted.extractRenderState(graphics, mouseX, mouseY, a);
        this.itemUsed.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(3) - 18, getContentY() + 1);
        this.itemUsed.extractRenderState(graphics, mouseX, mouseY, a);
        this.itemPickedUp.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(4) - 18, getContentY() + 1);
        this.itemPickedUp.extractRenderState(graphics, mouseX, mouseY, a);
        this.itemDropped.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(5) - 18, getContentY() + 1);
        this.itemDropped.extractRenderState(graphics, mouseX, mouseY, a);
        if (ItemStatisticsList.this.sortColumn != null) {
          int offset = ItemStatisticsList.this.getColumnX(ItemStatisticsList.this.getColumnIndex(ItemStatisticsList.this.sortColumn)) - 36;
          Identifier sprite = (ItemStatisticsList.this.sortOrder == 1) ? StatsScreen.SORT_UP_SPRITE : StatsScreen.SORT_DOWN_SPRITE;
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getContentX() + offset, getContentY() + 1, 18, 18);
        } 
      }
      
      public List<? extends GuiEventListener> children() {
        return this.children;
      }
      
      public List<? extends NarratableEntry> narratables() {
        return this.children;
      }
      
      private class StatSortButton extends ImageButton {
        private final Identifier sprite;
        
        private StatSortButton(StatsScreen.ItemStatisticsList.HeaderEntry this$0, int column, Identifier sprite) {
          super(18, 18, new WidgetSprites(StatsScreen.HEADER_SPRITE, StatsScreen.SLOT_SPRITE), button -> 
              this$0.this$1.sortByColumn(this$0.this$1.getColumn(column)), this$0.this$1.getColumn(column).getDisplayName());
          this.sprite = sprite;
          setTooltip(Tooltip.create(getMessage()));
        }
        
        public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
          Identifier background = this.sprites.get(isActive(), isHoveredOrFocused());
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, background, getX(), getY(), this.width, this.height);
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.sprite, getX(), getY(), this.width, this.height);
        }
      }
    }
  }
  
  private class ItemRowComparator implements Comparator<ItemStatisticsList.ItemRow> {
    public int compare(StatsScreen.ItemStatisticsList.ItemRow one, StatsScreen.ItemStatisticsList.ItemRow two) {
      int key1, key2;
      Item item1 = one.getItem();
      Item item2 = two.getItem();
      if (ItemStatisticsList.this.sortColumn == null) {
        key1 = 0;
        key2 = 0;
      } else if (ItemStatisticsList.this.blockColumns.contains(ItemStatisticsList.this.sortColumn)) {
        StatType<Block> type = (StatType)ItemStatisticsList.this.sortColumn;
        BlockItem blockItem = (BlockItem)item1;
        key1 = (item1 instanceof BlockItem) ? StatsScreen.this.stats.<Block>getValue(type, blockItem.getBlock()) : -1;
        blockItem = (BlockItem)item2;
        key2 = (item2 instanceof BlockItem) ? StatsScreen.this.stats.<Block>getValue(type, blockItem.getBlock()) : -1;
      } else {
        StatType<Item> type = (StatType)ItemStatisticsList.this.sortColumn;
        key1 = StatsScreen.this.stats.getValue(type, item1);
        key2 = StatsScreen.this.stats.getValue(type, item2);
      } 
      if (key1 == key2)
        return ItemStatisticsList.this.sortOrder * Integer.compare(Item.getId(item1), Item.getId(item2)); 
      return ItemStatisticsList.this.sortOrder * Integer.compare(key1, key2);
    }
  }
  
  private static abstract class Entry extends ContainerObjectSelectionList.Entry<ItemStatisticsList.Entry> {}
  
  private class ItemRow extends ItemStatisticsList.Entry {
    private final Item item;
    
    private final ItemRowWidget itemRowWidget;
    
    private ItemRow(Item item) {
      this.item = item;
      this.itemRowWidget = new ItemRowWidget(item.getDefaultInstance());
    }
    
    protected Item getItem() {
      return this.item;
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      this.itemRowWidget.setPosition(getContentX(), getContentY());
      this.itemRowWidget.extractRenderState(graphics, mouseX, mouseY, a);
      StatsScreen.ItemStatisticsList itemStatsList = ItemStatisticsList.this;
      int index = itemStatsList.children().indexOf(this);
      for (int i = 0; i < itemStatsList.blockColumns.size(); i++) {
        Stat<Block> stat;
        Item item = this.item;
        if (item instanceof BlockItem) {
          BlockItem blockItem = (BlockItem)item;
          stat = itemStatsList.blockColumns.get(i).get(blockItem.getBlock());
        } else {
          stat = null;
        } 
        Objects.requireNonNull(StatsScreen.this.font);
        extractStat(graphics, stat, getContentX() + ItemStatisticsList.this.getColumnX(i), getContentYMiddle() - 9 / 2, (index % 2 == 0));
      } 
      for (int col = 0; col < itemStatsList.itemColumns.size(); extractStat(graphics, itemStatsList.itemColumns.get(col).get(this.item), getContentX() + ItemStatisticsList.this.getColumnX(col + itemStatsList.blockColumns.size()), getContentYMiddle() - 9 / 2, (index % 2 == 0)), col++)
        Objects.requireNonNull(StatsScreen.this.font); 
    }
    
    protected void extractStat(GuiGraphicsExtractor graphics, Stat<?> stat, int x, int y, boolean shaded) {
      Component msg = (stat == null) ? StatsScreen.NO_VALUE_DISPLAY : Component.literal(stat.format(StatsScreen.this.stats.getValue(stat)));
      graphics.text(StatsScreen.this.font, msg, x - StatsScreen.this.font.width(msg), y, shaded ? -1 : -4539718);
    }
    
    public List<? extends NarratableEntry> narratables() {
      return List.of(this.itemRowWidget);
    }
    
    public List<? extends GuiEventListener> children() {
      return List.of(this.itemRowWidget);
    }
    
    private class ItemRowWidget extends ItemDisplayWidget {
      private ItemRowWidget(ItemStack itemStack) {
        super(this$0.this$1.minecraft, 1, 1, 18, 18, itemStack.getHoverName(), itemStack, false, true);
      }
      
      protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, StatsScreen.SLOT_SPRITE, ItemRow.this.getContentX(), ItemRow.this.getContentY(), 18, 18);
        super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
      }
      
      protected void extractTooltip(GuiGraphicsExtractor graphics, int x, int y) {
        super.extractTooltip(graphics, ItemRow.this.getContentX() + 18, ItemRow.this.getContentY() + 18);
      }
    }
  }
  
  private class HeaderEntry extends ItemStatisticsList.Entry {
    private static final Identifier BLOCK_MINED_SPRITE = Identifier.withDefaultNamespace("statistics/block_mined");
    
    private static final Identifier ITEM_BROKEN_SPRITE = Identifier.withDefaultNamespace("statistics/item_broken");
    
    private static final Identifier ITEM_CRAFTED_SPRITE = Identifier.withDefaultNamespace("statistics/item_crafted");
    
    private static final Identifier ITEM_USED_SPRITE = Identifier.withDefaultNamespace("statistics/item_used");
    
    private static final Identifier ITEM_PICKED_UP_SPRITE = Identifier.withDefaultNamespace("statistics/item_picked_up");
    
    private static final Identifier ITEM_DROPPED_SPRITE = Identifier.withDefaultNamespace("statistics/item_dropped");
    
    private final StatSortButton blockMined;
    
    private final StatSortButton itemBroken;
    
    private final StatSortButton itemCrafted;
    
    private final StatSortButton itemUsed;
    
    private final StatSortButton itemPickedUp;
    
    private final StatSortButton itemDropped;
    
    private final List<AbstractWidget> children = new ArrayList<>();
    
    private HeaderEntry() {
      this.blockMined = new StatSortButton(this, 0, BLOCK_MINED_SPRITE);
      this.itemBroken = new StatSortButton(this, 1, ITEM_BROKEN_SPRITE);
      this.itemCrafted = new StatSortButton(this, 2, ITEM_CRAFTED_SPRITE);
      this.itemUsed = new StatSortButton(this, 3, ITEM_USED_SPRITE);
      this.itemPickedUp = new StatSortButton(this, 4, ITEM_PICKED_UP_SPRITE);
      this.itemDropped = new StatSortButton(this, 5, ITEM_DROPPED_SPRITE);
      this.children.addAll(List.of(this.blockMined, this.itemBroken, this.itemCrafted, this.itemUsed, this.itemPickedUp, this.itemDropped));
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      this.blockMined.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(0) - 18, getContentY() + 1);
      this.blockMined.extractRenderState(graphics, mouseX, mouseY, a);
      this.itemBroken.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(1) - 18, getContentY() + 1);
      this.itemBroken.extractRenderState(graphics, mouseX, mouseY, a);
      this.itemCrafted.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(2) - 18, getContentY() + 1);
      this.itemCrafted.extractRenderState(graphics, mouseX, mouseY, a);
      this.itemUsed.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(3) - 18, getContentY() + 1);
      this.itemUsed.extractRenderState(graphics, mouseX, mouseY, a);
      this.itemPickedUp.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(4) - 18, getContentY() + 1);
      this.itemPickedUp.extractRenderState(graphics, mouseX, mouseY, a);
      this.itemDropped.setPosition(getContentX() + ItemStatisticsList.this.getColumnX(5) - 18, getContentY() + 1);
      this.itemDropped.extractRenderState(graphics, mouseX, mouseY, a);
      if (ItemStatisticsList.this.sortColumn != null) {
        int offset = ItemStatisticsList.this.getColumnX(ItemStatisticsList.this.getColumnIndex(ItemStatisticsList.this.sortColumn)) - 36;
        Identifier sprite = (ItemStatisticsList.this.sortOrder == 1) ? StatsScreen.SORT_UP_SPRITE : StatsScreen.SORT_DOWN_SPRITE;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getContentX() + offset, getContentY() + 1, 18, 18);
      } 
    }
    
    public List<? extends GuiEventListener> children() {
      return this.children;
    }
    
    public List<? extends NarratableEntry> narratables() {
      return this.children;
    }
    
    private class StatSortButton extends ImageButton {
      private final Identifier sprite;
      
      private StatSortButton(StatsScreen.ItemStatisticsList.HeaderEntry this$0, int column, Identifier sprite) {
        super(18, 18, new WidgetSprites(StatsScreen.HEADER_SPRITE, StatsScreen.SLOT_SPRITE), button -> this$0.this$1.sortByColumn(this$0.this$1.getColumn(column)), this$0.this$1.getColumn(column).getDisplayName());
        this.sprite = sprite;
        setTooltip(Tooltip.create(getMessage()));
      }
      
      public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        Identifier background = this.sprites.get(isActive(), isHoveredOrFocused());
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, background, getX(), getY(), this.width, this.height);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.sprite, getX(), getY(), this.width, this.height);
      }
    }
  }
  
  private class MobsStatisticsList extends ObjectSelectionList<MobsStatisticsList.MobRow> {
    public MobsStatisticsList(Minecraft minecraft) {
      super(minecraft, StatsScreen.this.width, StatsScreen.this.layout.getContentHeight(), 33, 9 * 4);
      for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
        if (StatsScreen.this.stats.getValue(Stats.ENTITY_KILLED.get(type)) > 0 || StatsScreen.this.stats.getValue(Stats.ENTITY_KILLED_BY.get(type)) > 0)
          addEntry(new MobRow(type)); 
      } 
    }
    
    public int getRowWidth() {
      return 280;
    }
    
    protected void extractListBackground(GuiGraphicsExtractor graphics) {}
    
    protected void extractListSeparators(GuiGraphicsExtractor graphics) {}
    
    private class MobRow extends ObjectSelectionList.Entry<MobRow> {
      private final Component mobName;
      
      private final Component kills;
      
      private final Component killedBy;
      
      private final boolean hasKills;
      
      private final boolean wasKilledBy;
      
      public MobRow(EntityType<?> type) {
        this.mobName = type.getDescription();
        int kills = StatsScreen.this.stats.getValue(Stats.ENTITY_KILLED.get(type));
        if (kills == 0) {
          this.kills = Component.translatable("stat_type.minecraft.killed.none", new Object[] { this.mobName });
          this.hasKills = false;
        } else {
          this.kills = Component.translatable("stat_type.minecraft.killed", new Object[] { kills, this.mobName });
          this.hasKills = true;
        } 
        int killedBy = StatsScreen.this.stats.getValue(Stats.ENTITY_KILLED_BY.get(type));
        if (killedBy == 0) {
          this.killedBy = Component.translatable("stat_type.minecraft.killed_by.none", new Object[] { this.mobName });
          this.wasKilledBy = false;
        } else {
          this.killedBy = Component.translatable("stat_type.minecraft.killed_by", new Object[] { this.mobName, killedBy });
          this.wasKilledBy = true;
        } 
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        graphics.text(StatsScreen.this.font, this.mobName, getContentX() + 2, getContentY() + 1, -1);
        Objects.requireNonNull(StatsScreen.this.font);
        graphics.text(StatsScreen.this.font, this.kills, getContentX() + 2 + 10, getContentY() + 1 + 9, this.hasKills ? -4539718 : -8355712);
        Objects.requireNonNull(StatsScreen.this.font);
        graphics.text(StatsScreen.this.font, this.killedBy, getContentX() + 2 + 10, getContentY() + 1 + 9 * 2, this.wasKilledBy ? -4539718 : -8355712);
      }
      
      public Component getNarration() {
        return Component.translatable("narrator.select", new Object[] { CommonComponents.joinForNarration(this.kills, this.killedBy) });
      }
    }
  }
  
  private class MobRow extends ObjectSelectionList.Entry<MobsStatisticsList.MobRow> {
    private final Component mobName;
    
    private final Component kills;
    
    private final Component killedBy;
    
    private final boolean hasKills;
    
    private final boolean wasKilledBy;
    
    public MobRow(EntityType<?> type) {
      this.mobName = type.getDescription();
      int kills = StatsScreen.this.stats.getValue(Stats.ENTITY_KILLED.get(type));
      if (kills == 0) {
        this.kills = Component.translatable("stat_type.minecraft.killed.none", new Object[] { this.mobName });
        this.hasKills = false;
      } else {
        this.kills = Component.translatable("stat_type.minecraft.killed", new Object[] { kills, this.mobName });
        this.hasKills = true;
      } 
      int killedBy = StatsScreen.this.stats.getValue(Stats.ENTITY_KILLED_BY.get(type));
      if (killedBy == 0) {
        this.killedBy = Component.translatable("stat_type.minecraft.killed_by.none", new Object[] { this.mobName });
        this.wasKilledBy = false;
      } else {
        this.killedBy = Component.translatable("stat_type.minecraft.killed_by", new Object[] { this.mobName, killedBy });
        this.wasKilledBy = true;
      } 
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      graphics.text(StatsScreen.this.font, this.mobName, getContentX() + 2, getContentY() + 1, -1);
      Objects.requireNonNull(StatsScreen.this.font);
      graphics.text(StatsScreen.this.font, this.kills, getContentX() + 2 + 10, getContentY() + 1 + 9, this.hasKills ? -4539718 : -8355712);
      Objects.requireNonNull(StatsScreen.this.font);
      graphics.text(StatsScreen.this.font, this.killedBy, getContentX() + 2 + 10, getContentY() + 1 + 9 * 2, this.wasKilledBy ? -4539718 : -8355712);
    }
    
    public Component getNarration() {
      return Component.translatable("narrator.select", new Object[] { CommonComponents.joinForNarration(this.kills, this.killedBy) });
    }
  }
}
