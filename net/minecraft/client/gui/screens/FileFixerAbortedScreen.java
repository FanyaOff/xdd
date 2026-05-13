package net.minecraft.client.gui.screens;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonLinks;

public class FileFixerAbortedScreen extends Screen {
  protected final LinearLayout layout = LinearLayout.vertical().spacing(8);
  
  private final Component message;
  
  protected Button backButton;
  
  protected Button reportBugButton;
  
  protected final Runnable callback;
  
  public FileFixerAbortedScreen(Runnable callback, Component message) {
    super(Component.translatable("upgradeWorld.aborted.title"));
    this.callback = callback;
    this.message = message;
  }
  
  public Component getNarrationMessage() {
    return CommonComponents.joinForNarration(super.getNarrationMessage(), this.message);
  }
  
  protected void init() {
    super.init();
    this.layout.defaultCellSetting().alignHorizontallyCenter();
    this.layout.addChild(new StringWidget(this.title, this.font));
    this.layout.addChild(new MultiLineTextWidget(this.message, this.font).setMaxWidth(this.width - 50).setMaxRows(15).setCentered(true));
    LinearLayout buttonLayout = this.layout.<LinearLayout>addChild(LinearLayout.horizontal().spacing(4));
    buttonLayout.defaultCellSetting().paddingTop(16);
    addButtons(buttonLayout);
    this.layout.visitWidgets(this::addRenderableWidget);
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    FrameLayout.centerInRectangle(this.layout, getRectangle());
  }
  
  protected void addButtons(LinearLayout buttonLayout) {
    this.backButton = buttonLayout.<Button>addChild(Button.builder(CommonComponents.GUI_BACK, paramButton -> this.callback.run()).build());
    this.reportBugButton = buttonLayout.<Button>addChild(Button.builder(Component.translatable("upgradeWorld.aborted.reportBug"), ConfirmLinkScreen.confirmLink(this, CommonLinks.SNAPSHOT_BUGS_FEEDBACK, true)).build());
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (event.isEscape()) {
      this.callback.run();
      return true;
    } 
    return super.keyPressed(event);
  }
}
