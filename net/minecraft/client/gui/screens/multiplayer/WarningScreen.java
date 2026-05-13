package net.minecraft.client.gui.screens.multiplayer;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class WarningScreen extends Screen {
  private static final int MESSAGE_PADDING = 100;
  
  private final Component message;
  
  private final Component check;
  
  private final Component narration;
  
  protected Checkbox stopShowing;
  
  private FittingMultiLineTextWidget messageWidget;
  
  private final FrameLayout layout;
  
  protected WarningScreen(Component title, Component message, Component narration) {
    this(title, message, null, narration);
  }
  
  protected WarningScreen(Component title, Component message, Component check, Component narration) {
    super(title);
    this.message = message;
    this.check = check;
    this.narration = narration;
    this.layout = new FrameLayout(0, 0, this.width, this.height);
  }
  
  protected void init() {
    LinearLayout content = this.layout.<LinearLayout>addChild(LinearLayout.vertical().spacing(8));
    content.defaultCellSetting().alignHorizontallyCenter();
    content.addChild(new StringWidget(getTitle(), this.font));
    this.messageWidget = content.<FittingMultiLineTextWidget>addChild(new FittingMultiLineTextWidget(0, 0, this.width - 100, this.height - 100, this.message, this.font), s -> s.padding(12));
    LinearLayout footer = content.<LinearLayout>addChild(LinearLayout.vertical().spacing(8));
    footer.defaultCellSetting().alignHorizontallyCenter();
    if (this.check != null)
      this.stopShowing = footer.<Checkbox>addChild(Checkbox.builder(this.check, this.font).build()); 
    footer.addChild(addFooterButtons());
    WarningScreen warningScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    if (this.messageWidget != null) {
      this.messageWidget.setWidth(this.width - 100);
      this.messageWidget.setHeight(this.height - 100);
      this.messageWidget.minimizeHeight();
    } 
    this.layout.arrangeElements();
    FrameLayout.centerInRectangle(this.layout, getRectangle());
  }
  
  public Component getNarrationMessage() {
    return this.narration;
  }
  
  protected abstract Layout addFooterButtons();
}
