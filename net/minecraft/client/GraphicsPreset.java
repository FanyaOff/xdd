package net.minecraft.client;

import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.serialization.Codec;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;

public enum GraphicsPreset implements StringRepresentable {
  FAST("fast", "options.graphics.fast"),
  FANCY("fancy", "options.graphics.fancy"),
  FABULOUS("fabulous", "options.graphics.fabulous"),
  CUSTOM("custom", "options.graphics.custom");
  
  public static final Codec<GraphicsPreset> CODEC = StringRepresentable.fromEnum(GraphicsPreset::values);
  
  private final String serializedName;
  
  private final String key;
  
  GraphicsPreset(String serializedName, String key) {
    this.serializedName = serializedName;
    this.key = key;
  }
  
  public String getSerializedName() {
    return this.serializedName;
  }
  
  public String getKey() {
    return this.key;
  }
  
  public void apply(Minecraft minecraft) {
    int viewDistance;
    OptionsSubScreen screen = (minecraft.gui != null && minecraft.gui.screen() instanceof OptionsSubScreen) ? (OptionsSubScreen)minecraft.gui.screen() : null;
    GpuDevice device = RenderSystem.getDevice();
    switch (ordinal()) {
      case 0:
        viewDistance = 8;
        set(screen, minecraft.options.biomeBlendRadius(), Integer.valueOf(1));
        set(screen, minecraft.options.renderDistance(), Integer.valueOf(8));
        set(screen, minecraft.options.prioritizeChunkUpdates(), PrioritizeChunkUpdates.NONE);
        set(screen, minecraft.options.simulationDistance(), Integer.valueOf(6));
        set(screen, minecraft.options.ambientOcclusion(), Boolean.valueOf(false));
        set(screen, minecraft.options.cloudStatus(), CloudStatus.FAST);
        set(screen, minecraft.options.particles(), ParticleStatus.DECREASED);
        set(screen, minecraft.options.mipmapLevels(), Integer.valueOf(2));
        set(screen, minecraft.options.entityShadows(), Boolean.valueOf(false));
        set(screen, minecraft.options.entityDistanceScaling(), Double.valueOf(0.75D));
        set(screen, minecraft.options.menuBackgroundBlurriness(), Integer.valueOf(2));
        set(screen, minecraft.options.cloudRange(), Integer.valueOf(32));
        set(screen, minecraft.options.cutoutLeaves(), Boolean.valueOf(false));
        set(screen, minecraft.options.improvedTransparency(), Boolean.valueOf(false));
        set(screen, minecraft.options.weatherRadius(), Integer.valueOf(5));
        set(screen, minecraft.options.maxAnisotropyBit(), Integer.valueOf(1));
        set(screen, minecraft.options.textureFiltering(), TextureFilteringMethod.NONE);
        break;
      case 1:
        viewDistance = 16;
        set(screen, minecraft.options.biomeBlendRadius(), Integer.valueOf(2));
        set(screen, minecraft.options.renderDistance(), Integer.valueOf(16));
        set(screen, minecraft.options.prioritizeChunkUpdates(), PrioritizeChunkUpdates.PLAYER_AFFECTED);
        set(screen, minecraft.options.simulationDistance(), Integer.valueOf(12));
        set(screen, minecraft.options.ambientOcclusion(), Boolean.valueOf(true));
        set(screen, minecraft.options.cloudStatus(), CloudStatus.FANCY);
        set(screen, minecraft.options.particles(), ParticleStatus.ALL);
        set(screen, minecraft.options.mipmapLevels(), Integer.valueOf(4));
        set(screen, minecraft.options.entityShadows(), Boolean.valueOf(true));
        set(screen, minecraft.options.entityDistanceScaling(), Double.valueOf(1.0D));
        set(screen, minecraft.options.menuBackgroundBlurriness(), Integer.valueOf(5));
        set(screen, minecraft.options.cloudRange(), Integer.valueOf(64));
        set(screen, minecraft.options.cutoutLeaves(), Boolean.valueOf(true));
        set(screen, minecraft.options.improvedTransparency(), Boolean.valueOf(false));
        set(screen, minecraft.options.weatherRadius(), Integer.valueOf(10));
        set(screen, minecraft.options.maxAnisotropyBit(), Integer.valueOf(1));
        set(screen, minecraft.options.textureFiltering(), TextureFilteringMethod.RGSS);
        break;
      case 2:
        viewDistance = 32;
        set(screen, minecraft.options.biomeBlendRadius(), Integer.valueOf(2));
        set(screen, minecraft.options.renderDistance(), Integer.valueOf(32));
        set(screen, minecraft.options.prioritizeChunkUpdates(), PrioritizeChunkUpdates.PLAYER_AFFECTED);
        set(screen, minecraft.options.simulationDistance(), Integer.valueOf(12));
        set(screen, minecraft.options.ambientOcclusion(), Boolean.valueOf(true));
        set(screen, minecraft.options.cloudStatus(), CloudStatus.FANCY);
        set(screen, minecraft.options.particles(), ParticleStatus.ALL);
        set(screen, minecraft.options.mipmapLevels(), Integer.valueOf(4));
        set(screen, minecraft.options.entityShadows(), Boolean.valueOf(true));
        set(screen, minecraft.options.entityDistanceScaling(), Double.valueOf(1.25D));
        set(screen, minecraft.options.menuBackgroundBlurriness(), Integer.valueOf(5));
        set(screen, minecraft.options.cloudRange(), Integer.valueOf(128));
        set(screen, minecraft.options.cutoutLeaves(), Boolean.valueOf(true));
        set(screen, minecraft.options.improvedTransparency(), Boolean.valueOf((Util.getPlatform() != Util.OS.OSX)));
        set(screen, minecraft.options.weatherRadius(), Integer.valueOf(10));
        set(screen, minecraft.options.maxAnisotropyBit(), Integer.valueOf(2));
        if (device.getDeviceInfo().hintsAndWorkarounds().anisotropyHasKnownIssues()) {
          set(screen, minecraft.options.textureFiltering(), TextureFilteringMethod.RGSS);
        } else {
          set(screen, minecraft.options.textureFiltering(), TextureFilteringMethod.ANISOTROPIC);
        } 
        break;
    } 
  }
  
  private static <T> void set(OptionsSubScreen screen, OptionInstance<T> option, T value) {
    if (option.get() != value) {
      option.set(value);
      if (screen != null)
        screen.resetOption(option); 
    } 
  }
}
