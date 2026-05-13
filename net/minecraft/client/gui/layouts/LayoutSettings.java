package net.minecraft.client.gui.layouts;

public interface LayoutSettings {
  LayoutSettings padding(int paramInt);
  
  LayoutSettings padding(int paramInt1, int paramInt2);
  
  LayoutSettings padding(int paramInt1, int paramInt2, int paramInt3, int paramInt4);
  
  LayoutSettings paddingLeft(int paramInt);
  
  LayoutSettings paddingTop(int paramInt);
  
  LayoutSettings paddingRight(int paramInt);
  
  LayoutSettings paddingBottom(int paramInt);
  
  LayoutSettings paddingHorizontal(int paramInt);
  
  LayoutSettings paddingVertical(int paramInt);
  
  LayoutSettings align(float paramFloat1, float paramFloat2);
  
  LayoutSettings alignHorizontally(float paramFloat);
  
  LayoutSettings alignVertically(float paramFloat);
  
  default LayoutSettings alignHorizontallyLeft() {
    return alignHorizontally(0.0F);
  }
  
  default LayoutSettings alignHorizontallyCenter() {
    return alignHorizontally(0.5F);
  }
  
  default LayoutSettings alignHorizontallyRight() {
    return alignHorizontally(1.0F);
  }
  
  default LayoutSettings alignVerticallyTop() {
    return alignVertically(0.0F);
  }
  
  default LayoutSettings alignVerticallyMiddle() {
    return alignVertically(0.5F);
  }
  
  default LayoutSettings alignVerticallyBottom() {
    return alignVertically(1.0F);
  }
  
  LayoutSettings copy();
  
  LayoutSettingsImpl getExposed();
  
  static LayoutSettings defaults() {
    return new LayoutSettingsImpl();
  }
  
  public static class LayoutSettingsImpl implements LayoutSettings {
    public int paddingLeft;
    
    public int paddingTop;
    
    public int paddingRight;
    
    public int paddingBottom;
    
    public float xAlignment;
    
    public float yAlignment;
    
    public LayoutSettingsImpl() {}
    
    public LayoutSettingsImpl(LayoutSettingsImpl copy) {
      this.paddingLeft = copy.paddingLeft;
      this.paddingTop = copy.paddingTop;
      this.paddingRight = copy.paddingRight;
      this.paddingBottom = copy.paddingBottom;
      this.xAlignment = copy.xAlignment;
      this.yAlignment = copy.yAlignment;
    }
    
    public LayoutSettingsImpl padding(int padding) {
      return padding(padding, padding);
    }
    
    public LayoutSettingsImpl padding(int horizontal, int vertical) {
      return paddingHorizontal(horizontal).paddingVertical(vertical);
    }
    
    public LayoutSettingsImpl padding(int left, int top, int right, int bottom) {
      return paddingLeft(left)
        .paddingRight(right)
        .paddingTop(top)
        .paddingBottom(bottom);
    }
    
    public LayoutSettingsImpl paddingLeft(int padding) {
      this.paddingLeft = padding;
      return this;
    }
    
    public LayoutSettingsImpl paddingTop(int padding) {
      this.paddingTop = padding;
      return this;
    }
    
    public LayoutSettingsImpl paddingRight(int padding) {
      this.paddingRight = padding;
      return this;
    }
    
    public LayoutSettingsImpl paddingBottom(int padding) {
      this.paddingBottom = padding;
      return this;
    }
    
    public LayoutSettingsImpl paddingHorizontal(int padding) {
      return paddingLeft(padding).paddingRight(padding);
    }
    
    public LayoutSettingsImpl paddingVertical(int padding) {
      return paddingTop(padding).paddingBottom(padding);
    }
    
    public LayoutSettingsImpl align(float xAlignment, float yAlignment) {
      this.xAlignment = xAlignment;
      this.yAlignment = yAlignment;
      return this;
    }
    
    public LayoutSettingsImpl alignHorizontally(float xAlignment) {
      this.xAlignment = xAlignment;
      return this;
    }
    
    public LayoutSettingsImpl alignVertically(float yAlignment) {
      this.yAlignment = yAlignment;
      return this;
    }
    
    public LayoutSettingsImpl copy() {
      return new LayoutSettingsImpl(this);
    }
    
    public LayoutSettingsImpl getExposed() {
      return this;
    }
  }
}
