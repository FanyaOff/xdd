package net.minecraft.server.packs.repository;

import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public interface PackSource {
  public static final UnaryOperator<Component> NO_DECORATION = UnaryOperator.identity();
  
  public static final PackSource DEFAULT = create(NO_DECORATION, true);
  
  public static final PackSource BUILT_IN = create(decorateWithSource("pack.source.builtin"), true);
  
  public static final PackSource FEATURE = create(decorateWithSource("pack.source.feature"), false);
  
  public static final PackSource WORLD = create(decorateWithSource("pack.source.world"), true);
  
  public static final PackSource SERVER = create(decorateWithSource("pack.source.server"), true);
  
  Component decorate(Component paramComponent);
  
  boolean shouldAddAutomatically();
  
  static PackSource create(final UnaryOperator<Component> decorator, final boolean addAutomatically) {
    return new PackSource() {
        public Component decorate(Component packDescription) {
          return (Component)decorator.apply(packDescription);
        }
        
        public boolean shouldAddAutomatically() {
          return addAutomatically;
        }
      };
  }
  
  private static UnaryOperator<Component> decorateWithSource(String descriptionId) {
    Component description = Component.translatable(descriptionId);
    return packDescription -> Component.translatable("pack.nameAndSource", new Object[] { packDescription, description }).withStyle(ChatFormatting.GRAY);
  }
}
