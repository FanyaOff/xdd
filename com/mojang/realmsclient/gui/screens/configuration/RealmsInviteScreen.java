package com.mojang.realmsclient.gui.screens.configuration;

import com.mojang.realmsclient.dto.PlayerInfo;
import com.mojang.realmsclient.dto.RealmsServer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.layouts.CommonLayouts;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.realms.RealmsScreen;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;

public class RealmsInviteScreen extends RealmsScreen {
  private static final Component TITLE = Component.translatable("mco.configure.world.buttons.invite");
  
  private static final Component NAME_LABEL = Component.translatable("mco.configure.world.invite.profile.name").withColor(-6250336);
  
  private static final Component INVITING_PLAYER_TEXT = Component.translatable("mco.configure.world.players.inviting").withColor(-6250336);
  
  private static final Component NO_SUCH_PLAYER_ERROR_TEXT = Component.translatable("mco.configure.world.players.error").withColor(-65536);
  
  private static final Component DUPLICATE_PLAYER_TEXT = Component.translatable("mco.configure.world.players.invite.duplicate").withColor(-65536);
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private EditBox profileName;
  
  private Button inviteButton;
  
  private final RealmsServer serverData;
  
  private final RealmsConfigureWorldScreen configureScreen;
  
  private Component message;
  
  public RealmsInviteScreen(RealmsConfigureWorldScreen configureScreen, RealmsServer serverData) {
    super(TITLE);
    this.configureScreen = configureScreen;
    this.serverData = serverData;
  }
  
  public void init() {
    this.layout.addTitleHeader(TITLE, this.font);
    LinearLayout content = this.layout.<LinearLayout>addToContents(LinearLayout.vertical().spacing(8));
    this.profileName = new EditBox(this.minecraft.font, 200, 20, Component.translatable("mco.configure.world.invite.profile.name"));
    content.addChild(CommonLayouts.labeledElement(this.font, this.profileName, NAME_LABEL));
    this.inviteButton = content.<Button>addChild(Button.builder(TITLE, button -> onInvite()).width(200).build());
    this.layout.addToFooter(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).width(200).build());
    RealmsInviteScreen realmsInviteScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
  }
  
  protected void setInitialFocus() {
    if (this.profileName != null)
      setInitialFocus(this.profileName); 
  }
  
  private void onInvite() {
    if (this.inviteButton == null || this.profileName == null)
      return; 
    if (StringUtil.isBlank(this.profileName.getValue())) {
      showMessage(NO_SUCH_PLAYER_ERROR_TEXT);
      return;
    } 
    if (this.serverData.players.stream().anyMatch(player -> player.name.equalsIgnoreCase(this.profileName.getValue()))) {
      showMessage(DUPLICATE_PLAYER_TEXT);
      return;
    } 
    long serverId = this.serverData.id;
    String name = this.profileName.getValue().trim();
    this.inviteButton.active = false;
    this.profileName.setEditable(false);
    showMessage(INVITING_PLAYER_TEXT);
    CompletableFuture.supplyAsync(() -> this.configureScreen.invitePlayer(serverId, name), Util.ioPool())
      .thenAcceptAsync(success -> {
          if (success) {
            this.minecraft.gui.setScreen(this.configureScreen);
          } else {
            showMessage(NO_SUCH_PLAYER_ERROR_TEXT);
          } 
          this.profileName.setEditable(true);
          this.inviteButton.active = true;
        }, this.screenExecutor);
  }
  
  private void showMessage(Component message) {
    this.message = message;
    this.minecraft.getNarrator().saySystemNow(message);
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.configureScreen);
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int xm, int ym, float a) {
    super.extractRenderState(graphics, xm, ym, a);
    if (this.message != null && this.inviteButton != null)
      graphics.centeredText(this.font, this.message, this.width / 2, this.inviteButton.getY() + this.inviteButton.getHeight() + 8, -1); 
  }
}
