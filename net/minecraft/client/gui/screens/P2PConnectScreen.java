package net.minecraft.client.gui.screens;

import java.util.UUID;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class P2PConnectScreen extends Screen {
  private static final Component CONNECTING = Component.translatable("connect.p2p.establishing");
  
  private static final Component FAILURE_GENERIC = Component.translatable("connect.p2p.failed.generic");
  
  private static final Component FAILURE_TIMEOUT = Component.translatable("connect.p2p.failed.timeout");
  
  private static final Component FAILURE_UNREACHABLE = Component.translatable("connect.p2p.failed.unreachable");
  
  private static final Component FAILURE_SIGNALING = Component.translatable("connect.p2p.failed.signaling");
  
  private final Screen parent;
  
  private final String peerPmid;
  
  private Component status = CONNECTING;
  
  private boolean cancelled;
  
  private P2PConnectScreen(Screen parent, UUID peerPmid) {
    super(GameNarrator.NO_TITLE);
    this.parent = parent;
    this.peerPmid = peerPmid.toString();
  }
  
  public static void startConnecting(Screen parent, Minecraft minecraft, UUID peerPmid) {
    P2PConnectScreen screen = new P2PConnectScreen(parent, peerPmid);
    minecraft.prepareForMultiplayer();
    minecraft.gui.setScreen(screen);
    screen.connect(minecraft);
  }
  
  private void connect(Minecraft minecraft) {
    minecraft.p2pManager.joinPlayer(this.peerPmid).whenComplete((paramVoid, error) -> minecraft.execute(() -> {
            if (this.cancelled || minecraft.gui.screen() != this)
              return; 
            if (error != null) {
              minecraft.gui.setScreen(new DisconnectedScreen(this.parent, CommonComponents.CONNECT_FAILED, 

                    
                    reasonFor(error)));
              return;
            } 
            this.status = Component.translatable("connect.joining");
          }));
  }
  
  private static Component reasonFor(Throwable error) {
    assert false : "Decompilation failed at line #61 -> offsets [0]";
    assert false : "Decompilation failed at line #62 -> offsets [28]";
    assert false : "Decompilation failed at line #63 -> offsets [35]";
    assert false : "Decompilation failed at line #65 -> offsets [39]";
    assert false : "Decompilation failed at line #66 -> offsets [46]";
    assert false : "Decompilation failed at line #68 -> offsets [50]";
    assert false : "Decompilation failed at line #71 -> offsets [71]";
    assert false : "Decompilation failed at line #73 -> offsets [75]";
  }
  
  protected void init() {
    addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, paramButton -> {
            this.cancelled = true;
            this.minecraft.p2pManager.cancelOutgoingJoins();
            this.minecraft.gui.setScreen(this.parent);
          }).bounds(this.width / 2 - 100, this.height / 4 + 120 + 12, 200, 20).build());
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    graphics.centeredText(this.font, this.status, this.width / 2, this.height / 2 - 50, -1);
  }
}
