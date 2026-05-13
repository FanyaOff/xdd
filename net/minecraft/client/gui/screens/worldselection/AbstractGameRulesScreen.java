package net.minecraft.client.gui.screens.worldselection;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.mojang.serialization.DataResult;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRules;

public abstract class AbstractGameRulesScreen extends Screen {
  protected static final Component TITLE = Component.translatable("editGamerule.title");
  
  private static final Component SEARCH_HINT = Component.translatable("gui.game_rule.search").withStyle(EditBox.SEARCH_HINT_STYLE);
  
  private static final int SEARCH_BOX_HEIGHT = 15;
  
  private final Set<RuleEntry> invalidEntries = Sets.newHashSet();
  
  private final Consumer<Optional<GameRules>> exitCallback;
  
  protected final HeaderAndFooterLayout layout;
  
  protected final GameRules gameRules;
  
  protected EditBox searchBox;
  
  protected RuleList ruleList;
  
  protected Button doneButton;
  
  public AbstractGameRulesScreen(GameRules gameRules, Consumer<Optional<GameRules>> exitCallback) {
    super(TITLE);
    this.gameRules = gameRules;
    this.exitCallback = exitCallback;
    Objects.requireNonNull(this.font);
    this.layout = new HeaderAndFooterLayout(this, (int)(12.0D + 9.0D + 15.0D), 33);
  }
  
  protected void createAndConfigureSearchBox(LinearLayout headerLayout) {
    this.searchBox = headerLayout.<EditBox>addChild(new EditBox(this.font, 200, 15, Component.empty()));
    this.searchBox.setHint(SEARCH_HINT);
    this.searchBox.setResponder(this::filterGameRules);
  }
  
