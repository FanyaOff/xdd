package net.minecraft.client.gui.screens.options;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

public class UnsupportedGraphicsWarningScreen extends Screen {
  private static final int BUTTON_PADDING = 20;
  
  private static final int BUTTON_MARGIN = 5;
  
  private static final int BUTTON_HEIGHT = 20;
  
  private final Component narrationMessage;
  
  private final List<Component> message;
  
  private final ImmutableList<ButtonOption> buttonOptions;
  
  private MultiLineLabel messageLines = MultiLineLabel.EMPTY;
  
  private int contentTop;
  
  private int buttonWidth;
  
  protected UnsupportedGraphicsWarningScreen(Component title, List<Component> message, ImmutableList<ButtonOption> buttonOptions) {
    super(title);
    this.message = message;
    this.narrationMessage = CommonComponents.joinForNarration(title, ComponentUtils.formatList(message, CommonComponents.EMPTY));
    this.buttonOptions = buttonOptions;
  }
  
  public Component getNarrationMessage() {
    return this.narrationMessage;
  }
  
  public void init() {
    for (UnmodifiableIterator<ButtonOption> unmodifiableIterator1 = this.buttonOptions.iterator(); unmodifiableIterator1.hasNext(); ) {
      ButtonOption buttonOption = unmodifiableIterator1.next();
      this.buttonWidth = Math.max(this.buttonWidth, 20 + this.font.width(buttonOption.message) + 20);
    } 
    int buttonAdvance = 5 + this.buttonWidth + 5;
    int contentWidth = buttonAdvance * this.buttonOptions.size();
    this.messageLines = MultiLineLabel.create(this.font, contentWidth, this.message.<Component>toArray(new Component[0]));
    Objects.requireNonNull(this.font);
    int messageHeight = this.messageLines.getLineCount() * 9;
    this.contentTop = (int)((double)this.height / 2.0D - (double)messageHeight / 2.0D);
    Objects.requireNonNull(this.font);
    int buttonTop = this.contentTop + messageHeight + 9 * 2;
    int x = (int)((double)this.width / 2.0D - (double)contentWidth / 2.0D);
    for (UnmodifiableIterator<ButtonOption> unmodifiableIterator2 = this.buttonOptions.iterator(); unmodifiableIterator2.hasNext(); ) {
      ButtonOption buttonOption = unmodifiableIterator2.next();
      addRenderableWidget(Button.builder(buttonOption.message, buttonOption.onPress).bounds(x, buttonTop, this.buttonWidth, 20).build());
      x += buttonAdvance;
    } 
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    ActiveTextCollector textRenderer = graphics.textRenderer();
    Objects.requireNonNull(this.font);
    graphics.centeredText(this.font, this.title, this.width / 2, this.contentTop - 9 * 2, -1);
    Objects.requireNonNull(this.font);
    this.messageLines.visitLines(TextAlignment.CENTER, this.width / 2, this.contentTop, 9, textRenderer);
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  public static final class ButtonOption {
    private final Component message;
    
    private final Button.OnPress onPress;
    
    public ButtonOption(Component message, Button.OnPress onPress) {
      this.message = message;
      this.onPress = onPress;
    }
  }
}
