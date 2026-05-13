package net.minecraft.client.gui.screens.dialog;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.body.DialogBodyHandlers;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.Input;
import net.minecraft.server.dialog.body.DialogBody;
import org.apache.commons.lang3.mutable.MutableObject;

public abstract class DialogScreen<T extends Dialog> extends Screen {
  public static final Component DISCONNECT = Component.translatable("menu.custom_screen_info.disconnect");
  
  private static final int WARNING_BUTTON_SIZE = 20;
  
  private static final WidgetSprites WARNING_BUTTON_SPRITES = new WidgetSprites(
      Identifier.withDefaultNamespace("dialog/warning_button"), 
      Identifier.withDefaultNamespace("dialog/warning_button_disabled"), 
      Identifier.withDefaultNamespace("dialog/warning_button_highlighted"));
  
  private final T dialog;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final Screen previousScreen;
  
  private ScrollableLayout bodyScroll;
  
  private Button warningButton;
  
  private final DialogConnectionAccess connectionAccess;
  
  private Supplier<Optional<ClickEvent>> onClose = DialogControlSet.EMPTY_ACTION;
  
  public DialogScreen(Screen previousScreen, T dialog, DialogConnectionAccess connectionAccess) {
    super(dialog.common().title());
    this.dialog = dialog;
    this.previousScreen = previousScreen;
    this.connectionAccess = connectionAccess;
  }
  
  protected final void init() {
    super.init();
    this.warningButton = createWarningButton();
    this.warningButton.setTabOrderGroup(-10);
    DialogControlSet controlSet = new DialogControlSet(this);
    LinearLayout body = LinearLayout.vertical().spacing(10);
    body.defaultCellSetting().alignHorizontallyCenter();
    this.layout.addToHeader(createTitleWithWarningButton());
    for (DialogBody dialogBody : this.dialog.common().body()) {
      LayoutElement bodyElement = DialogBodyHandlers.createBodyElement(this, dialogBody);
      if (bodyElement != null)
        body.addChild(bodyElement); 
    } 
    for (Input input : this.dialog.common().inputs()) {
      Objects.requireNonNull(body);
      controlSet.addInput(input, body::addChild);
    } 
    populateBodyElements(body, controlSet, this.dialog, this.connectionAccess);
    this.bodyScroll = new ScrollableLayout(this.minecraft, body, this.layout.getContentHeight());
    this.layout.addToContents(this.bodyScroll);
    updateHeaderAndFooter(this.layout, controlSet, this.dialog, this.connectionAccess);
    this.onClose = controlSet.bindAction(this.dialog.onCancel());
    this.layout.visitWidgets(widget -> {
          if (widget != this.warningButton)
            addRenderableWidget(widget); 
        });
    addRenderableWidget(this.warningButton);
    repositionElements();
  }
  
  protected void populateBodyElements(LinearLayout layout, DialogControlSet controlSet, T dialog, DialogConnectionAccess connectionAccess) {}
  
  protected void updateHeaderAndFooter(HeaderAndFooterLayout layout, DialogControlSet controlSet, T dialog, DialogConnectionAccess connectionAccess) {}
  
  protected void repositionElements() {
    this.bodyScroll.arrangeElements();
    this.bodyScroll.setMaxHeight(this.layout.getContentHeight());
    this.layout.arrangeElements();
    makeSureWarningButtonIsInBounds();
  }
  
  protected LayoutElement createTitleWithWarningButton() {
    LinearLayout layout = LinearLayout.horizontal().spacing(10);
    layout.defaultCellSetting().alignHorizontallyCenter().alignVerticallyMiddle();
    layout.addChild(new StringWidget(this.title, this.font));
    layout.addChild(this.warningButton);
    return layout;
  }
  
  protected void makeSureWarningButtonIsInBounds() {
    int x = this.warningButton.getX();
    int y = this.warningButton.getY();
    if (x < 0 || y < 0 || x > this.width - 20 || y > this.height - 20) {
      this.warningButton.setX(Math.max(0, this.width - 40));
      this.warningButton.setY(Math.min(5, this.height));
    } 
  }
  