  protected void init() {
    LinearLayout header = this.layout.<LinearLayout>addToHeader(LinearLayout.vertical().spacing(4));
    header.defaultCellSetting().alignHorizontallyCenter();
    header.addChild(new StringWidget(TITLE, this.font));
    createAndConfigureSearchBox(header);
    initContent();
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    this.doneButton = footer.<Button>addChild(Button.builder(CommonComponents.GUI_DONE, button -> onDone()).build());
    footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose()).build());
    AbstractGameRulesScreen abstractGameRulesScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    if (this.ruleList != null)
      this.ruleList.updateSize(this.width, this.layout); 
  }
  
  protected void setInitialFocus() {
    if (this.searchBox != null)
      setInitialFocus(this.searchBox); 
  }
  
  private void markInvalid(RuleEntry invalidEntry) {
    this.invalidEntries.add(invalidEntry);
    updateDoneButton();
  }
  
  private void clearInvalid(RuleEntry invalidEntry) {
    this.invalidEntries.remove(invalidEntry);
    updateDoneButton();
  }
  
  private void updateDoneButton() {
    if (this.doneButton != null)
      this.doneButton.active = this.invalidEntries.isEmpty(); 
  }
  
  protected void closeAndDiscardChanges() {
    this.exitCallback.accept(Optional.empty());
  }
  
  protected void closeAndApplyChanges() {
    this.exitCallback.accept(Optional.of(this.gameRules));
  }
  
  protected void filterGameRules(String filter) {
    if (this.ruleList != null) {
      this.ruleList.populateChildren(filter);
      this.ruleList.setScrollAmount(0.0D);
      repositionElements();
    } 
  }
  
  protected abstract void initContent();
  
  protected abstract void onDone();
  
  public static abstract class RuleEntry extends ContainerObjectSelectionList.Entry<RuleEntry> {
    private final List<FormattedCharSequence> tooltip;
    
    public RuleEntry(List<FormattedCharSequence> tooltip) {
      this.tooltip = tooltip;
    }
  }
  
  public class CategoryRuleEntry extends RuleEntry {
    private final Component label;
    
    public CategoryRuleEntry(Component label) {
      super(null);
      this.label = label;
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      graphics.centeredText(AbstractGameRulesScreen.this.minecraft.font, this.label, getContentXMiddle(), getContentY() + 5, -1);
    }
    
    public List<? extends GuiEventListener> children() {
      return (List<? extends GuiEventListener>)ImmutableList.of();
    }
    
    public List<? extends NarratableEntry> narratables() {
      return (List<? extends NarratableEntry>)ImmutableList.of(new NarratableEntry() {
            public NarratableEntry.NarrationPriority narrationPriority() {
              return NarratableEntry.NarrationPriority.HOVERED;
            }
            
            public void updateNarration(NarrationElementOutput output) {
              output.add(NarratedElementType.TITLE, CategoryRuleEntry.this.label);
            }
          });
    }
  }
  
  @FunctionalInterface
  private static interface EntryFactory<T> {
    AbstractGameRulesScreen.RuleEntry create(Component param1Component, List<FormattedCharSequence> param1List, String param1String, GameRule<T> param1GameRule);
  }
  
  public abstract class GameRuleEntry extends RuleEntry {
    private final List<FormattedCharSequence> label;
    
    protected final List<AbstractWidget> children = Lists.newArrayList();
    
    public GameRuleEntry(List<FormattedCharSequence> tooltip, Component label) {
      super(tooltip);
      this.label = AbstractGameRulesScreen.this.minecraft.font.split(label, 170);
    }
    
    public List<? extends GuiEventListener> children() {
      return this.children;
    }
    
    public List<? extends NarratableEntry> narratables() {
      return this.children;
    }
    
    protected void extractLabel(GuiGraphicsExtractor graphics, int rowTop, int rowLeft) {
      if (this.label.size() == 1) {
        graphics.text(AbstractGameRulesScreen.this.minecraft.font, this.label.get(0), rowLeft, rowTop + 5, -1);
      } else if (this.label.size() >= 2) {
        graphics.text(AbstractGameRulesScreen.this.minecraft.font, this.label.get(0), rowLeft, rowTop, -1);
        graphics.text(AbstractGameRulesScreen.this.minecraft.font, this.label.get(1), rowLeft, rowTop + 10, -1);
      } 
    }
  }
  
  public class BooleanRuleEntry extends GameRuleEntry {
    private final CycleButton<Boolean> checkbox;
    
    public BooleanRuleEntry(AbstractGameRulesScreen this$0, Component name, List<FormattedCharSequence> tooltip, String narration, GameRule<Boolean> gameRule) {
      super(this$0, tooltip, name);
      this

        
        .checkbox = CycleButton.onOffBuilder(this$0.gameRules.get(gameRule).booleanValue()).displayOnlyValue().withCustomNarration(button -> button.createDefaultNarrationMessage().append("\n").append(narration)).create(10, 5, 44, 20, name, (button, newValue) -> this$0.gameRules.set(gameRule, newValue, null));
      this.children.add(this.checkbox);
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      extractLabel(graphics, getContentY(), getContentX());
      this.checkbox.setX(getContentRight() - 45);
      this.checkbox.setY(getContentY());
      this.checkbox.extractRenderState(graphics, mouseX, mouseY, a);
    }
  }
  
  public class IntegerRuleEntry extends GameRuleEntry {
    private final EditBox input;
    
    public IntegerRuleEntry(AbstractGameRulesScreen this$0, Component label, List<FormattedCharSequence> tooltip, String narration, GameRule<Integer> gameRule) {
      super(this$0, tooltip, label);
      this.input = new EditBox(this$0.minecraft.font, 10, 5, 44, 20, label.copy().append("\n").append(narration).append("\n"));
      this.input.setValue(this$0.gameRules.getAsString(gameRule));
      this.input.setResponder(v -> {
            DataResult<Integer> value = gameRule.deserialize(v);
            if (value.isSuccess()) {
              this.input.setTextColor(-2039584);
              this$0.clearInvalid(this);
              this$0.gameRules.set(gameRule, (Integer)value.getOrThrow(), null);
            } else {
              this.input.setTextColor(-65536);
              this$0.markInvalid(this);
            } 
          });
      this.children.add(this.input);
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      extractLabel(graphics, getContentY(), getContentX());
      this.input.setX(getContentRight() - 45);
      this.input.setY(getContentY());
      this.input.extractRenderState(graphics, mouseX, mouseY, a);
    }
  }
  
  public class RuleList extends ContainerObjectSelectionList<RuleEntry> {
    private static final int ITEM_HEIGHT = 24;
    
    private final GameRules gameRules;
    
    public RuleList(GameRules gameRules) {
      super(Minecraft.getInstance(), AbstractGameRulesScreen.this.width, AbstractGameRulesScreen.this.layout.getContentHeight(), AbstractGameRulesScreen.this.layout.getHeaderHeight(), 24);
      this.gameRules = gameRules;
      populateChildren("");
    }
    
    private void populateChildren(String filter) {
      clearEntries();
      final Map<GameRuleCategory, Map<GameRule<?>, AbstractGameRulesScreen.RuleEntry>> entries = Maps.newHashMap();
      final String lowerCaseFilter = filter.toLowerCase(Locale.ROOT);
      this.gameRules.visitGameRuleTypes(new GameRuleTypeVisitor() {
            public void visitBoolean(GameRule<Boolean> gameRule) {
              addEntry(gameRule, (x$0, x$1, x$2, x$3) -> new AbstractGameRulesScreen.BooleanRuleEntry(AbstractGameRulesScreen.this, x$0, x$1, x$2, x$3));
            }
            
            public void visitInteger(GameRule<Integer> gameRule) {
              addEntry(gameRule, (x$0, x$1, x$2, x$3) -> new AbstractGameRulesScreen.IntegerRuleEntry(AbstractGameRulesScreen.this, x$0, x$1, x$2, x$3));
            }
            
            private <T> void addEntry(GameRule<T> gameRule, AbstractGameRulesScreen.EntryFactory<T> factory) {
              ImmutableList immutableList;
              String narration;
              Component readableName = Component.translatable(gameRule.getDescriptionId());
              String descriptionKey = gameRule.getDescriptionId() + ".description";
              Optional<MutableComponent> optionalDescription = Optional.<MutableComponent>of(Component.translatable(descriptionKey)).filter(ComponentUtils::isTranslationResolvable);
              if (!AbstractGameRulesScreen.RuleList.matchesFilter(gameRule.id(), readableName.getString(), gameRule.category().label().getString(), optionalDescription, lowerCaseFilter))
                return; 
              Component actualName = Component.literal(gameRule.id()).withStyle(ChatFormatting.YELLOW);
              Component defaultValue = Component.translatable("editGamerule.default", new Object[] { Component.literal(gameRule.serialize(gameRule.defaultValue())) }).withStyle(ChatFormatting.GRAY);
              if (optionalDescription.isPresent()) {
                ImmutableList.Builder<FormattedCharSequence> result = ImmutableList.builder().add(actualName.getVisualOrderText());
                Objects.requireNonNull(result);
                AbstractGameRulesScreen.this.font.split(optionalDescription.get(), 150).forEach(result::add);
                immutableList = result.add(defaultValue.getVisualOrderText()).build();
                narration = optionalDescription.get().getString() + "\n" + optionalDescription.get().getString();
              } else {
                immutableList = ImmutableList.of(actualName.getVisualOrderText(), defaultValue.getVisualOrderText());
                narration = defaultValue.getString();
              } 
              entries.computeIfAbsent(gameRule.category(), k -> Maps.newHashMap()).put(gameRule, factory.create(readableName, (List<FormattedCharSequence>)immutableList, narration, gameRule));
            }
          });
      entries.entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator.comparing(GameRuleCategory::getDescriptionId))).forEach(e -> {
            addEntry(new AbstractGameRulesScreen.CategoryRuleEntry(((GameRuleCategory)e.getKey()).label().withStyle(ChatFormatting.BOLD, ChatFormatting.YELLOW)));
            ((Map)e.getValue()).entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator.comparing(GameRule::getDescriptionId))).forEach(v -> addEntry((AbstractGameRulesScreen.RuleEntry)v.getValue()));
          });
    }
    
    private static boolean matchesFilter(String gameRuleId, String readableName, String categoryName, Optional<MutableComponent> optionalDescription, String lowerCaseFilter) {
      return (toLowerCaseMatchesFilter(gameRuleId, lowerCaseFilter) || 
        toLowerCaseMatchesFilter(readableName, lowerCaseFilter) || 
        toLowerCaseMatchesFilter(categoryName, lowerCaseFilter) || (Boolean)
        optionalDescription.map(description -> toLowerCaseMatchesFilter(description.getString(), lowerCaseFilter)).orElse(Boolean.valueOf(false)));
    }
    
    private static boolean toLowerCaseMatchesFilter(String gameRuleId, String lowerCaseFilter) {
      return gameRuleId.toLowerCase(Locale.ROOT).contains(lowerCaseFilter);
    }
    
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
      AbstractGameRulesScreen.RuleEntry hovered = getHovered();
      if (hovered != null && hovered.tooltip != null)
        graphics.setTooltipForNextFrame(hovered.tooltip, mouseX, mouseY); 
    }
  }
}
