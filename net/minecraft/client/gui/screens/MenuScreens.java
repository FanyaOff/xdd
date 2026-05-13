package net.minecraft.client.gui.screens;

import com.google.common.collect.Maps;
import com.mojang.logging.LogUtils;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.slf4j.Logger;

public class MenuScreens {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static <T extends AbstractContainerMenu> void create(MenuType<T> type, Minecraft minecraft, int containerId, Component title) {
    ScreenConstructor<T, ?> constructor = getConstructor(type);
    if (constructor == null) {
      LOGGER.warn("Failed to create screen for menu type: {}", BuiltInRegistries.MENU.getKey(type));
      return;
    } 
    constructor.fromPacket(title, type, minecraft, containerId);
  }
  
  private static <T extends AbstractContainerMenu> ScreenConstructor<T, ?> getConstructor(MenuType<T> type) {
    return (ScreenConstructor<T, ?>)SCREENS.get(type);
  }
  
  private static interface ScreenConstructor<T extends AbstractContainerMenu, U extends Screen & MenuAccess<T>> {
    default void fromPacket(Component title, MenuType<T> type, Minecraft minecraft, int containerId) {
      U screen = create(type.create(containerId, minecraft.player.getInventory()), minecraft.player.getInventory(), title);
      minecraft.player.containerMenu = ((MenuAccess<AbstractContainerMenu>)screen).getMenu();
      minecraft.gui.setScreen((Screen)screen);
    }
    
    U create(T param1T, Inventory param1Inventory, Component param1Component);
  }
  
  private static final Map<MenuType<?>, ScreenConstructor<?, ?>> SCREENS = Maps.newHashMap();
  
  private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(MenuType<? extends M> type, ScreenConstructor<M, U> factory) {
    ScreenConstructor<?, ?> prev = SCREENS.put(type, factory);
    if (prev != null)
      throw new IllegalStateException("Duplicate registration for " + String.valueOf(BuiltInRegistries.MENU.getKey(type))); 
  }
  
  static {
    register(MenuType.GENERIC_9x1, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    register(MenuType.GENERIC_9x2, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    register(MenuType.GENERIC_9x3, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    register(MenuType.GENERIC_9x4, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    register(MenuType.GENERIC_9x5, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    register(MenuType.GENERIC_9x6, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
    register(MenuType.GENERIC_3x3, net.minecraft.client.gui.screens.inventory.DispenserScreen::new);
    register(MenuType.CRAFTER_3x3, net.minecraft.client.gui.screens.inventory.CrafterScreen::new);
    register(MenuType.ANVIL, net.minecraft.client.gui.screens.inventory.AnvilScreen::new);
    register(MenuType.BEACON, net.minecraft.client.gui.screens.inventory.BeaconScreen::new);
    register(MenuType.BLAST_FURNACE, net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen::new);
    register(MenuType.BREWING_STAND, net.minecraft.client.gui.screens.inventory.BrewingStandScreen::new);
    register(MenuType.CRAFTING, net.minecraft.client.gui.screens.inventory.CraftingScreen::new);
    register(MenuType.ENCHANTMENT, net.minecraft.client.gui.screens.inventory.EnchantmentScreen::new);
    register(MenuType.FURNACE, net.minecraft.client.gui.screens.inventory.FurnaceScreen::new);
    register(MenuType.GRINDSTONE, net.minecraft.client.gui.screens.inventory.GrindstoneScreen::new);
    register(MenuType.HOPPER, net.minecraft.client.gui.screens.inventory.HopperScreen::new);
    register(MenuType.LECTERN, net.minecraft.client.gui.screens.inventory.LecternScreen::new);
    register(MenuType.LOOM, net.minecraft.client.gui.screens.inventory.LoomScreen::new);
    register(MenuType.MERCHANT, net.minecraft.client.gui.screens.inventory.MerchantScreen::new);
    register(MenuType.SHULKER_BOX, net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen::new);
    register(MenuType.SMITHING, net.minecraft.client.gui.screens.inventory.SmithingScreen::new);
    register(MenuType.SMOKER, net.minecraft.client.gui.screens.inventory.SmokerScreen::new);
    register(MenuType.CARTOGRAPHY_TABLE, net.minecraft.client.gui.screens.inventory.CartographyTableScreen::new);
    register(MenuType.STONECUTTER, net.minecraft.client.gui.screens.inventory.StonecutterScreen::new);
  }
  
  public static boolean selfTest() {
    boolean failed = false;
    for (MenuType<?> menuType : BuiltInRegistries.MENU) {
      if (!SCREENS.containsKey(menuType)) {
        LOGGER.debug("Menu {} has no matching screen", BuiltInRegistries.MENU.getKey(menuType));
        failed = true;
      } 
    } 
    return failed;
  }
}
