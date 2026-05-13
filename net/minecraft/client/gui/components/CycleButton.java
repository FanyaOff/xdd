package net.minecraft.client.gui.components;

import com.google.common.collect.ImmutableList;
import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class CycleButton<T> extends AbstractButton implements ResettableOptionWidget {
  public static final BooleanSupplier DEFAULT_ALT_LIST_SELECTOR = () -> Minecraft.getInstance().hasAltDown();
  
  private static final List<Boolean> BOOLEAN_OPTIONS = (List<Boolean>)ImmutableList.of(Boolean.TRUE, Boolean.FALSE);
  
  private final Supplier<T> defaultValueSupplier;
  
  private final Component name;
  
  private int index;
  
  private T value;
  
  private final ValueListSupplier<T> values;
  
  private final Function<T, Component> valueStringifier;
  
  private final Function<CycleButton<T>, MutableComponent> narrationProvider;
  
  private final OnValueChange<T> onValueChange;
  
  private final DisplayState displayState;
  
  private final OptionInstance.TooltipSupplier<T> tooltipSupplier;
  
  private final SpriteSupplier<T> spriteSupplier;
  
  private CycleButton(int x, int y, int width, int height, Component message, Component name, int index, T value, Supplier<T> defaultValueSupplier, ValueListSupplier<T> values, Function<T, Component> valueStringifier, Function<CycleButton<T>, MutableComponent> narrationProvider, OnValueChange<T> onValueChange, OptionInstance.TooltipSupplier<T> tooltipSupplier, DisplayState displayState, SpriteSupplier<T> spriteSupplier) {
    super(x, y, width, height, message);
    this.name = name;
    this.index = index;
    this.defaultValueSupplier = defaultValueSupplier;
    this.value = value;
    this.values = values;
    this.valueStringifier = valueStringifier;
    this.narrationProvider = narrationProvider;
    this.onValueChange = onValueChange;
    this.displayState = displayState;
    this.tooltipSupplier = tooltipSupplier;
    this.spriteSupplier = spriteSupplier;
    updateTooltip();
  }
  
  protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    Identifier sprite = this.spriteSupplier.apply(this, getValue());
    if (sprite != null) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getX(), getY(), getWidth(), getHeight());
    } else {
      extractDefaultSprite(graphics);
    } 
    if (this.displayState != DisplayState.HIDE)
      extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE)); 
  }
  
  private void updateTooltip() {
    setTooltip(this.tooltipSupplier.apply(this.value));
  }
  
  public void onPress(InputWithModifiers input) {
    if (input.hasShiftDown()) {
      cycleValue(-1);
    } else {
      cycleValue(1);
    } 
  }
  
  private void cycleValue(int delta) {
    List<T> list = this.values.getSelectedList();
    this.index = Mth.positiveModulo(this.index + delta, list.size());
    T newValue = list.get(this.index);
    updateValue(newValue);
    this.onValueChange.onValueChange(this, newValue);
  }
  
  private T getCycledValue(int delta) {
    List<T> list = this.values.getSelectedList();
    return list.get(Mth.positiveModulo(this.index + delta, list.size()));
  }
  
  public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
    if (scrollY > 0.0D) {
      cycleValue(-1);
    } else if (scrollY < 0.0D) {
      cycleValue(1);
    } 
    return true;
  }
  
  public void setValue(T newValue) {
    List<T> list = this.values.getSelectedList();
    int newIndex = list.indexOf(newValue);
    if (newIndex != -1)
      this.index = newIndex; 
    updateValue(newValue);
  }
  
  public void resetValue() {
    setValue(this.defaultValueSupplier.get());
  }
  
  private void updateValue(T newValue) {
    Component newMessage = createLabelForValue(newValue);
    setMessage(newMessage);
    this.value = newValue;
    updateTooltip();
  }
  
  private Component createLabelForValue(T newValue) {
    return (this.displayState == DisplayState.VALUE) ? this.valueStringifier.apply(newValue) : createFullName(newValue);
  }
  
  private MutableComponent createFullName(T newValue) {
    return CommonComponents.optionNameValue(this.name, this.valueStringifier.apply(newValue));
  }
  
  public T getValue() {
    return this.value;
  }
  
  protected MutableComponent createNarrationMessage() {
    return this.narrationProvider.apply(this);
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, createNarrationMessage());
    if (this.active) {
      T nextValue = getCycledValue(1);
      Component nextValueText = createLabelForValue(nextValue);
      if (isFocused()) {
        output.add(NarratedElementType.USAGE, Component.translatable("narration.cycle_button.usage.focused", new Object[] { nextValueText }));
      } else {
        output.add(NarratedElementType.USAGE, Component.translatable("narration.cycle_button.usage.hovered", new Object[] { nextValueText }));
      } 
    } 
  }
  
  public MutableComponent createDefaultNarrationMessage() {
    return wrapDefaultNarrationMessage((this.displayState == DisplayState.VALUE) ? createFullName(this.value) : getMessage());
  }
  
  public static <T> Builder<T> builder(Function<T, Component> valueStringifier, Supplier<T> defaultValueSupplier) {
    return new Builder<>(valueStringifier, defaultValueSupplier);
  }
  
  public static <T> Builder<T> builder(Function<T, Component> valueStringifier, T defaultValue) {
    return new Builder<>(valueStringifier, () -> defaultValue);
  }
  
  public static Builder<Boolean> booleanBuilder(Component trueText, Component falseText, boolean defaultValue) {
    return new Builder<Boolean>(b -> (b == Boolean.TRUE) ? trueText : falseText, () -> defaultValue).withValues(BOOLEAN_OPTIONS);
  }
  
  public static Builder<Boolean> onOffBuilder(boolean initialValue) {
    return new Builder<Boolean>(b -> (b == Boolean.TRUE) ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF, () -> initialValue).withValues(BOOLEAN_OPTIONS);
  }
  
  public static class Builder<T> {
    private final Supplier<T> defaultValueSupplier;
    
    private final Function<T, Component> valueStringifier;
    
    private OptionInstance.TooltipSupplier<T> tooltipSupplier = value -> null;
    
    private CycleButton.SpriteSupplier<T> spriteSupplier = (button, value) -> null;
    
    private Function<CycleButton<T>, MutableComponent> narrationProvider = CycleButton::createDefaultNarrationMessage;
    
    private CycleButton.ValueListSupplier<T> values = CycleButton.ValueListSupplier.create((Collection<T>)ImmutableList.of());
    
    private CycleButton.DisplayState displayState = CycleButton.DisplayState.NAME_AND_VALUE;
    
    public Builder(Function<T, Component> valueStringifier, Supplier<T> defaultValueSupplier) {
      this.valueStringifier = valueStringifier;
      this.defaultValueSupplier = defaultValueSupplier;
    }
    
    public Builder<T> withValues(Collection<T> values) {
      return withValues(CycleButton.ValueListSupplier.create(values));
    }
    
    @SafeVarargs
    public final Builder<T> withValues(T... values) {
      return withValues((Collection<T>)ImmutableList.copyOf(values));
    }
    
    public Builder<T> withValues(List<T> values, List<T> altValues) {
      return withValues(CycleButton.ValueListSupplier.create(CycleButton.DEFAULT_ALT_LIST_SELECTOR, values, altValues));
    }
    
    public Builder<T> withValues(BooleanSupplier altCondition, List<T> values, List<T> altValues) {
      return withValues(CycleButton.ValueListSupplier.create(altCondition, values, altValues));
    }
    
    public Builder<T> withValues(CycleButton.ValueListSupplier<T> valueListSupplier) {
      this.values = valueListSupplier;
      return this;
    }
    
    public Builder<T> withTooltip(OptionInstance.TooltipSupplier<T> tooltipSupplier) {
      this.tooltipSupplier = tooltipSupplier;
      return this;
    }
    
    public Builder<T> withCustomNarration(Function<CycleButton<T>, MutableComponent> narrationProvider) {
      this.narrationProvider = narrationProvider;
      return this;
    }
    
    public Builder<T> withSprite(CycleButton.SpriteSupplier<T> spriteSupplier) {
      this.spriteSupplier = spriteSupplier;
      return this;
    }
    
    public Builder<T> displayState(CycleButton.DisplayState state) {
      this.displayState = state;
      return this;
    }
    
    public Builder<T> displayOnlyValue() {
      return displayState(CycleButton.DisplayState.VALUE);
    }
    
    public CycleButton<T> create(Component name, CycleButton.OnValueChange<T> valueChangeListener) {
      return create(0, 0, 150, 20, name, valueChangeListener);
    }
    
    public CycleButton<T> create(int x, int y, int width, int height, Component name) {
      return create(x, y, width, height, name, (button, value) -> {
          
          });
    }
    
    public CycleButton<T> create(int x, int y, int width, int height, Component name, CycleButton.OnValueChange<T> valueChangeListener) {
      List<T> values = this.values.getDefaultList();
      if (values.isEmpty())
        throw new IllegalStateException("No values for cycle button"); 
      T initialValue = this.defaultValueSupplier.get();
      int initialIndex = values.indexOf(initialValue);
      Component valueText = this.valueStringifier.apply(initialValue);
      Component initialTitle = (this.displayState == CycleButton.DisplayState.VALUE) ? valueText : CommonComponents.optionNameValue(name, valueText);
      return new CycleButton<>(x, y, width, height, initialTitle, name, initialIndex, initialValue, this.defaultValueSupplier, this.values, this.valueStringifier, this.narrationProvider, valueChangeListener, this.tooltipSupplier, this.displayState, this.spriteSupplier);
    }
  }
  
  public static interface ValueListSupplier<T> {
    List<T> getSelectedList();
    
    List<T> getDefaultList();
    
    static <T> ValueListSupplier<T> create(Collection<T> values) {
      final ImmutableList copy = ImmutableList.copyOf(values);
      return new ValueListSupplier<>() {
          public List<T> getSelectedList() {
            return (List<T>)copy;
          }
          
          public List<T> getDefaultList() {
            return (List<T>)copy;
          }
        };
    }
    
    static <T> ValueListSupplier<T> create(final BooleanSupplier altSelector, List<T> defaultList, List<T> altList) {
      final ImmutableList defaultCopy = ImmutableList.copyOf(defaultList);
      final ImmutableList altCopy = ImmutableList.copyOf(altList);
      return new ValueListSupplier<>() {
          public List<T> getSelectedList() {
            return altSelector.getAsBoolean() ? altCopy : defaultCopy;
          }
          
          public List<T> getDefaultList() {
            return defaultCopy;
          }
        };
    }
  }
  
  class null implements ValueListSupplier<T> {
    public List<T> getSelectedList() {
      return (List<T>)copy;
    }
    
    public List<T> getDefaultList() {
      return (List<T>)copy;
    }
  }
  
  class null implements ValueListSupplier<T> {
    public List<T> getSelectedList() {
      return altSelector.getAsBoolean() ? altCopy : defaultCopy;
    }
    
    public List<T> getDefaultList() {
      return defaultCopy;
    }
  }
  
  public enum DisplayState {
    NAME_AND_VALUE, VALUE, HIDE;
  }
  
  @FunctionalInterface
  public static interface OnValueChange<T> {
    void onValueChange(CycleButton<T> param1CycleButton, T param1T);
  }
  
  @FunctionalInterface
  public static interface SpriteSupplier<T> {
    Identifier apply(CycleButton<T> param1CycleButton, T param1T);
  }
}