  private Button createWarningButton() {
    ImageButton result = new ImageButton(0, 0, 20, 20, WARNING_BUTTON_SPRITES, paramButton -> 
        this.minecraft.gui.setScreen(WarningScreen.create(this.minecraft, this.connectionAccess, this)), 
        Component.translatable("menu.custom_screen_info.button_narration"));
    result.setTooltip(Tooltip.create(Component.translatable("menu.custom_screen_info.tooltip")));
    return result;
  }
  
  public boolean isPauseScreen() {
    return this.dialog.common().pause();
  }
  
  public boolean shouldCloseOnEsc() {
    return this.dialog.common().canCloseWithEscape();
  }
  
  public void onClose() {
    runAction(this.onClose.get(), DialogAction.CLOSE);
  }
  
  public void runAction(Optional<ClickEvent> closeAction) {
    runAction(closeAction, this.dialog.common().afterAction());
  }
  
  public void runAction(Optional<ClickEvent> closeAction, DialogAction afterAction) {
    switch (afterAction) {
      default:
        throw new MatchException(null, null);
      case NONE:
      
      case CLOSE:
      
      case WAIT_FOR_RESPONSE:
        break;
    } 
    Screen screenToActivate = new WaitingForResponseScreen(this.previousScreen);
    if (closeAction.isPresent()) {
      handleDialogClickEvent(closeAction.get(), screenToActivate);
    } else {
      this.minecraft.gui.setScreen(screenToActivate);
    } 
  }
  
  private void handleDialogClickEvent(ClickEvent event, Screen activeScreen) {
    assert false : "Decompilation failed at line #180 -> offsets [0]";
    assert false : "Decompilation failed at line #181 -> offsets [44]";
    assert false : "Decompilation failed at line #182 -> offsets [61]";
    assert false : "Decompilation failed at line #183 -> offsets [79]";
    assert false : "Decompilation failed at line #184 -> offsets [103, 154]";
    assert false : "Decompilation failed at line #185 -> offsets [109]";
    assert false : "Decompilation failed at line #186 -> offsets [128]";
    assert false : "Decompilation failed at line #187 -> offsets [139]";
    assert false : "Decompilation failed at line #188 -> offsets [142]";
    assert false : "Decompilation failed at line #190 -> offsets [168]";
  }
  
  public Screen previousScreen() {
    return this.previousScreen;
  }
  
  protected static LayoutElement packControlsIntoColumns(List<? extends LayoutElement> controls, int columns) {
    GridLayout gridLayout = new GridLayout();
    gridLayout.defaultCellSetting().alignHorizontallyCenter();
    gridLayout.columnSpacing(2).rowSpacing(2);
    int count = controls.size();
    int lastFullRow = count / columns;
    int countInFullRows = lastFullRow * columns;
    for (int i = 0; i < countInFullRows; i++)
      gridLayout.addChild(controls.get(i), i / columns, i % columns); 
    if (count != countInFullRows) {
      LinearLayout lastRow = LinearLayout.horizontal().spacing(2);
      lastRow.defaultCellSetting().alignHorizontallyCenter();
      for (int j = countInFullRows; j < count; j++)
        lastRow.addChild(controls.get(j)); 
      gridLayout.addChild(lastRow, lastFullRow, 0, 1, columns);
    } 
    return gridLayout;
  }
  
  public static class WarningScreen extends ConfirmScreen {
    private final MutableObject<Screen> returnScreen;
    
    public static Screen create(Minecraft minecraft, DialogConnectionAccess connectionAccess, Screen returnScreen) {
      return new WarningScreen(minecraft, connectionAccess, new MutableObject<>(returnScreen));
    }
    
    private WarningScreen(Minecraft minecraft, DialogConnectionAccess connectionAccess, MutableObject<Screen> returnScreen) {
      super(disconnect -> {
            if (disconnect) {
              connectionAccess.disconnect(DialogScreen.DISCONNECT);
            } else {
              minecraft.gui.setScreen(returnScreen.get());
            } 
          }, Component.translatable("menu.custom_screen_info.title"), 
          Component.translatable("menu.custom_screen_info.contents"), 
          CommonComponents.disconnectButtonLabel(minecraft.isLocalServer()), CommonComponents.GUI_BACK);
      this.returnScreen = returnScreen;
    }
    
    public Screen returnScreen() {
      return this.returnScreen.get();
    }
    
    public void updateReturnScreen(Screen newReturnScreen) {
      this.returnScreen.setValue(newReturnScreen);
    }
  }
}
