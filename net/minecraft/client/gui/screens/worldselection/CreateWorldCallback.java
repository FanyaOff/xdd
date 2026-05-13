package net.minecraft.client.gui.screens.worldselection;

import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelDataAndDimensions;

@FunctionalInterface
public interface CreateWorldCallback {
  boolean create(CreateWorldScreen paramCreateWorldScreen, LayeredRegistryAccess<RegistryLayer> paramLayeredRegistryAccess, LevelDataAndDimensions.WorldDataAndGenSettings paramWorldDataAndGenSettings, Optional<GameRules> paramOptional, Path paramPath);
}
