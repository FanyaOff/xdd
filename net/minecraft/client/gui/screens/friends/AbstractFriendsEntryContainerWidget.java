package net.minecraft.client.gui.screens.friends;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.PlayerSkin;

abstract class AbstractFriendsEntryContainerWidget extends AbstractContainerWidget {
  static final int SPRITE_TEXTURE_SIZE = 18;
  
  static final int BUTTON_SIZE = 20;
  
  static final int FACE_SIZE = 24;
  
  static final int PADDING = 4;
  
  private static final int WINDOW_MARGIN = 8;
  
  protected final Minecraft minecraft;
  
  protected final FriendsOverlayScreen screen;
  
  protected final PlayerFaceWidget playerFaceWidget;
  
  protected final StringWidget nameWidget;
  
  protected final String playerName;
  
  protected final boolean showingStatus;
  
  private final List<AbstractWidget> children = new ArrayList<>();
  
  public AbstractFriendsEntryContainerWidget(Minecraft minecraft, FriendsOverlayScreen screen, int x, int y, int width, int height, PlayerSocialManager.PlayerData playerData, PlayerSkin playerSkin) {
    this(minecraft, screen, x, y, width, height, playerData, playerSkin, false);
  }
  
  public AbstractFriendsEntryContainerWidget(Minecraft minecraft, FriendsOverlayScreen screen, int x, int y, int width, int height, PlayerSocialManager.PlayerData playerData, PlayerSkin playerSkin, boolean showingStatus) {
    super(x, y, width, height, Component.empty());
    this.minecraft = minecraft;
    this.screen = screen;
    this.playerName = playerData.name();
    this.playerFaceWidget = new PlayerFaceWidget(24, playerSkin);
    this.nameWidget = new StringWidget(Component.literal(this.playerName), minecraft.font);
    addChild(this.playerFaceWidget);
    addChild(this.nameWidget);
    this.showingStatus = showingStatus;
  }
  
  static Button.CreateNarration getSpriteIconNarration(Component actionDescription) {
    return paramSupplier -> Component.translatable("narrator.select", new Object[] { actionDescription });
  }
  
  protected void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, this.nameWidget.getMessage());
    GuiEventListener focusedChild = getFocused();
    if (focusedChild instanceof AbstractWidget) {
      AbstractWidget focusedWidget = (AbstractWidget)focusedChild;
      focusedWidget.updateNarration(output.nest());
    } else {
      output.add(NarratedElementType.USAGE, getEntryNarration());
    } 
  }
  
  public Collection<? extends NarratableEntry> getNarratables() {
    List<NarratableEntry> narratables = new ArrayList<>(this.children.size() + 1);
    narratables.addAll(this.children);
    narratables.add(this);
    return narratables;
  }
  
  protected final void addChild(AbstractWidget child) {
    this.children.add(child);
  }
  
  public List<? extends GuiEventListener> children() {
    return this.children;
  }
  
  protected int contentHeight() {
    return this.height;
  }
  
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (this.minecraft.options.highContrast().get())
      graphics.fill(getX() + 4, getY(), getX() + getWidth() + 4, getY() + getHeight(), -16777216); 
    this.playerFaceWidget.setPosition(getX() + 8, getY() + (getHeight() - this.playerFaceWidget.getHeight()) / 2);
    this.playerFaceWidget.extractRenderState(graphics, mouseX, mouseY, a);
    int nameY = getY() + getHeight() / (this.showingStatus ? 3 : 2) - this.nameWidget.getHeight() / 2;
    this.nameWidget.setPosition(this.playerFaceWidget.getRight() + 4, nameY);
    this.nameWidget.extractRenderState(graphics, mouseX, mouseY, a);
  }
  
  abstract void disable();
  
  protected abstract Component getEntryNarration();
}
