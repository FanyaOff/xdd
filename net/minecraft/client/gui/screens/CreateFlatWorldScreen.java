package net.minecraft.client.gui.screens;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

public class CreateFlatWorldScreen extends Screen {
  private static final Component TITLE = Component.translatable("createWorld.customize.flat.title");
  
  private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
  
  private static final int SLOT_BG_SIZE = 18;
  
  private static final int SLOT_STAT_HEIGHT = 20;
  
  private static final int SLOT_BG_X = 1;
  
  private static final int SLOT_BG_Y = 1;
  
  private static final int SLOT_FG_X = 2;
  
  private static final int SLOT_FG_Y = 2;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this, 33, 64);
  
  protected final CreateWorldScreen parent;
  
  private final Consumer<FlatLevelGeneratorSettings> applySettings;
  
  private FlatLevelGeneratorSettings generator;
  
  private DetailsList list;
  
  private Button deleteLayerButton;
  
  public CreateFlatWorldScreen(CreateWorldScreen parent, Consumer<FlatLevelGeneratorSettings> applySettings, FlatLevelGeneratorSettings generator) {
    super(TITLE);
    this.parent = parent;
    this.applySettings = applySettings;
    this.generator = generator;
  }
  
  public FlatLevelGeneratorSettings settings() {
    return this.generator;
  }
  
  public void setConfig(FlatLevelGeneratorSettings generator) {
    this.generator = generator;
    if (this.list != null) {
      this.list.resetRows();
      updateButtonValidity();
    } 
  }
  
  protected void init() {
    this.layout.addTitleHeader(this.title, this.font);
    this.list = this.layout.<DetailsList>addToContents(new DetailsList());
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.vertical().spacing(4));
    footer.defaultCellSetting().alignVerticallyMiddle();
    LinearLayout topFooterButtons = footer.<LinearLayout>addChild(LinearLayout.horizontal().spacing(8));
    LinearLayout bottomFooterButtons = footer.<LinearLayout>addChild(LinearLayout.horizontal().spacing(8));
    this.deleteLayerButton = topFooterButtons.<Button>addChild(Button.builder(Component.translatable("createWorld.customize.flat.removeLayer"), button -> {
            if (this.list != null) {
              AbstractSelectionList.Entry patt0$temp = this.list.getSelected();
              if (patt0$temp instanceof DetailsList.LayerEntry) {
                DetailsList.LayerEntry selectedLayerEntry = (DetailsList.LayerEntry)patt0$temp;
                this.list.deleteLayer(selectedLayerEntry);
              } 
            } 
          }).build());
    topFooterButtons.addChild(Button.builder(Component.translatable("createWorld.customize.presets"), button -> {
            this.minecraft.gui.setScreen(new PresetFlatWorldScreen(this));
            this.generator.updateLayers();
            updateButtonValidity();
          }).build());
    bottomFooterButtons.addChild(Button.builder(CommonComponents.GUI_DONE, button -> {
            this.applySettings.accept(this.generator);
            onClose();
            this.generator.updateLayers();
          }).build());
    bottomFooterButtons.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> {
            onClose();
            this.generator.updateLayers();
          }).build());
    this.generator.updateLayers();
    updateButtonValidity();
    this.layout.visitWidgets(this::addRenderableWidget);
    repositionElements();
  }
  
  protected void repositionElements() {
    if (this.list != null)
      this.list.updateSize(this.width, this.layout); 
    this.layout.arrangeElements();
  }
  
  private void updateButtonValidity() {
    if (this.deleteLayerButton != null)
      this.deleteLayerButton.active = hasValidSelection(); 
  }
  
  private boolean hasValidSelection() {
    return (this.list != null && this.list.getSelected() instanceof DetailsList.LayerEntry);
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.parent);
  }
  
  private class DetailsList extends ObjectSelectionList<DetailsList.Entry> {
    private static final Component LAYER_MATERIAL_TITLE = Component.translatable("createWorld.customize.flat.tile").withStyle(ChatFormatting.UNDERLINE);
    
    private static final Component HEIGHT_TITLE = Component.translatable("createWorld.customize.flat.height").withStyle(ChatFormatting.UNDERLINE);
    
    public DetailsList() {
      super(CreateFlatWorldScreen.this.minecraft, CreateFlatWorldScreen.this.width, CreateFlatWorldScreen.this.height - 103, 43, 24);
      populateList();
    }
    
    private void populateList() {
      Objects.requireNonNull(CreateFlatWorldScreen.this.font);
      addEntry(new HeaderEntry(CreateFlatWorldScreen.this.font), (int)(9.0D * 1.5D));
      List<FlatLayerInfo> layersInfo = CreateFlatWorldScreen.this.generator.getLayersInfo().reversed();
      for (int i = 0; i < layersInfo.size(); i++)
        addEntry(new LayerEntry(layersInfo.get(i), i)); 
    }
    
    public void setSelected(Entry selected) {
      super.setSelected(selected);
      CreateFlatWorldScreen.this.updateButtonValidity();
    }
    
    public void resetRows() {
      int index = children().indexOf(getSelected());
      clearEntries();
      populateList();
      List<Entry> children = children();
      if (index >= 0 && index < children.size())
        setSelected(children.get(index)); 
    }
    
    private void deleteLayer(LayerEntry selectedLayerEntry) {
      List<FlatLayerInfo> layersInfo = CreateFlatWorldScreen.this.generator.getLayersInfo();
      int deletedLayerIndex = children().indexOf(selectedLayerEntry);
      removeEntry(selectedLayerEntry);
      layersInfo.remove(selectedLayerEntry.layerInfo);
      setSelected(layersInfo.isEmpty() ? null : children().get(Math.min(deletedLayerIndex, layersInfo.size())));
      CreateFlatWorldScreen.this.generator.updateLayers();
      resetRows();
      CreateFlatWorldScreen.this.updateButtonValidity();
    }
    
    private static abstract class Entry extends ObjectSelectionList.Entry<Entry> {}
    
    private class LayerEntry extends Entry {
      private final FlatLayerInfo layerInfo;
      
      private final int index;
      
      public LayerEntry(FlatLayerInfo layerInfo, int index) {
        this.layerInfo = layerInfo;
        this.index = index;
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        Component height;
        BlockState blockState = this.layerInfo.getBlockState();
        ItemStack itemStack = getDisplayItem(blockState);
        blitSlot(graphics, getContentX(), getContentY(), itemStack);
        Objects.requireNonNull(CreateFlatWorldScreen.this.font);
        int y = getContentYMiddle() - 9 / 2;
        graphics.text(CreateFlatWorldScreen.this.font, itemStack.getHoverName(), getContentX() + 18 + 5, y, -1);
        if (this.index == 0) {
          height = Component.translatable("createWorld.customize.flat.layer.top", new Object[] { this.layerInfo.getHeight() });
        } else if (this.index == CreateFlatWorldScreen.this.generator.getLayersInfo().size() - 1) {
          height = Component.translatable("createWorld.customize.flat.layer.bottom", new Object[] { this.layerInfo.getHeight() });
        } else {
          height = Component.translatable("createWorld.customize.flat.layer", new Object[] { this.layerInfo.getHeight() });
        } 
        graphics.text(CreateFlatWorldScreen.this.font, height, getContentRight() - CreateFlatWorldScreen.this.font.width(height), y, -1);
      }
      
      private ItemStack getDisplayItem(BlockState blockState) {
        Item item = blockState.getBlock().asItem();
        if (item == Items.AIR)
          if (blockState.is(Blocks.WATER)) {
            item = Items.WATER_BUCKET;
          } else if (blockState.is(Blocks.LAVA)) {
            item = Items.LAVA_BUCKET;
          }  
        return new ItemStack(item);
      }
      
      public Component getNarration() {
        ItemStack itemStack = getDisplayItem(this.layerInfo.getBlockState());
        if (!itemStack.isEmpty())
          return CommonComponents.joinForNarration(
              Component.translatable("narrator.select", new Object[] { itemStack.getHoverName() }), CreateFlatWorldScreen.DetailsList.HEIGHT_TITLE, 
              
              Component.literal(String.valueOf(this.layerInfo.getHeight()))); 
        return CommonComponents.EMPTY;
      }
      
      public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        DetailsList.this.setSelected(this);
        return super.mouseClicked(event, doubleClick);
      }
      
      private void blitSlot(GuiGraphicsExtractor graphics, int x, int y, ItemStack itemStack) {
        blitSlotBg(graphics, x + 1, y + 1);
        if (!itemStack.isEmpty())
          graphics.fakeItem(itemStack, x + 2, y + 2); 
      }
      
      private void blitSlotBg(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CreateFlatWorldScreen.SLOT_SPRITE, x, y, 18, 18);
      }
    }
    
    private static class HeaderEntry extends Entry {
      private final Font font;
      
      public HeaderEntry(Font font) {
        this.font = font;
      }
      
      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
        graphics.text(this.font, CreateFlatWorldScreen.DetailsList.LAYER_MATERIAL_TITLE, getContentX(), getContentY(), -1);
        graphics.text(this.font, CreateFlatWorldScreen.DetailsList.HEIGHT_TITLE, getContentRight() - this.font.width(CreateFlatWorldScreen.DetailsList.HEIGHT_TITLE), getContentY(), -1);
      }
      
      public Component getNarration() {
        return CommonComponents.joinForNarration(CreateFlatWorldScreen.DetailsList.LAYER_MATERIAL_TITLE, CreateFlatWorldScreen.DetailsList.HEIGHT_TITLE);
      }
    }
  }
}
