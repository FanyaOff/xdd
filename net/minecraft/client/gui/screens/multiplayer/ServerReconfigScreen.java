package net.minecraft.client.gui.screens.multiplayer;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class ServerReconfigScreen extends Screen {
  private static final int DISCONNECT_TIME = 600;
  
  private final Connection connection;
  
  private Button disconnectButton;
  
  private int delayTicker;
  
  private final LinearLayout layout = LinearLayout.vertical();
  
  public ServerReconfigScreen(Component title, Connection connection) {
    super(title);
    this.connection = connection;
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  protected void init() {
    this.layout.defaultCellSetting().alignHorizontallyCenter().padding(10);
    this.layout.addChild(new StringWidget(this.title, this.font));
    this.disconnectButton = this.layout.<Button>addChild(Button.builder(CommonComponents.GUI_DISCONNECT, b -> this.connection.disconnect(ConnectScreen.ABORT_CONNECTION)).build());
    this.disconnectButton.active = false;
    this.layout.arrangeElements();
    ServerReconfigScreen serverReconfigScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    FrameLayout.centerInRectangle(this.layout, getRectangle());
  }
  
  public void tick() {
    super.tick();
    this.delayTicker++;
    if (this.delayTicker == 600)
      this.disconnectButton.active = true; 
    if (this.connection.isConnected()) {
      this.connection.tick();
    } else {
      this.connection.handleDisconnection();
    } 
  }
}
