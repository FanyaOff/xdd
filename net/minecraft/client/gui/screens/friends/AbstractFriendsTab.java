package net.minecraft.client.gui.screens.friends;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LayoutElement;

public abstract class AbstractFriendsTab implements Tab {
  static final int PADDING_SIDES = 8;
  
  static final int SPACING = 8;
  
  protected final int width;
  
  protected int height;
  
  public AbstractFriendsTab(int width, int height) {
    this.width = width;
    this.height = height;
  }
  
  final void disable() {
    entriesContainer().visitWidgets(widget -> {
          if (widget instanceof AbstractFriendsEntryContainerWidget) {
            AbstractFriendsEntryContainerWidget entry = (AbstractFriendsEntryContainerWidget)widget;
            entry.disable();
          } 
        });
  }
  
  void setHeight(int height) {
    this.height = height;
    rearrangeElements();
  }
  
  FrameLayout createCenteredFrame(LayoutElement child, int frameWidth, int frameHeight) {
    FrameLayout frameLayout = new FrameLayout(frameWidth, frameHeight);
    frameLayout.defaultChildLayoutSetting().alignHorizontallyCenter().alignVerticallyMiddle();
    frameLayout.addChild(child);
    return frameLayout;
  }
  
  abstract void rearrangeElements();
  
  protected abstract Layout entriesContainer();
}
