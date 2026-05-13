package net.minecraft.client;

import com.google.common.base.MoreObjects;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.google.common.io.Files;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.input.InputQuirks;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GpuWarnlistManager;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.SoundPreviewHandler;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.LenientJsonParser;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.slf4j.Logger;

public class Options {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Gson GSON = new Gson();
  
  private static final TypeToken<List<String>> LIST_OF_STRINGS_TYPE = new TypeToken<>() {
    
    };
  
  public static final int RENDER_DISTANCE_SHORT = 4;
  
  public static final int RENDER_DISTANCE_FAR = 12;
  
  public static final int RENDER_DISTANCE_REALLY_FAR = 16;
  
  public static final int RENDER_DISTANCE_EXTREME = 32;
  
  private static final Splitter OPTION_SPLITTER = Splitter.on(':').limit(2);
  
  private static final String DEFAULT_SOUND_DEVICE = "";
  
  private static final Component TOOLTIP_NEEDS_RESTART = Component.translatable("options.needsRestart");
  
  public static boolean isSoundDeviceDefault(String deviceName) {
    return deviceName.equals("");
  }
  
  private static void operateOnLevelExtractor(Consumer<LevelExtractor> consumer) {
    LevelExtractor levelExtractor = (Minecraft.getInstance()).levelExtractor;
    if (levelExtractor != null)
      consumer.accept(levelExtractor); 
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_DARK_MOJANG_BACKGROUND = Component.translatable("options.darkMojangStudiosBackgroundColor.tooltip");
  
  private final OptionInstance<Boolean> darkMojangStudiosBackground = OptionInstance.createBoolean("options.darkMojangStudiosBackgroundColor", 
      
      OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_DARK_MOJANG_BACKGROUND), false);
  
  public OptionInstance<Boolean> darkMojangStudiosBackground() {
    return this.darkMojangStudiosBackground;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_HIDE_LIGHTNING_FLASHES = Component.translatable("options.hideLightningFlashes.tooltip");
  
  private final OptionInstance<Boolean> hideLightningFlash = OptionInstance.createBoolean("options.hideLightningFlashes", 
      
      OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_HIDE_LIGHTNING_FLASHES), false);
  
  public OptionInstance<Boolean> hideLightningFlash() {
    return this.hideLightningFlash;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_HIDE_SPLASH_TEXTS = Component.translatable("options.hideSplashTexts.tooltip");
  
  private final OptionInstance<Boolean> hideSplashTexts = OptionInstance.createBoolean("options.hideSplashTexts", 
      
      OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_HIDE_SPLASH_TEXTS), false);
  
  private final OptionInstance<Double> sensitivity;
  
  private final OptionInstance<Integer> renderDistance;
  
  private final OptionInstance<Integer> simulationDistance;
  
  private int serverRenderDistance;
  
  private final OptionInstance<Double> entityDistanceScaling;
  
  public static final int UNLIMITED_FRAMERATE_CUTOFF = 260;
  
  private final OptionInstance<Integer> framerateLimit;
  
  private PreferredGraphicsApi preferredGraphicsBackendFromStartup;
  
  public OptionInstance<Boolean> hideSplashTexts() {
    return this.hideSplashTexts;
  }
  
  public Options(Minecraft minecraft, File workingDirectory) {
    this











      
      .sensitivity = new OptionInstance("options.sensitivity", OptionInstance.noTooltip(), (caption, value) -> {
          if (value == 0.0D)
            return genericValueLabel(caption, Component.translatable("options.sensitivity.min")); 
          if (value == 1.0D)
            return genericValueLabel(caption, Component.translatable("options.sensitivity.max")); 
          return percentValueLabel(caption, 2.0D * value);
        }, OptionInstance.UnitDouble.INSTANCE, 0.5D, OptionInstance.NO_ACTION);
    this.serverRenderDistance = 0;
    this




      
      .entityDistanceScaling = new OptionInstance<>("options.entityDistanceScaling", OptionInstance.noTooltip(), Options::percentValueLabel, new OptionInstance.IntRange(2, 20).xmap(value -> (double)value / 4.0D, value -> (int)(value * 4.0D), true), Codec.doubleRange(0.5D, 5.0D), 1.0D, paramDouble -> 
        setGraphicsPresetToCustom());
    this










      
      .framerateLimit = new OptionInstance<>("options.framerateLimit", OptionInstance.noTooltip(), (caption, value) -> {
          if (value == 260)
            return genericValueLabel(caption, Component.translatable("options.framerateLimit.max")); 
          return genericValueLabel(caption, Component.translatable("options.framerate", new Object[] { value }));
        }, new OptionInstance.IntRange(1, 26).xmap(value -> value * 10, value -> value / 10, true), Codec.intRange(10, 260), 120, value -> Minecraft.getInstance().getFramerateLimitTracker().setFramerateLimit(value.intValue()));
    this.preferredGraphicsBackendFromStartup = PreferredGraphicsApi.DEFAULT;
    this










      
      .preferredGraphicsBackend = new OptionInstance("options.graphicsApi", value -> {
          List<Component> tooltipLines = new ArrayList<>();
          if (value != this.preferredGraphicsBackendFromStartup) {
            tooltipLines.add(TOOLTIP_NEEDS_RESTART);
            tooltipLines.add(CommonComponents.EMPTY);
          } 
          tooltipLines.add(GRAPHICS_API_TOOLTIP);
          return Tooltip.create(CommonComponents.joinLines(tooltipLines));
        }, (caption, value) -> value.caption(), new OptionInstance.Enum<>(List.of(PreferredGraphicsApi.values()), PreferredGraphicsApi.CODEC), PreferredGraphicsApi.CODEC, PreferredGraphicsApi.DEFAULT, OptionInstance.NO_ACTION);
    this


      
      .graphicsPreset = new OptionInstance<>("options.graphics.preset", OptionInstance.cachedConstantTooltip(Component.translatable("options.graphics.preset.tooltip")), (caption, value) -> genericValueLabel(caption, Component.translatable(value.getKey())), new OptionInstance.SliderableEnum<>(List.of(GraphicsPreset.values()), GraphicsPreset.CODEC), GraphicsPreset.CODEC, GraphicsPreset.FANCY, this::applyGraphicsPreset);
    this





      
      .inactivityFpsLimit = new OptionInstance("options.inactivityFpsLimit", value -> {
          switch (value) {
            default:
              throw new MatchException(null, null);
            case MINIMIZED:
            
            case AFK:
              break;
          } 
          return Tooltip.create(INACTIVITY_FPS_LIMIT_TOOLTIP_AFK);
        }, (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(InactivityFpsLimit.values()), InactivityFpsLimit.CODEC), InactivityFpsLimit.AFK, OptionInstance.NO_ACTION);
    this



      
      .cloudStatus = new OptionInstance<>("options.renderClouds", OptionInstance.noTooltip(), (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(CloudStatus.values()), Codec.withAlternative(CloudStatus.CODEC, (Codec)Codec.BOOL, b -> 

            
            b ? CloudStatus.FANCY : CloudStatus.OFF)), CloudStatus.FANCY, paramCloudStatus -> 


        
        setGraphicsPresetToCustom());
    this







      
      .cloudRange = new OptionInstance<>("options.renderCloudsDistance", OptionInstance.noTooltip(), (caption, value) -> genericValueLabel(caption, Component.translatable("options.chunks", new Object[] { value })), new OptionInstance.IntRange(2, 128, true), 128, paramInteger -> {
          operateOnLevelExtractor(LevelExtractor::allChanged);
          setGraphicsPresetToCustom();
        });
    this







      
      .weatherRadius = new OptionInstance<>("options.weatherRadius", OptionInstance.cachedConstantTooltip(GRAPHICS_TOOLTIP_WEATHER_RADIUS), (caption, value) -> genericValueLabel(caption, Component.translatable("options.blocks", new Object[] { value })), new OptionInstance.IntRange(3, 10, true), 10, paramInteger -> setGraphicsPresetToCustom());
    this.cutoutLeaves = OptionInstance.createBoolean("options.cutoutLeaves", 
        
        OptionInstance.cachedConstantTooltip(GRAPHICS_TOOLTIP_CUTOUT_LEAVES), true, paramBoolean -> {
          operateOnLevelExtractor(LevelExtractor::allChanged);
          setGraphicsPresetToCustom();
        });
    this.vignette = OptionInstance.createBoolean("options.vignette", 
        
        OptionInstance.cachedConstantTooltip(GRAPHICS_TOOLTIP_VIGNETTE), true);
    this.improvedTransparency = OptionInstance.createBoolean("options.improvedTransparency", 
        
        OptionInstance.cachedConstantTooltip(GRAPHICS_TOOLTIP_IMPROVED_TRANSPARENCY), false, value -> {
          Minecraft minecraft = Minecraft.getInstance();
          GpuWarnlistManager gpuWarnlistManager = minecraft.getGpuWarnlistManager();
          if (!this.isApplyingGraphicsPreset && value && gpuWarnlistManager.willShowWarning()) {
            gpuWarnlistManager.showWarning();
            return;
          } 
          operateOnLevelExtractor(LevelExtractor::allChanged);
          setGraphicsPresetToCustom();
        });
    this.ambientOcclusion = OptionInstance.createBoolean("options.ao", true, paramBoolean -> {
          operateOnLevelExtractor(LevelExtractor::allChanged);
          setGraphicsPresetToCustom();
        });
    this









      
      .chunkSectionFadeInTime = new OptionInstance("options.chunkFade", OptionInstance.cachedConstantTooltip(GRAPHICS_TOOLTIP_CHUNK_FADE), (caption, value) -> {
          if (value <= 0.0D)
            return Component.translatable("options.chunkFade.none"); 
          return Component.translatable("options.chunkFade.seconds", new Object[] { String.format(Locale.ROOT, "%.2f", value) });
        }, new OptionInstance.IntRange(0, 40).xmap(value -> (double)value / 20.0D, value -> (int)(value * 20.0D), true), Codec.doubleRange(0.0D, 2.0D), 0.75D, OptionInstance.NO_ACTION);
    this






      
      .prioritizeChunkUpdates = new OptionInstance<>("options.prioritizeChunkUpdates", value -> {
          switch (value) {
            default:
              throw new MatchException(null, null);
            case NONE:
            
            case PLAYER_AFFECTED:
            
            case NEARBY:
              break;
          } 
          return Tooltip.create(PRIORITIZE_CHUNK_TOOLTIP_NEARBY);
        }, (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(PrioritizeChunkUpdates.values()), PrioritizeChunkUpdates.LEGACY_CODEC), PrioritizeChunkUpdates.NONE, paramPrioritizeChunkUpdates -> 
        
        setGraphicsPresetToCustom());
    this.resourcePacks = Lists.newArrayList();
    this.incompatibleResourcePacks = Lists.newArrayList();
    this


      
      .chatVisibility = new OptionInstance<>("options.chat.visibility", OptionInstance.noTooltip(), (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(ChatVisiblity.values()), ChatVisiblity.LEGACY_CODEC), ChatVisiblity.FULL, paramChatVisiblity -> {
          LocalPlayer player = (Minecraft.getInstance()).player;
          if (player != null)
            player.refreshChatAbilities(); 
        });
    this



      
      .chatOpacity = new OptionInstance<>("options.chat.opacity", OptionInstance.noTooltip(), (caption, value) -> percentValueLabel(caption, value * 0.9D + 0.1D), OptionInstance.UnitDouble.INSTANCE, 1.0D, paramDouble -> 
        (Minecraft.getInstance()).gui.hud.getChat().rescaleChat());
    this



      
      .chatLineSpacing = new OptionInstance("options.chat.line_spacing", OptionInstance.noTooltip(), Options::percentValueLabel, OptionInstance.UnitDouble.INSTANCE, 0.0D, OptionInstance.NO_ACTION);
    this






      
      .menuBackgroundBlurriness = new OptionInstance<>("options.accessibility.menu_background_blurriness", OptionInstance.cachedConstantTooltip(MENU_BACKGROUND_BLURRINESS_TOOLTIP), Options::genericValueOrOffLabel, new OptionInstance.IntRange(0, 10), 5, paramInteger -> 
        setGraphicsPresetToCustom());
    this



      
      .textBackgroundOpacity = new OptionInstance<>("options.accessibility.text_background_opacity", OptionInstance.noTooltip(), Options::percentValueLabel, OptionInstance.UnitDouble.INSTANCE, 0.5D, paramDouble -> 
        (Minecraft.getInstance()).gui.hud.getChat().rescaleChat());
    this



      
      .panoramaSpeed = new OptionInstance("options.accessibility.panorama_speed", OptionInstance.noTooltip(), Options::percentValueLabel, OptionInstance.UnitDouble.INSTANCE, 1.0D, OptionInstance.NO_ACTION);
    this.highContrast = OptionInstance.createBoolean("options.accessibility.high_contrast", 
        
        OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_CONTRAST_MODE), false, value -> {
          PackRepository packRepo = Minecraft.getInstance().getResourcePackRepository();
          boolean isSelected = packRepo.getSelectedIds().contains("high_contrast");
          if (!isSelected && value) {
            if (packRepo.addPack("high_contrast"))
              updateResourcePacks(packRepo); 
          } else if (isSelected && !value && 
            packRepo.removePack("high_contrast")) {
            updateResourcePacks(packRepo);
          } 
        });
    this.highContrastBlockOutline = OptionInstance.createBoolean("options.accessibility.high_contrast_block_outline", 
        
        OptionInstance.cachedConstantTooltip(HIGH_CONTRAST_BLOCK_OUTLINE_TOOLTIP), false);
    this.narratorHotkey = OptionInstance.createBoolean("options.accessibility.narrator_hotkey", 
        
        OptionInstance.cachedConstantTooltip(
          InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY ? 
          Component.translatable("options.accessibility.narrator_hotkey.mac.tooltip") : 
          Component.translatable("options.accessibility.narrator_hotkey.tooltip")), true);
    this.pauseOnLostFocus = true;
    this.modelParts = EnumSet.allOf(PlayerModelPart.class);
    this


      
      .mainHand = new OptionInstance("options.mainHand", OptionInstance.noTooltip(), (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(HumanoidArm.values()), HumanoidArm.CODEC), HumanoidArm.RIGHT, OptionInstance.NO_ACTION);
    this








      
      .chatScale = new OptionInstance<>("options.chat.scale", OptionInstance.noTooltip(), (caption, value) -> {
          if (value == 0.0D)
            return CommonComponents.optionStatus(caption, false); 
          return percentValueLabel(caption, value.doubleValue());
        }, OptionInstance.UnitDouble.INSTANCE, 1.0D, paramDouble -> (Minecraft.getInstance()).gui.hud.getChat().rescaleChat());
    this



      
      .chatWidth = new OptionInstance<>("options.chat.width", OptionInstance.noTooltip(), (caption, value) -> pixelValueLabel(caption, ChatComponent.getWidth(value.doubleValue())), OptionInstance.UnitDouble.INSTANCE, 1.0D, paramDouble -> 
        (Minecraft.getInstance()).gui.hud.getChat().rescaleChat());
    this



      
      .chatHeightUnfocused = new OptionInstance<>("options.chat.height.unfocused", OptionInstance.noTooltip(), (caption, value) -> pixelValueLabel(caption, ChatComponent.getHeight(value.doubleValue())), OptionInstance.UnitDouble.INSTANCE, ChatComponent.defaultUnfocusedPct(), paramDouble -> 
        (Minecraft.getInstance()).gui.hud.getChat().rescaleChat());
    this



      
      .chatHeightFocused = new OptionInstance<>("options.chat.height.focused", OptionInstance.noTooltip(), (caption, value) -> pixelValueLabel(caption, ChatComponent.getHeight(value.doubleValue())), OptionInstance.UnitDouble.INSTANCE, 1.0D, paramDouble -> 
        (Minecraft.getInstance()).gui.hud.getChat().rescaleChat());
    this









      
      .chatDelay = new OptionInstance<>("options.chat.delay_instant", OptionInstance.noTooltip(), (caption, value) -> {
          if (value <= 0.0D)
            return Component.translatable("options.chat.delay_none"); 
          return Component.translatable("options.chat.delay", new Object[] { String.format(Locale.ROOT, "%.1f", value) });
        }, new OptionInstance.IntRange(0, 60).xmap(value -> (double)value / 10.0D, value -> (int)(value * 10.0D), true), Codec.doubleRange(0.0D, 6.0D), 0.0D, value -> (Minecraft.getInstance()).gui.chatListener().setMessageDelay(value.doubleValue()));
    this




      
      .notificationDisplayTime = new OptionInstance("options.notifications.display_time", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_NOTIFICATION_DISPLAY_TIME), (caption, value) -> genericValueLabel(caption, Component.translatable("options.multiplier", new Object[] { value })), new OptionInstance.IntRange(5, 100).xmap(value -> (double)value / 10.0D, value -> (int)(value * 10.0D), true), Codec.doubleRange(0.5D, 10.0D), 1.0D, OptionInstance.NO_ACTION);
    this








      
      .mipmapLevels = new OptionInstance<>("options.mipmapLevels", OptionInstance.noTooltip(), (caption, value) -> {
          if (value == 0)
            return CommonComponents.optionStatus(caption, false); 
          return genericValueLabel(caption, value.intValue());
        }, new OptionInstance.IntRange(0, 4), 4, paramInteger -> setGraphicsPresetToCustom());
    this








      
      .maxAnisotropyBit = new OptionInstance<>("options.maxAnisotropy", OptionInstance.cachedConstantTooltip(GRAPHICS_TOOLTIP_ANISOTROPIC_FILTERING), (caption, value) -> {
          if (value == 0)
            return CommonComponents.optionStatus(caption, false); 
          return genericValueLabel(caption, Component.translatable("options.multiplier", new Object[] { Integer.toString(1 << value) }));
        }, new OptionInstance.IntRange(1, 3), 2, paramInteger -> {
          setGraphicsPresetToCustom();
          operateOnLevelExtractor(LevelExtractor::resetSampler);
        });
    this






      
      .textureFiltering = new OptionInstance<>("options.textureFiltering", value -> {
          switch (value) {
            default:
              throw new MatchException(null, null);
            case NONE:
            
            case RGSS:
            
            case ANISOTROPIC:
              break;
          } 
          return Tooltip.create(FILTERING_ANISOTROPIC_TOOLTIP);
        }, (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(TextureFilteringMethod.values()), TextureFilteringMethod.LEGACY_CODEC), TextureFilteringMethod.NONE, paramTextureFilteringMethod -> {
          setGraphicsPresetToCustom();
          operateOnLevelExtractor(LevelExtractor::resetSampler);
        });
    this.useNativeTransport = true;
    this


      
      .attackIndicator = new OptionInstance("options.attackIndicator", OptionInstance.noTooltip(), (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(AttackIndicatorStatus.values()), AttackIndicatorStatus.LEGACY_CODEC), AttackIndicatorStatus.CROSSHAIR, OptionInstance.NO_ACTION);
    this.tutorialStep = TutorialSteps.MOVEMENT;
    this.joinedFirstServer = false;
    this






      
      .biomeBlendRadius = new OptionInstance<>("options.biomeBlendRadius", OptionInstance.noTooltip(), (caption, value) -> {
          int dist = value * 2 + 1;
          return genericValueLabel(caption, Component.translatable("options.biomeBlendRadius." + dist));
        }, new OptionInstance.IntRange(0, 7, false), 2, paramInteger -> {
          operateOnLevelExtractor(LevelExtractor::allChanged);
          setGraphicsPresetToCustom();
        });
    this




      
      .mouseWheelSensitivity = new OptionInstance("options.mouseWheelSensitivity", OptionInstance.noTooltip(), (caption, value) -> genericValueLabel(caption, Component.literal(String.format(Locale.ROOT, "%.2f", value))), new OptionInstance.IntRange(-200, 100).xmap(Options::logMouse, Options::unlogMouse, false), Codec.doubleRange(logMouse(-200), logMouse(100)), logMouse(0), OptionInstance.NO_ACTION);
    this.rawMouseInput = OptionInstance.createBoolean("options.rawMouseInput", true, value -> {
          Window window = Minecraft.getInstance().getWindow();
          if (window != null)
            window.updateRawMouseInput(value.booleanValue()); 
        });
    this.allowCursorChanges = OptionInstance.createBoolean("options.allowCursorChanges", 
        
        OptionInstance.cachedConstantTooltip(ALLOW_CURSOR_CHANGES_TOOLTIP), true, value -> {
          Window window = Minecraft.getInstance().getWindow();
          if (window != null)
            window.setAllowCursorChanges(value.booleanValue()); 
        });
    this.glDebugVerbosity = 1;
    this.autoJump = OptionInstance.createBoolean("options.autoJump", false);
    this.rotateWithMinecart = OptionInstance.createBoolean("options.rotateWithMinecart", 
        
        OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_ROTATE_WITH_MINECART), false);
    this.operatorItemsTab = OptionInstance.createBoolean("options.operatorItemsTab", false);
    this.autoSuggestions = OptionInstance.createBoolean("options.autoSuggestCommands", true);
    this.chatColors = OptionInstance.createBoolean("options.chat.color", true);
    this.chatLinks = OptionInstance.createBoolean("options.chat.links", true);
    this.chatLinksPrompt = OptionInstance.createBoolean("options.chat.links.prompt", true);
    this.enableVsync = OptionInstance.createBoolean("options.vsync", true, paramBoolean -> 
        Minecraft.getInstance().invalidateSurfaceConfiguration());
    this.entityShadows = OptionInstance.createBoolean("options.entityShadows", 
        
        OptionInstance.noTooltip(), true, paramBoolean -> 
        
        setGraphicsPresetToCustom());
    this.forceUnicodeFont = OptionInstance.createBoolean("options.forceUnicodeFont", false, paramBoolean -> updateFontOptions());
    this.japaneseGlyphVariants = OptionInstance.createBoolean("options.japaneseGlyphVariants", 
        OptionInstance.cachedConstantTooltip(Component.translatable("options.japaneseGlyphVariants.tooltip")), 
        japaneseGlyphVariantsDefault(), paramBoolean -> 
        updateFontOptions());
    this.invertXMouse = OptionInstance.createBoolean("options.invertMouseX", false);
    this.invertYMouse = OptionInstance.createBoolean("options.invertMouseY", false);
    this.discreteMouseScroll = OptionInstance.createBoolean("options.discrete_mouse_scroll", false);
    this.realmsNotifications = OptionInstance.createBoolean("options.realmsNotifications", 
        OptionInstance.cachedConstantTooltip(REALMS_NOTIFICATIONS_TOOLTIP), true);
    this.allowServerListing = OptionInstance.createBoolean("options.allowServerListing", 
        
        OptionInstance.cachedConstantTooltip(ALLOW_SERVER_LISTING_TOOLTIP), true, OptionInstance.NO_ACTION);
    this.reducedDebugInfo = OptionInstance.createBoolean("options.reducedDebugInfo", OptionInstance.noTooltip(), false, paramBoolean -> (Minecraft.getInstance()).debugEntries.rebuildCurrentList());
    this.inGameNotification = OptionInstance.createBoolean("options.inGameNotification", 
        
        OptionInstance.cachedConstantTooltip(IN_GAME_NOTIFICATION_TOOLTIP), false);
    this


      
      .sharePresence = new OptionInstance<>("options.sharePresence", value -> Tooltip.create(value.getTooltip()), (paramComponent, value) -> value.getTranslation(), new OptionInstance.Enum<>(List.of(PresenceSharing.values()), PresenceSharing.CODEC), PresenceSharing.CODEC, PresenceSharing.ALL, paramPresenceSharing -> {
        
        });
    this.soundSourceVolumes = Util.makeEnumMap(SoundSource.class, source -> 
        createSoundSliderOptionInstance("soundCategory." + source.getName(), source));
    this.showSubtitles = OptionInstance.createBoolean("options.showSubtitles", 
        OptionInstance.cachedConstantTooltip(CLOSED_CAPTIONS_TOOLTIP), false);
    this.directionalAudio = OptionInstance.createBoolean("options.directionalAudio", value -> 
        
        value ? Tooltip.create(DIRECTIONAL_AUDIO_TOOLTIP_ON) : Tooltip.create(DIRECTIONAL_AUDIO_TOOLTIP_OFF), false, paramBoolean -> {
          SoundManager soundManager = Minecraft.getInstance().getSoundManager();
          soundManager.reload();
          soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        });
    this



      
      .backgroundForChatOnly = new OptionInstance("options.accessibility.text_background", OptionInstance.noTooltip(), (caption, value) -> value ? Component.translatable("options.accessibility.text_background.chat") : Component.translatable("options.accessibility.text_background.everywhere"), OptionInstance.BOOLEAN_VALUES, true, OptionInstance.NO_ACTION);
    this.fullscreen = OptionInstance.createBoolean("options.fullscreen", false, value -> {
          Minecraft minecraft = Minecraft.getInstance();
          if (minecraft.getWindow() != null && minecraft.getWindow().isFullscreen() != value) {
            minecraft.getWindow().toggleFullScreen();
            fullscreen().set(Boolean.valueOf(minecraft.getWindow().isFullscreen()));
          } 
        });
    this.exclusiveFullscreen = OptionInstance.createBoolean("options.exclusiveFullscreen", value -> {
          List<Component> tooltipLines = new ArrayList<>();
          if (value != this.exclusiveFullscreenFromStartup)
            tooltipLines.add(TOOLTIP_NEEDS_RESTART); 
          if (value) {
            if (!tooltipLines.isEmpty())
              tooltipLines.add(CommonComponents.EMPTY); 
            tooltipLines.add(TOOLTIP_EXCLUSIVE_FULLSCREEN_WARNING);
          } 
          return !tooltipLines.isEmpty() ? Tooltip.create(CommonComponents.joinLines(tooltipLines)) : null;
        }, false);
    this.bobView = OptionInstance.createBoolean("options.viewBobbing", true);
    this



      
      .toggleCrouch = new OptionInstance("key.sneak", OptionInstance.noTooltip(), (caption, value) -> value ? KEY_TOGGLE : KEY_HOLD, OptionInstance.BOOLEAN_VALUES, false, OptionInstance.NO_ACTION);
    this



      
      .toggleSprint = new OptionInstance("key.sprint", OptionInstance.noTooltip(), (caption, value) -> value ? KEY_TOGGLE : KEY_HOLD, OptionInstance.BOOLEAN_VALUES, false, OptionInstance.NO_ACTION);
    this



      
      .toggleAttack = new OptionInstance("key.attack", OptionInstance.noTooltip(), (caption, value) -> value ? KEY_TOGGLE : KEY_HOLD, OptionInstance.BOOLEAN_VALUES, false, OptionInstance.NO_ACTION);
    this



      
      .toggleUse = new OptionInstance("key.use", OptionInstance.noTooltip(), (caption, value) -> value ? KEY_TOGGLE : KEY_HOLD, OptionInstance.BOOLEAN_VALUES, false, OptionInstance.NO_ACTION);
    this








      
      .sprintWindow = new OptionInstance("options.sprintWindow", OptionInstance.cachedConstantTooltip(SPRINT_WINDOW_TOOLTIP), (caption, value) -> {
          if (value == 0)
            return genericValueLabel(caption, Component.translatable("options.off")); 
          return genericValueLabel(caption, Component.translatable("options.value", new Object[] { value }));
        }, new OptionInstance.IntRange(0, 10), 7, OptionInstance.NO_ACTION);
    this.hideMatchedNames = OptionInstance.createBoolean("options.hideMatchedNames", 
        
        OptionInstance.cachedConstantTooltip(CHAT_TOOLTIP_HIDE_MATCHED_NAMES), true);
    this.showAutosaveIndicator = OptionInstance.createBoolean("options.autosaveIndicator", true);
    this.onlyShowSecureChat = OptionInstance.createBoolean("options.onlyShowSecureChat", 
        
        OptionInstance.cachedConstantTooltip(CHAT_TOOLTIP_ONLY_SHOW_SECURE), false);
    this.saveChatDrafts = OptionInstance.createBoolean("options.chat.drafts", 
        
        OptionInstance.cachedConstantTooltip(CHAT_TOOLTIP_SAVE_DRAFTS), false);
    this.keyUp = new KeyMapping("key.forward", 87, KeyMapping.Category.MOVEMENT);
    this.keyLeft = new KeyMapping("key.left", 65, KeyMapping.Category.MOVEMENT);
    this.keyDown = new KeyMapping("key.back", 83, KeyMapping.Category.MOVEMENT);
    this.keyRight = new KeyMapping("key.right", 68, KeyMapping.Category.MOVEMENT);
    this.keyJump = new KeyMapping("key.jump", 32, KeyMapping.Category.MOVEMENT);
    Objects.requireNonNull(this.toggleCrouch);
    this.keyShift = new ToggleKeyMapping("key.sneak", 340, KeyMapping.Category.MOVEMENT, this.toggleCrouch::get, true);
    Objects.requireNonNull(this.toggleSprint);
    this.keySprint = new ToggleKeyMapping("key.sprint", 341, KeyMapping.Category.MOVEMENT, this.toggleSprint::get, true);
    this.keyInventory = new KeyMapping("key.inventory", 69, KeyMapping.Category.INVENTORY);
    this.keySwapOffhand = new KeyMapping("key.swapOffhand", 70, KeyMapping.Category.INVENTORY);
    this.keyDrop = new KeyMapping("key.drop", 81, KeyMapping.Category.INVENTORY);
    Objects.requireNonNull(this.toggleUse);
    this.keyUse = new ToggleKeyMapping("key.use", InputConstants.Type.MOUSE, 1, KeyMapping.Category.GAMEPLAY, this.toggleUse::get, false);
    Objects.requireNonNull(this.toggleAttack);
    this.keyAttack = new ToggleKeyMapping("key.attack", InputConstants.Type.MOUSE, 0, KeyMapping.Category.GAMEPLAY, this.toggleAttack::get, true);
    this.keyPickItem = new KeyMapping("key.pickItem", InputConstants.Type.MOUSE, 2, KeyMapping.Category.GAMEPLAY);
    this.keyChat = new KeyMapping("key.chat", 84, KeyMapping.Category.MULTIPLAYER);
    this.keyPlayerList = new KeyMapping("key.playerlist", 258, KeyMapping.Category.MULTIPLAYER);
    this.keyCommand = new KeyMapping("key.command", 47, KeyMapping.Category.MULTIPLAYER);
    this.keyFriends = new KeyMapping("key.friends", 79, KeyMapping.Category.MULTIPLAYER);
    this.keySocialInteractions = new KeyMapping("key.socialInteractions", 80, KeyMapping.Category.MULTIPLAYER);
    this.keyScreenshot = new KeyMapping("key.screenshot", 291, KeyMapping.Category.MISC);
    this.keyTogglePerspective = new KeyMapping("key.togglePerspective", 294, KeyMapping.Category.MISC);
    this.keySmoothCamera = new KeyMapping("key.smoothCamera", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    this.keyFullscreen = new KeyMapping("key.fullscreen", 300, KeyMapping.Category.MISC);
    this.keyAdvancements = new KeyMapping("key.advancements", 76, KeyMapping.Category.MISC);
    this.keyQuickActions = new KeyMapping("key.quickActions", 71, KeyMapping.Category.MISC);
    this.keyToggleGui = new KeyMapping("key.toggleGui", 290, KeyMapping.Category.MISC);
    this.keyToggleSpectatorShaderEffects = new KeyMapping("key.toggleSpectatorShaderEffects", 293, KeyMapping.Category.MISC);
    this.keyHotbarSlots = new KeyMapping[] { new KeyMapping("key.hotbar.1", 49, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.2", 50, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.3", 51, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.4", 52, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.5", 53, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.6", 54, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.7", 55, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.8", 56, KeyMapping.Category.INVENTORY), new KeyMapping("key.hotbar.9", 57, KeyMapping.Category.INVENTORY) };
    this.keySaveHotbarActivator = new KeyMapping("key.saveToolbarActivator", 67, KeyMapping.Category.CREATIVE);
    this.keyLoadHotbarActivator = new KeyMapping("key.loadToolbarActivator", 88, KeyMapping.Category.CREATIVE);
    this.keySpectatorOutlines = new KeyMapping("key.spectatorOutlines", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.SPECTATOR);
    this.keySpectatorHotbar = new KeyMapping("key.spectatorHotbar", InputConstants.Type.MOUSE, 2, KeyMapping.Category.SPECTATOR);
    this.keyDebugOverlay = new KeyMapping("key.debug.overlay", InputConstants.Type.KEYSYM, 292, KeyMapping.Category.DEBUG, -2);
    this.keyDebugModifier = new KeyMapping("key.debug.modifier", InputConstants.Type.KEYSYM, 292, KeyMapping.Category.DEBUG, -1);
    this.keyDebugCrash = new KeyMapping("key.debug.crash", InputConstants.Type.KEYSYM, 67, KeyMapping.Category.DEBUG);
    this.keyDebugReloadChunk = new KeyMapping("key.debug.reloadChunk", InputConstants.Type.KEYSYM, 65, KeyMapping.Category.DEBUG);
    this.keyDebugShowHitboxes = new KeyMapping("key.debug.showHitboxes", InputConstants.Type.KEYSYM, 66, KeyMapping.Category.DEBUG);
    this.keyDebugClearChat = new KeyMapping("key.debug.clearChat", InputConstants.Type.KEYSYM, 68, KeyMapping.Category.DEBUG);
    this.keyDebugShowChunkBorders = new KeyMapping("key.debug.showChunkBorders", InputConstants.Type.KEYSYM, 71, KeyMapping.Category.DEBUG);
    this.keyDebugShowAdvancedTooltips = new KeyMapping("key.debug.showAdvancedTooltips", InputConstants.Type.KEYSYM, 72, KeyMapping.Category.DEBUG);
    this.keyDebugCopyRecreateCommand = new KeyMapping("key.debug.copyRecreateCommand", InputConstants.Type.KEYSYM, 73, KeyMapping.Category.DEBUG);
    this.keyDebugSpectate = new KeyMapping("key.debug.spectate", InputConstants.Type.KEYSYM, 78, KeyMapping.Category.DEBUG);
    this.keyDebugSwitchGameMode = new KeyMapping("key.debug.switchGameMode", InputConstants.Type.KEYSYM, 293, KeyMapping.Category.DEBUG);
    this.keyDebugDebugOptions = new KeyMapping("key.debug.debugOptions", InputConstants.Type.KEYSYM, 295, KeyMapping.Category.DEBUG);
    this.keyDebugFocusPause = new KeyMapping("key.debug.focusPause", InputConstants.Type.KEYSYM, 80, KeyMapping.Category.DEBUG);
    this.keyDebugDumpDynamicTextures = new KeyMapping("key.debug.dumpDynamicTextures", InputConstants.Type.KEYSYM, 83, KeyMapping.Category.DEBUG);
    this.keyDebugReloadResourcePacks = new KeyMapping("key.debug.reloadResourcePacks", InputConstants.Type.KEYSYM, 84, KeyMapping.Category.DEBUG);
    this.keyDebugProfiling = new KeyMapping("key.debug.profiling", InputConstants.Type.KEYSYM, 76, KeyMapping.Category.DEBUG);
    this.keyDebugCopyLocation = new KeyMapping("key.debug.copyLocation", InputConstants.Type.KEYSYM, 67, KeyMapping.Category.DEBUG);
    this.keyDebugDumpVersion = new KeyMapping("key.debug.dumpVersion", InputConstants.Type.KEYSYM, 86, KeyMapping.Category.DEBUG);
    this.keyDebugPofilingChart = new KeyMapping("key.debug.profilingChart", InputConstants.Type.KEYSYM, 49, KeyMapping.Category.DEBUG, 1);
    this.keyDebugFpsCharts = new KeyMapping("key.debug.fpsCharts", InputConstants.Type.KEYSYM, 50, KeyMapping.Category.DEBUG, 2);
    this.keyDebugNetworkCharts = new KeyMapping("key.debug.networkCharts", InputConstants.Type.KEYSYM, 51, KeyMapping.Category.DEBUG, 3);
    this.keyDebugLightmapTexture = new KeyMapping("key.debug.lightmapTexture", InputConstants.Type.KEYSYM, 52, KeyMapping.Category.DEBUG, 4);
    this.debugKeys = new KeyMapping[] { 
        this.keyDebugReloadChunk, this.keyDebugShowHitboxes, this.keyDebugClearChat, this.keyDebugCrash, this.keyDebugShowChunkBorders, this.keyDebugShowAdvancedTooltips, this.keyDebugCopyRecreateCommand, this.keyDebugSpectate, this.keyDebugSwitchGameMode, this.keyDebugDebugOptions, 
        this.keyDebugFocusPause, this.keyDebugDumpDynamicTextures, this.keyDebugReloadResourcePacks, this.keyDebugProfiling, this.keyDebugCopyLocation, this.keyDebugDumpVersion, this.keyDebugPofilingChart, this.keyDebugFpsCharts, this.keyDebugNetworkCharts, this.keyDebugLightmapTexture };
    this







      
      .keyMappings = (KeyMapping[])Stream.<KeyMapping[]>of(this.keyAttack, this.keyUse, this.keyUp, this.keyLeft, this.keyDown, this.keyRight, this.keyJump, this.keyShift, this.keySprint, this.keyDrop, this.keyInventory, this.keyChat, this.keyPlayerList, this.keyPickItem, this.keyCommand, this.keyFriends, this.keySocialInteractions, this.keyToggleGui, this.keyToggleSpectatorShaderEffects, this.keyScreenshot, this.keyTogglePerspective, this.keySmoothCamera, this.keyFullscreen, this.keySpectatorOutlines, this.keySpectatorHotbar, this.keySwapOffhand, this.keySaveHotbarActivator, this.keyLoadHotbarActivator, this.keyAdvancements, this.keyQuickActions, this.keyDebugOverlay, this.keyDebugModifier, this.keyHotbarSlots, this.debugKeys).flatMap(Stream::of).toArray(x$0 -> new KeyMapping[x$0]);
    this.cameraType = CameraType.FIRST_PERSON;
    this.lastMpIp = "";
    this








      
      .fov = new OptionInstance("options.fov", OptionInstance.noTooltip(), (caption, value) -> {
          switch (value) {
            case 70:
            
            case 110:
            
            default:
              break;
          } 
          return genericValueLabel(caption, value.intValue());
        }, new OptionInstance.IntRange(30, 110), Codec.DOUBLE.xmap(value -> (int)(value * 40.0D + 70.0D), value -> ((double)value - 70.0D) / 40.0D), 70, OptionInstance.NO_ACTION);
    this.telemetryOptInExtra = OptionInstance.createBoolean("options.telemetry.button", 
        
        OptionInstance.cachedConstantTooltip(TELEMETRY_TOOLTIP), (caption, value) -> {
          Minecraft minecraft = Minecraft.getInstance();
          if (!minecraft.allowsTelemetry())
            return Component.translatable("options.telemetry.state.none"); 
          if (value && minecraft.extraTelemetryAvailable())
            return Component.translatable("options.telemetry.state.all"); 
          return Component.translatable("options.telemetry.state.minimal");
        }, false, OptionInstance.NO_ACTION);
    this



      
      .screenEffectScale = new OptionInstance("options.screenEffectScale", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_SCREEN_EFFECT), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE, 1.0D, OptionInstance.NO_ACTION);
    this







      
      .fovEffectScale = new OptionInstance("options.fovEffectScale", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_FOV_EFFECT), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE.xmap(Mth::square, Math::sqrt), Codec.doubleRange(0.0D, 1.0D), 1.0D, OptionInstance.NO_ACTION);
    this






      
      .darknessEffectScale = new OptionInstance("options.darknessEffectScale", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_DARKNESS_EFFECT), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE.xmap(Mth::square, Math::sqrt), 1.0D, OptionInstance.NO_ACTION);
    this



      
      .glintSpeed = new OptionInstance("options.glintSpeed", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_GLINT_SPEED), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE, 0.5D, OptionInstance.NO_ACTION);
    this



      
      .glintStrength = new OptionInstance("options.glintStrength", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_GLINT_STRENGTH), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE, 0.75D, OptionInstance.NO_ACTION);
    this



      
      .damageTiltStrength = new OptionInstance("options.damageTiltStrength", OptionInstance.cachedConstantTooltip(ACCESSIBILITY_TOOLTIP_DAMAGE_TILT_STRENGTH), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE, 1.0D, OptionInstance.NO_ACTION);
    this















      
      .gamma = new OptionInstance("options.gamma", OptionInstance.noTooltip(), (caption, value) -> {
          int progressValueToDisplay = (int)(value * 100.0D);
          if (progressValueToDisplay == 0)
            return genericValueLabel(caption, Component.translatable("options.gamma.min")); 
          if (progressValueToDisplay == 50)
            return genericValueLabel(caption, Component.translatable("options.gamma.default")); 
          if (progressValueToDisplay == 100)
            return genericValueLabel(caption, Component.translatable("options.gamma.max")); 
          return genericValueLabel(caption, progressValueToDisplay);
        }, OptionInstance.UnitDouble.INSTANCE, 0.5D, OptionInstance.NO_ACTION);
    this









      
      .guiScale = new OptionInstance<>("options.guiScale", OptionInstance.noTooltip(), (caption, value) -> (value == 0) ? Component.translatable("options.guiScale.auto") : Component.literal(Integer.toString(value.intValue())), new OptionInstance.ClampingLazyMaxIntRange(0, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (!minecraft.isRunning())
              return 2147483646; 
            return minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode());
          }, 2147483646), 0, paramInteger -> this.minecraft.resizeGui());
    this


      
      .particles = new OptionInstance<>("options.particles", OptionInstance.noTooltip(), (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(ParticleStatus.values()), ParticleStatus.LEGACY_CODEC), ParticleStatus.ALL, paramParticleStatus -> 
        
        setGraphicsPresetToCustom());
    this








      
      .narrator = new OptionInstance<>("options.narrator", OptionInstance.noTooltip(), (caption, value) -> {
          if (this.minecraft.getNarrator().isActive())
            return value.getName(); 
          return Component.translatable("options.narrator.notavailable");
        }, new OptionInstance.Enum<>(Arrays.asList(NarratorStatus.values()), NarratorStatus.LEGACY_CODEC), NarratorStatus.OFF, value -> 
        
        this.minecraft.getNarrator().updateNarratorStatus(value));
    this.languageCode = "en_us";
    this
      
      .soundDevice = new OptionInstance<>("options.audioDevice", OptionInstance.noTooltip(), (caption, value) -> {
          if ("".equals(value))
            return Component.translatable("options.audioDevice.default"); 
          if (value.startsWith("OpenAL Soft on "))
            return Component.literal(value.substring(SoundEngine.OPEN_AL_SOFT_PREFIX_LENGTH)); 
          return Component.literal(value);
        }, new OptionInstance.LazyEnum<>(() -> Stream.concat(Stream.of(""), Minecraft.getInstance().getSoundManager().getAvailableSoundDevices().stream()).toList(), device -> {
            if (!Minecraft.getInstance().isRunning() || isSoundDeviceDefault(device) || Minecraft.getInstance().getSoundManager().getAvailableSoundDevices().contains(device))
              return Optional.of(device); 
            return Optional.empty();
          }, (Codec<String>)Codec.STRING), "", paramString -> {
          SoundManager soundManager = Minecraft.getInstance().getSoundManager();
          soundManager.reload();
          soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        });
    this.onboardAccessibility = true;
    this


      
      .musicFrequency = new OptionInstance<>("options.music_frequency", OptionInstance.cachedConstantTooltip(MUSIC_FREQUENCY_TOOLTIP), (caption, value) -> value.caption(), new OptionInstance.Enum<>(Arrays.asList(MusicManager.MusicFrequency.values()), MusicManager.MusicFrequency.CODEC), MusicManager.MusicFrequency.DEFAULT, value -> 
        
        Minecraft.getInstance().getMusicManager().setMinutesBetweenSongs(value));
    this


      
      .musicToast = new OptionInstance<>("options.musicToast", value -> Tooltip.create(value.tooltip()), (caption, value) -> value.text(), new OptionInstance.Enum<>(Arrays.asList(MusicToastDisplayState.values()), MusicToastDisplayState.CODEC), MusicToastDisplayState.NEVER, value -> 
        
        this.minecraft.gui.toastManager().setMusicToastDisplayState(value));
    this.startedCleanly = true;
    this.minecraft = minecraft;
    this.optionsFile = new File(workingDirectory, "options.txt");
    boolean largeDistances = (Runtime.getRuntime().maxMemory() >= 1000000000L);
    this







      
      .renderDistance = new OptionInstance<>("options.renderDistance", OptionInstance.noTooltip(), (caption, value) -> genericValueLabel(caption, Component.translatable("options.chunks", new Object[] { value })), new OptionInstance.IntRange(2, largeDistances ? 32 : 16, false), 12, paramInteger -> setGraphicsPresetToCustom());
    this







      
      .simulationDistance = new OptionInstance<>("options.simulationDistance", OptionInstance.noTooltip(), (caption, value) -> genericValueLabel(caption, Component.translatable("options.chunks", new Object[] { value })), new OptionInstance.IntRange(SharedConstants.DEBUG_ALLOW_LOW_SIM_DISTANCE ? 2 : 5, largeDistances ? 32 : 16, false), 12, paramInteger -> setGraphicsPresetToCustom());
    this.syncWrites = (Util.getPlatform() == Util.OS.WINDOWS);
    load();
  }
  
  public OptionInstance<Double> sensitivity() {
    return this.sensitivity;
  }
  
  public OptionInstance<Integer> renderDistance() {
    return this.renderDistance;
  }
  
  public OptionInstance<Integer> simulationDistance() {
    return this.simulationDistance;
  }
  
  public OptionInstance<Double> entityDistanceScaling() {
    return this.entityDistanceScaling;
  }
  
  public OptionInstance<Integer> framerateLimit() {
    return this.framerateLimit;
  }
  
  private static final Component GRAPHICS_API_TOOLTIP = Component.translatable("options.graphicsApi.tooltip");
  
  private final OptionInstance<PreferredGraphicsApi> preferredGraphicsBackend;
  
  private boolean isApplyingGraphicsPreset;
  
  private final OptionInstance<GraphicsPreset> graphicsPreset;
  
  public OptionInstance<PreferredGraphicsApi> preferredGraphicsBackend() {
    return this.preferredGraphicsBackend;
  }
  
  public boolean isRestartRequiredToApplyVideoSettings() {
    return (this.preferredGraphicsBackend.get() != this.preferredGraphicsBackendFromStartup || this.exclusiveFullscreen.get() != this.exclusiveFullscreenFromStartup);
  }
  
  public void applyGraphicsPreset(GraphicsPreset value) {
    this.isApplyingGraphicsPreset = true;
    value.apply(this.minecraft);
    this.isApplyingGraphicsPreset = false;
  }
  
  public OptionInstance<GraphicsPreset> graphicsPreset() {
    return this.graphicsPreset;
  }
  
  private static final Component INACTIVITY_FPS_LIMIT_TOOLTIP_MINIMIZED = Component.translatable("options.inactivityFpsLimit.minimized.tooltip");
  
  private static final Component INACTIVITY_FPS_LIMIT_TOOLTIP_AFK = Component.translatable("options.inactivityFpsLimit.afk.tooltip");
  
  private final OptionInstance<InactivityFpsLimit> inactivityFpsLimit;
  
  private final OptionInstance<CloudStatus> cloudStatus;
  
  private final OptionInstance<Integer> cloudRange;
  
  public OptionInstance<InactivityFpsLimit> inactivityFpsLimit() {
    return this.inactivityFpsLimit;
  }
  
  public OptionInstance<CloudStatus> cloudStatus() {
    return this.cloudStatus;
  }
  
  public OptionInstance<Integer> cloudRange() {
    return this.cloudRange;
  }
  
  private static final Component GRAPHICS_TOOLTIP_WEATHER_RADIUS = Component.translatable("options.weatherRadius.tooltip");
  
  private final OptionInstance<Integer> weatherRadius;
  
  public OptionInstance<Integer> weatherRadius() {
    return this.weatherRadius;
  }
  
  private static final Component GRAPHICS_TOOLTIP_CUTOUT_LEAVES = Component.translatable("options.cutoutLeaves.tooltip");
  
  private final OptionInstance<Boolean> cutoutLeaves;
  
  public OptionInstance<Boolean> cutoutLeaves() {
    return this.cutoutLeaves;
  }
  
  private static final Component GRAPHICS_TOOLTIP_VIGNETTE = Component.translatable("options.vignette.tooltip");
  
  private final OptionInstance<Boolean> vignette;
  
  public OptionInstance<Boolean> vignette() {
    return this.vignette;
  }
  
  private static final Component GRAPHICS_TOOLTIP_IMPROVED_TRANSPARENCY = Component.translatable("options.improvedTransparency.tooltip");
  
  private final OptionInstance<Boolean> improvedTransparency;
  
  private final OptionInstance<Boolean> ambientOcclusion;
  
  public OptionInstance<Boolean> improvedTransparency() {
    return this.improvedTransparency;
  }
  
  public OptionInstance<Boolean> ambientOcclusion() {
    return this.ambientOcclusion;
  }
  
  private static final Component GRAPHICS_TOOLTIP_CHUNK_FADE = Component.translatable("options.chunkFade.tooltip");
  
  private final OptionInstance<Double> chunkSectionFadeInTime;
  
  public OptionInstance<Double> chunkSectionFadeInTime() {
    return this.chunkSectionFadeInTime;
  }
  
  private static final Component PRIORITIZE_CHUNK_TOOLTIP_NONE = Component.translatable("options.prioritizeChunkUpdates.none.tooltip");
  
  private static final Component PRIORITIZE_CHUNK_TOOLTIP_PLAYER_AFFECTED = Component.translatable("options.prioritizeChunkUpdates.byPlayer.tooltip");
  
  private static final Component PRIORITIZE_CHUNK_TOOLTIP_NEARBY = Component.translatable("options.prioritizeChunkUpdates.nearby.tooltip");
  
  private final OptionInstance<PrioritizeChunkUpdates> prioritizeChunkUpdates;
  
  public List<String> resourcePacks;
  
  public List<String> incompatibleResourcePacks;
  
  private final OptionInstance<ChatVisiblity> chatVisibility;
  
  private final OptionInstance<Double> chatOpacity;
  
  private final OptionInstance<Double> chatLineSpacing;
  
  public OptionInstance<PrioritizeChunkUpdates> prioritizeChunkUpdates() {
    return this.prioritizeChunkUpdates;
  }
  
  public void updateResourcePacks(PackRepository packRepository) {
    ImmutableList immutableList1 = ImmutableList.copyOf(this.resourcePacks);
    this.resourcePacks.clear();
    this.incompatibleResourcePacks.clear();
    for (Pack entry : packRepository.getSelectedPacks()) {
      if (!entry.isFixedPosition()) {
        this.resourcePacks.add(entry.getId());
        if (!entry.getCompatibility().isCompatible())
          this.incompatibleResourcePacks.add(entry.getId()); 
      } 
    } 
    save();
    ImmutableList immutableList2 = ImmutableList.copyOf(this.resourcePacks);
    if (!immutableList2.equals(immutableList1))
      this.minecraft.reloadResourcePacks(); 
  }
  
  public OptionInstance<ChatVisiblity> chatVisibility() {
    return this.chatVisibility;
  }
  
  public OptionInstance<Double> chatOpacity() {
    return this.chatOpacity;
  }
  
  public OptionInstance<Double> chatLineSpacing() {
    return this.chatLineSpacing;
  }
  
  private static final Component MENU_BACKGROUND_BLURRINESS_TOOLTIP = Component.translatable("options.accessibility.menu_background_blurriness.tooltip");
  
  private static final int BLURRINESS_DEFAULT_VALUE = 5;
  
  private final OptionInstance<Integer> menuBackgroundBlurriness;
  
  private final OptionInstance<Double> textBackgroundOpacity;
  
  private final OptionInstance<Double> panoramaSpeed;
  
  public OptionInstance<Integer> menuBackgroundBlurriness() {
    return this.menuBackgroundBlurriness;
  }
  
  public int getMenuBackgroundBlurriness() {
    return menuBackgroundBlurriness().get();
  }
  
  public OptionInstance<Double> textBackgroundOpacity() {
    return this.textBackgroundOpacity;
  }
  
  public OptionInstance<Double> panoramaSpeed() {
    return this.panoramaSpeed;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_CONTRAST_MODE = Component.translatable("options.accessibility.high_contrast.tooltip");
  
  private final OptionInstance<Boolean> highContrast;
  
  public OptionInstance<Boolean> highContrast() {
    return this.highContrast;
  }
  
  private static final Component HIGH_CONTRAST_BLOCK_OUTLINE_TOOLTIP = Component.translatable("options.accessibility.high_contrast_block_outline.tooltip");
  
  private final OptionInstance<Boolean> highContrastBlockOutline;
  
  private final OptionInstance<Boolean> narratorHotkey;
  
  public String fullscreenVideoModeString;
  
  public boolean hideServerAddress;
  
  public boolean advancedItemTooltips;
  
  public boolean pauseOnLostFocus;
  
  private final Set<PlayerModelPart> modelParts;
  
  private final OptionInstance<HumanoidArm> mainHand;
  
  public int overrideWidth;
  
  public int overrideHeight;
  
  private final OptionInstance<Double> chatScale;
  
  private final OptionInstance<Double> chatWidth;
  
  private final OptionInstance<Double> chatHeightUnfocused;
  
  private final OptionInstance<Double> chatHeightFocused;
  
  private final OptionInstance<Double> chatDelay;
  
  public OptionInstance<Boolean> highContrastBlockOutline() {
    return this.highContrastBlockOutline;
  }
  
  public OptionInstance<Boolean> narratorHotkey() {
    return this.narratorHotkey;
  }
  
  public OptionInstance<HumanoidArm> mainHand() {
    return this.mainHand;
  }
  
  public OptionInstance<Double> chatScale() {
    return this.chatScale;
  }
  
  public OptionInstance<Double> chatWidth() {
    return this.chatWidth;
  }
  
  public OptionInstance<Double> chatHeightUnfocused() {
    return this.chatHeightUnfocused;
  }
  
  public OptionInstance<Double> chatHeightFocused() {
    return this.chatHeightFocused;
  }
  
  public OptionInstance<Double> chatDelay() {
    return this.chatDelay;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_NOTIFICATION_DISPLAY_TIME = Component.translatable("options.notifications.display_time.tooltip");
  
  private final OptionInstance<Double> notificationDisplayTime;
  
  private final OptionInstance<Integer> mipmapLevels;
  
  public OptionInstance<Double> notificationDisplayTime() {
    return this.notificationDisplayTime;
  }
  
  public OptionInstance<Integer> mipmapLevels() {
    return this.mipmapLevels;
  }
  
  private static final Component GRAPHICS_TOOLTIP_ANISOTROPIC_FILTERING = Component.translatable("options.maxAnisotropy.tooltip");
  
  private final OptionInstance<Integer> maxAnisotropyBit;
  
  public OptionInstance<Integer> maxAnisotropyBit() {
    return this.maxAnisotropyBit;
  }
  
  public int maxAnisotropyValue() {
    return Math.min(1 << this.maxAnisotropyBit.get(), RenderSystem.getDevice().getDeviceInfo().limits().maxAnisotropy());
  }
  
  private static final Component FILTERING_NONE_TOOLTIP = Component.translatable("options.textureFiltering.none.tooltip");
  
  private static final Component FILTERING_RGSS_TOOLTIP = Component.translatable("options.textureFiltering.rgss.tooltip");
  
  private static final Component FILTERING_ANISOTROPIC_TOOLTIP = Component.translatable("options.textureFiltering.anisotropic.tooltip");
  
  private final OptionInstance<TextureFilteringMethod> textureFiltering;
  
  private boolean useNativeTransport;
  
  private final OptionInstance<AttackIndicatorStatus> attackIndicator;
  
  public TutorialSteps tutorialStep;
  
  public boolean joinedFirstServer;
  
  private final OptionInstance<Integer> biomeBlendRadius;
  
  private final OptionInstance<Double> mouseWheelSensitivity;
  
  private final OptionInstance<Boolean> rawMouseInput;
  
  public OptionInstance<TextureFilteringMethod> textureFiltering() {
    return this.textureFiltering;
  }
  
  public OptionInstance<AttackIndicatorStatus> attackIndicator() {
    return this.attackIndicator;
  }
  
  public OptionInstance<Integer> biomeBlendRadius() {
    return this.biomeBlendRadius;
  }
  
  private static double logMouse(int value) {
    return Math.pow(10.0D, (double)value / 100.0D);
  }
  
  private static int unlogMouse(double value) {
    return Mth.floor(Math.log10(value) * 100.0D);
  }
  
  public OptionInstance<Double> mouseWheelSensitivity() {
    return this.mouseWheelSensitivity;
  }
  
  public OptionInstance<Boolean> rawMouseInput() {
    return this.rawMouseInput;
  }
  
  private static final Component ALLOW_CURSOR_CHANGES_TOOLTIP = Component.translatable("options.allowCursorChanges.tooltip");
  
  private final OptionInstance<Boolean> allowCursorChanges;
  
  public int glDebugVerbosity;
  
  private final OptionInstance<Boolean> autoJump;
  
  public OptionInstance<Boolean> allowCursorChanges() {
    return this.allowCursorChanges;
  }
  
  public OptionInstance<Boolean> autoJump() {
    return this.autoJump;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_ROTATE_WITH_MINECART = Component.translatable("options.rotateWithMinecart.tooltip");
  
  private final OptionInstance<Boolean> rotateWithMinecart;
  
  private final OptionInstance<Boolean> operatorItemsTab;
  
  private final OptionInstance<Boolean> autoSuggestions;
  
  private final OptionInstance<Boolean> chatColors;
  
  private final OptionInstance<Boolean> chatLinks;
  
  private final OptionInstance<Boolean> chatLinksPrompt;
  
  private final OptionInstance<Boolean> enableVsync;
  
  private final OptionInstance<Boolean> entityShadows;
  
  private final OptionInstance<Boolean> forceUnicodeFont;
  
  private final OptionInstance<Boolean> japaneseGlyphVariants;
  
  private final OptionInstance<Boolean> invertXMouse;
  
  private final OptionInstance<Boolean> invertYMouse;
  
  private final OptionInstance<Boolean> discreteMouseScroll;
  
  public OptionInstance<Boolean> rotateWithMinecart() {
    return this.rotateWithMinecart;
  }
  
  public OptionInstance<Boolean> operatorItemsTab() {
    return this.operatorItemsTab;
  }
  
  public OptionInstance<Boolean> autoSuggestions() {
    return this.autoSuggestions;
  }
  
  public OptionInstance<Boolean> chatColors() {
    return this.chatColors;
  }
  
  public OptionInstance<Boolean> chatLinks() {
    return this.chatLinks;
  }
  
  public OptionInstance<Boolean> chatLinksPrompt() {
    return this.chatLinksPrompt;
  }
  
  public OptionInstance<Boolean> enableVsync() {
    return this.enableVsync;
  }
  
  public OptionInstance<Boolean> entityShadows() {
    return this.entityShadows;
  }
  
  private static void updateFontOptions() {
    Minecraft instance = Minecraft.getInstance();
    if (instance.getWindow() != null) {
      instance.updateFontOptions();
      instance.resizeGui();
    } 
  }
  
  public OptionInstance<Boolean> forceUnicodeFont() {
    return this.forceUnicodeFont;
  }
  
  private static boolean japaneseGlyphVariantsDefault() {
    return Locale.getDefault().getLanguage().equalsIgnoreCase("ja");
  }
  
  public OptionInstance<Boolean> japaneseGlyphVariants() {
    return this.japaneseGlyphVariants;
  }
  
  public OptionInstance<Boolean> invertMouseX() {
    return this.invertXMouse;
  }
  
  public OptionInstance<Boolean> invertMouseY() {
    return this.invertYMouse;
  }
  
  public OptionInstance<Boolean> discreteMouseScroll() {
    return this.discreteMouseScroll;
  }
  
  private static final Component REALMS_NOTIFICATIONS_TOOLTIP = Component.translatable("options.realmsNotifications.tooltip");
  
  private final OptionInstance<Boolean> realmsNotifications;
  
  public OptionInstance<Boolean> realmsNotifications() {
    return this.realmsNotifications;
  }
  
  private static final Component ALLOW_SERVER_LISTING_TOOLTIP = Component.translatable("options.allowServerListing.tooltip");
  
  private final OptionInstance<Boolean> allowServerListing;
  
  private final OptionInstance<Boolean> reducedDebugInfo;
  
  public OptionInstance<Boolean> allowServerListing() {
    return this.allowServerListing;
  }
  
  public OptionInstance<Boolean> reducedDebugInfo() {
    return this.reducedDebugInfo;
  }
  
  private static final Component IN_GAME_NOTIFICATION_TOOLTIP = Component.translatable("options.inGameNotification.tooltip");
  
  private final OptionInstance<Boolean> inGameNotification;
  
  private final OptionInstance<PresenceSharing> sharePresence;
  
  private final Map<SoundSource, OptionInstance<Double>> soundSourceVolumes;
  
  public OptionInstance<Boolean> inGameNotification() {
    return this.inGameNotification;
  }
  
  public OptionInstance<PresenceSharing> sharePresence() {
    return this.sharePresence;
  }
  
  public final float getFinalSoundSourceVolume(SoundSource source) {
    if (source == SoundSource.MASTER)
      return getSoundSourceVolume(source); 
    return getSoundSourceVolume(source) * getSoundSourceVolume(SoundSource.MASTER);
  }
  
  public final float getSoundSourceVolume(SoundSource source) {
    return getSoundSourceOptionInstance(source).get().floatValue();
  }
  
  public final OptionInstance<Double> getSoundSourceOptionInstance(SoundSource source) {
    return Objects.<OptionInstance<Double>>requireNonNull(this.soundSourceVolumes.get(source));
  }
  
  private OptionInstance<Double> createSoundSliderOptionInstance(String captionId, SoundSource category) {
    return new OptionInstance<>(captionId, OptionInstance.noTooltip(), Options::percentValueOrOffLabel, OptionInstance.UnitDouble.INSTANCE, 1.0D, value -> {
          Minecraft minecraft = Minecraft.getInstance();
          SoundManager soundManager = minecraft.getSoundManager();
          if ((category == SoundSource.MASTER || category == SoundSource.MUSIC) && getFinalSoundSourceVolume(SoundSource.MUSIC) > 0.0F)
            minecraft.getMusicManager().showNowPlayingToastIfNeeded(); 
          soundManager.refreshCategoryVolume(category);
          if (minecraft.level == null)
            SoundPreviewHandler.preview(soundManager, category, value.floatValue()); 
        });
  }
  
  private static final Component CLOSED_CAPTIONS_TOOLTIP = Component.translatable("options.showSubtitles.tooltip");
  
  private final OptionInstance<Boolean> showSubtitles;
  
  public OptionInstance<Boolean> showSubtitles() {
    return this.showSubtitles;
  }
  
  private static final Component DIRECTIONAL_AUDIO_TOOLTIP_ON = Component.translatable("options.directionalAudio.on.tooltip");
  
  private static final Component DIRECTIONAL_AUDIO_TOOLTIP_OFF = Component.translatable("options.directionalAudio.off.tooltip");
  
  private final OptionInstance<Boolean> directionalAudio;
  
  private final OptionInstance<Boolean> backgroundForChatOnly;
  
  private final OptionInstance<Boolean> fullscreen;
  
  private boolean exclusiveFullscreenFromStartup;
  
  public OptionInstance<Boolean> directionalAudio() {
    return this.directionalAudio;
  }
  
  public OptionInstance<Boolean> backgroundForChatOnly() {
    return this.backgroundForChatOnly;
  }
  
  public OptionInstance<Boolean> fullscreen() {
    return this.fullscreen;
  }
  
  private static final Component TOOLTIP_EXCLUSIVE_FULLSCREEN_WARNING = Component.translatable("options.exclusiveFullscreen.warningTooltip");
  
  private final OptionInstance<Boolean> exclusiveFullscreen;
  
  private final OptionInstance<Boolean> bobView;
  
  public OptionInstance<Boolean> exclusiveFullscreen() {
    return this.exclusiveFullscreen;
  }
  
  public OptionInstance<Boolean> bobView() {
    return this.bobView;
  }
  
  private static final Component KEY_TOGGLE = Component.translatable("options.key.toggle");
  
  private static final Component KEY_HOLD = Component.translatable("options.key.hold");
  
  private final OptionInstance<Boolean> toggleCrouch;
  
  private final OptionInstance<Boolean> toggleSprint;
  
  private final OptionInstance<Boolean> toggleAttack;
  
  private final OptionInstance<Boolean> toggleUse;
  
  public OptionInstance<Boolean> toggleCrouch() {
    return this.toggleCrouch;
  }
  
  public OptionInstance<Boolean> toggleSprint() {
    return this.toggleSprint;
  }
  
  public OptionInstance<Boolean> toggleAttack() {
    return this.toggleAttack;
  }
  
  public OptionInstance<Boolean> toggleUse() {
    return this.toggleUse;
  }
  
  private static final Component SPRINT_WINDOW_TOOLTIP = Component.translatable("options.sprintWindow.tooltip");
  
  private final OptionInstance<Integer> sprintWindow;
  
  public boolean skipMultiplayerWarning;
  
  public boolean skipFriendsListPromo;
  
  public OptionInstance<Integer> sprintWindow() {
    return this.sprintWindow;
  }
  
  private static final Component CHAT_TOOLTIP_HIDE_MATCHED_NAMES = Component.translatable("options.hideMatchedNames.tooltip");
  
  private final OptionInstance<Boolean> hideMatchedNames;
  
  private final OptionInstance<Boolean> showAutosaveIndicator;
  
  public OptionInstance<Boolean> hideMatchedNames() {
    return this.hideMatchedNames;
  }
  
  public OptionInstance<Boolean> showAutosaveIndicator() {
    return this.showAutosaveIndicator;
  }
  
  private static final Component CHAT_TOOLTIP_ONLY_SHOW_SECURE = Component.translatable("options.onlyShowSecureChat.tooltip");
  
  private final OptionInstance<Boolean> onlyShowSecureChat;
  
  public OptionInstance<Boolean> onlyShowSecureChat() {
    return this.onlyShowSecureChat;
  }
  
  private static final Component CHAT_TOOLTIP_SAVE_DRAFTS = Component.translatable("options.chat.drafts.tooltip");
  
  private final OptionInstance<Boolean> saveChatDrafts;
  
  public final KeyMapping keyUp;
  
  public final KeyMapping keyLeft;
  
  public final KeyMapping keyDown;
  
  public final KeyMapping keyRight;
  
  public final KeyMapping keyJump;
  
  public final KeyMapping keyShift;
  
  public final KeyMapping keySprint;
  
  public final KeyMapping keyInventory;
  
  public final KeyMapping keySwapOffhand;
  
  public final KeyMapping keyDrop;
  
  public final KeyMapping keyUse;
  
  public final KeyMapping keyAttack;
  
  public final KeyMapping keyPickItem;
  
  public final KeyMapping keyChat;
  
  public final KeyMapping keyPlayerList;
  
  public final KeyMapping keyCommand;
  
  public final KeyMapping keyFriends;
  
  public final KeyMapping keySocialInteractions;
  
  public final KeyMapping keyScreenshot;
  
  public final KeyMapping keyTogglePerspective;
  
  public final KeyMapping keySmoothCamera;
  
  public final KeyMapping keyFullscreen;
  
  public final KeyMapping keyAdvancements;
  
  public final KeyMapping keyQuickActions;
  
  public final KeyMapping keyToggleGui;
  
  public final KeyMapping keyToggleSpectatorShaderEffects;
  
  public final KeyMapping[] keyHotbarSlots;
  
  public final KeyMapping keySaveHotbarActivator;
  
  public final KeyMapping keyLoadHotbarActivator;
  
  public final KeyMapping keySpectatorOutlines;
  
  public final KeyMapping keySpectatorHotbar;
  
  public final KeyMapping keyDebugOverlay;
  
  public final KeyMapping keyDebugModifier;
  
  public final KeyMapping keyDebugCrash;
  
  public final KeyMapping keyDebugReloadChunk;
  
  public final KeyMapping keyDebugShowHitboxes;
  
  public final KeyMapping keyDebugClearChat;
  
  public final KeyMapping keyDebugShowChunkBorders;
  
  public final KeyMapping keyDebugShowAdvancedTooltips;
  
  public final KeyMapping keyDebugCopyRecreateCommand;
  
  public final KeyMapping keyDebugSpectate;
  
  public final KeyMapping keyDebugSwitchGameMode;
  
  public final KeyMapping keyDebugDebugOptions;
  
  public final KeyMapping keyDebugFocusPause;
  
  public final KeyMapping keyDebugDumpDynamicTextures;
  
  public final KeyMapping keyDebugReloadResourcePacks;
  
  public final KeyMapping keyDebugProfiling;
  
  public final KeyMapping keyDebugCopyLocation;
  
  public final KeyMapping keyDebugDumpVersion;
  
  public final KeyMapping keyDebugPofilingChart;
  
  public final KeyMapping keyDebugFpsCharts;
  
  public final KeyMapping keyDebugNetworkCharts;
  
  public final KeyMapping keyDebugLightmapTexture;
  
  public final KeyMapping[] debugKeys;
  
  public final KeyMapping[] keyMappings;
  
  protected Minecraft minecraft;
  
  private final File optionsFile;
  
  private CameraType cameraType;
  
  public String lastMpIp;
  
  public boolean smoothCamera;
  
  private final OptionInstance<Integer> fov;
  
  public OptionInstance<Boolean> saveChatDrafts() {
    return this.saveChatDrafts;
  }
  
  private void setGraphicsPresetToCustom() {
    if (this.isApplyingGraphicsPreset)
      return; 
    this.graphicsPreset.set(GraphicsPreset.CUSTOM);
    Screen screen = this.minecraft.gui.screen();
    if (screen instanceof OptionsSubScreen) {
      OptionsSubScreen optionsSubScreen = (OptionsSubScreen)screen;
      optionsSubScreen.resetOption(this.graphicsPreset);
    } 
  }
  
  public OptionInstance<Integer> fov() {
    return this.fov;
  }
  
  private static final Component TELEMETRY_TOOLTIP = Component.translatable("options.telemetry.button.tooltip", new Object[] { Component.translatable("options.telemetry.state.minimal"), Component.translatable("options.telemetry.state.all") });
  
  private final OptionInstance<Boolean> telemetryOptInExtra;
  
  public OptionInstance<Boolean> telemetryOptInExtra() {
    return this.telemetryOptInExtra;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_SCREEN_EFFECT = Component.translatable("options.screenEffectScale.tooltip");
  
  private final OptionInstance<Double> screenEffectScale;
  
  public OptionInstance<Double> screenEffectScale() {
    return this.screenEffectScale;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_FOV_EFFECT = Component.translatable("options.fovEffectScale.tooltip");
  
  private final OptionInstance<Double> fovEffectScale;
  
  public OptionInstance<Double> fovEffectScale() {
    return this.fovEffectScale;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_DARKNESS_EFFECT = Component.translatable("options.darknessEffectScale.tooltip");
  
  private final OptionInstance<Double> darknessEffectScale;
  
  public OptionInstance<Double> darknessEffectScale() {
    return this.darknessEffectScale;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_GLINT_SPEED = Component.translatable("options.glintSpeed.tooltip");
  
  private final OptionInstance<Double> glintSpeed;
  
  public OptionInstance<Double> glintSpeed() {
    return this.glintSpeed;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_GLINT_STRENGTH = Component.translatable("options.glintStrength.tooltip");
  
  private final OptionInstance<Double> glintStrength;
  
  public OptionInstance<Double> glintStrength() {
    return this.glintStrength;
  }
  
  private static final Component ACCESSIBILITY_TOOLTIP_DAMAGE_TILT_STRENGTH = Component.translatable("options.damageTiltStrength.tooltip");
  
  private final OptionInstance<Double> damageTiltStrength;
  
  private final OptionInstance<Double> gamma;
  
  public static final int AUTO_GUI_SCALE = 0;
  
  private static final int MAX_GUI_SCALE_INCLUSIVE = 2147483646;
  
  private final OptionInstance<Integer> guiScale;
  
  private final OptionInstance<ParticleStatus> particles;
  
  private final OptionInstance<NarratorStatus> narrator;
  
  public String languageCode;
  
  private final OptionInstance<String> soundDevice;
  
  public boolean onboardAccessibility;
  
  public OptionInstance<Double> damageTiltStrength() {
    return this.damageTiltStrength;
  }
  
  public OptionInstance<Double> gamma() {
    return this.gamma;
  }
  
  public OptionInstance<Integer> guiScale() {
    return this.guiScale;
  }
  
  public OptionInstance<ParticleStatus> particles() {
    return this.particles;
  }
  
  public OptionInstance<NarratorStatus> narrator() {
    return this.narrator;
  }
  
  public OptionInstance<String> soundDevice() {
    return this.soundDevice;
  }
  
  public void onboardingAccessibilityFinished() {
    this.onboardAccessibility = false;
    save();
  }
  
  private static final Component MUSIC_FREQUENCY_TOOLTIP = Component.translatable("options.music_frequency.tooltip");
  
  private final OptionInstance<MusicManager.MusicFrequency> musicFrequency;
  
  private final OptionInstance<MusicToastDisplayState> musicToast;
  
  public boolean syncWrites;
  
  public boolean startedCleanly;
  
  public OptionInstance<MusicManager.MusicFrequency> musicFrequency() {
    return this.musicFrequency;
  }
  
  public OptionInstance<MusicToastDisplayState> musicToast() {
    return this.musicToast;
  }
  
  public float getBackgroundOpacity(float defaultOpacity) {
    return this.backgroundForChatOnly.get() ? defaultOpacity : textBackgroundOpacity().get().floatValue();
  }
  
  public int getBackgroundColor(float defaultOpacity) {
    return ARGB.colorFromFloat(getBackgroundOpacity(defaultOpacity), 0.0F, 0.0F, 0.0F);
  }
  
  public int getBackgroundColor(int defaultColor) {
    return this.backgroundForChatOnly.get() ? defaultColor : ARGB.colorFromFloat(this.textBackgroundOpacity.get().floatValue(), 0.0F, 0.0F, 0.0F);
  }
  
  private void processDumpedOptions(OptionAccess access) {
    access.process("ao", this.ambientOcclusion);
    access.process("biomeBlendRadius", this.biomeBlendRadius);
    access.process("chunkSectionFadeInTime", this.chunkSectionFadeInTime);
    access.process("cutoutLeaves", this.cutoutLeaves);
    access.process("enableVsync", this.enableVsync);
    access.process("entityDistanceScaling", this.entityDistanceScaling);
    access.process("entityShadows", this.entityShadows);
    access.process("forceUnicodeFont", this.forceUnicodeFont);
    access.process("japaneseGlyphVariants", this.japaneseGlyphVariants);
    access.process("fov", this.fov);
    access.process("fovEffectScale", this.fovEffectScale);
    access.process("darknessEffectScale", this.darknessEffectScale);
    access.process("glintSpeed", this.glintSpeed);
    access.process("glintStrength", this.glintStrength);
    access.process("preferredGraphicsBackend", this.preferredGraphicsBackend);
    access.process("graphicsPreset", this.graphicsPreset);
    access.process("prioritizeChunkUpdates", this.prioritizeChunkUpdates);
    access.process("fullscreen", this.fullscreen);
    access.process("exclusiveFullscreen", this.exclusiveFullscreen);
    access.process("gamma", this.gamma);
    access.process("guiScale", this.guiScale);
    access.process("maxAnisotropyBit", this.maxAnisotropyBit);
    access.process("textureFiltering", this.textureFiltering);
    access.process("maxFps", this.framerateLimit);
    access.process("improvedTransparency", this.improvedTransparency);
    access.process("inactivityFpsLimit", this.inactivityFpsLimit);
    access.process("mipmapLevels", this.mipmapLevels);
    access.process("narrator", this.narrator);
    access.process("particles", this.particles);
    access.process("reducedDebugInfo", this.reducedDebugInfo);
    access.process("renderClouds", this.cloudStatus);
    access.process("cloudRange", this.cloudRange);
    access.process("renderDistance", this.renderDistance);
    access.process("simulationDistance", this.simulationDistance);
    access.process("screenEffectScale", this.screenEffectScale);
    access.process("soundDevice", this.soundDevice);
    access.process("vignette", this.vignette);
    access.process("weatherRadius", this.weatherRadius);
  }
  
  private void processOptions(FieldAccess access) {
    processDumpedOptions(access);
    access.process("autoJump", this.autoJump);
    access.process("rotateWithMinecart", this.rotateWithMinecart);
    access.process("operatorItemsTab", this.operatorItemsTab);
    access.process("autoSuggestions", this.autoSuggestions);
    access.process("chatColors", this.chatColors);
    access.process("chatLinks", this.chatLinks);
    access.process("chatLinksPrompt", this.chatLinksPrompt);
    access.process("discrete_mouse_scroll", this.discreteMouseScroll);
    access.process("invertXMouse", this.invertXMouse);
    access.process("invertYMouse", this.invertYMouse);
    access.process("realmsNotifications", this.realmsNotifications);
    access.process("showSubtitles", this.showSubtitles);
    access.process("directionalAudio", this.directionalAudio);
    access.process("bobView", this.bobView);
    access.process("toggleCrouch", this.toggleCrouch);
    access.process("toggleSprint", this.toggleSprint);
    access.process("toggleAttack", this.toggleAttack);
    access.process("toggleUse", this.toggleUse);
    access.process("sprintWindow", this.sprintWindow);
    access.process("darkMojangStudiosBackground", this.darkMojangStudiosBackground);
    access.process("hideLightningFlashes", this.hideLightningFlash);
    access.process("hideSplashTexts", this.hideSplashTexts);
    access.process("mouseSensitivity", this.sensitivity);
    access.process("damageTiltStrength", this.damageTiltStrength);
    access.process("highContrast", this.highContrast);
    access.process("highContrastBlockOutline", this.highContrastBlockOutline);
    access.process("narratorHotkey", this.narratorHotkey);
    Objects.requireNonNull(GSON);
    this.resourcePacks = access.<List<String>>process("resourcePacks", this.resourcePacks, Options::readListOfStrings, GSON::toJson);
    Objects.requireNonNull(GSON);
    this.incompatibleResourcePacks = access.<List<String>>process("incompatibleResourcePacks", this.incompatibleResourcePacks, Options::readListOfStrings, GSON::toJson);
    this.lastMpIp = access.process("lastServer", this.lastMpIp);
    this.languageCode = access.process("lang", this.languageCode);
    access.process("chatVisibility", this.chatVisibility);
    access.process("chatOpacity", this.chatOpacity);
    access.process("chatLineSpacing", this.chatLineSpacing);
    access.process("textBackgroundOpacity", this.textBackgroundOpacity);
    access.process("backgroundForChatOnly", this.backgroundForChatOnly);
    this.hideServerAddress = access.process("hideServerAddress", this.hideServerAddress);
    this.advancedItemTooltips = access.process("advancedItemTooltips", this.advancedItemTooltips);
    this.pauseOnLostFocus = access.process("pauseOnLostFocus", this.pauseOnLostFocus);
    this.overrideWidth = access.process("overrideWidth", this.overrideWidth);
    this.overrideHeight = access.process("overrideHeight", this.overrideHeight);
    access.process("chatHeightFocused", this.chatHeightFocused);
    access.process("chatDelay", this.chatDelay);
    access.process("chatHeightUnfocused", this.chatHeightUnfocused);
    access.process("chatScale", this.chatScale);
    access.process("chatWidth", this.chatWidth);
    access.process("notificationDisplayTime", this.notificationDisplayTime);
    this.useNativeTransport = access.process("useNativeTransport", this.useNativeTransport);
    access.process("mainHand", this.mainHand);
    access.process("attackIndicator", this.attackIndicator);
    this.tutorialStep = access.<TutorialSteps>process("tutorialStep", this.tutorialStep, TutorialSteps::getByName, TutorialSteps::getName);
    access.process("mouseWheelSensitivity", this.mouseWheelSensitivity);
    access.process("rawMouseInput", this.rawMouseInput);
    access.process("allowCursorChanges", this.allowCursorChanges);
    this.glDebugVerbosity = access.process("glDebugVerbosity", this.glDebugVerbosity);
    this.skipMultiplayerWarning = access.process("skipMultiplayerWarning", this.skipMultiplayerWarning);
    this.skipFriendsListPromo = access.process("skipFriendsListPromo", this.skipFriendsListPromo);
    access.process("hideMatchedNames", this.hideMatchedNames);
    this.joinedFirstServer = access.process("joinedFirstServer", this.joinedFirstServer);
    this.syncWrites = access.process("syncChunkWrites", this.syncWrites);
    access.process("showAutosaveIndicator", this.showAutosaveIndicator);
    access.process("allowServerListing", this.allowServerListing);
    access.process("inGameNotification", this.inGameNotification);
    access.process("sharePresence", this.sharePresence);
    access.process("onlyShowSecureChat", this.onlyShowSecureChat);
    access.process("saveChatDrafts", this.saveChatDrafts);
    access.process("panoramaScrollSpeed", this.panoramaSpeed);
    access.process("telemetryOptInExtra", this.telemetryOptInExtra);
    this.onboardAccessibility = access.process("onboardAccessibility", this.onboardAccessibility);
    access.process("menuBackgroundBlurriness", this.menuBackgroundBlurriness);
    this.startedCleanly = access.process("startedCleanly", this.startedCleanly);
    access.process("musicToast", this.musicToast);
    access.process("musicFrequency", this.musicFrequency);
    for (KeyMapping keyMapping : this.keyMappings) {
      String currentValue = keyMapping.saveString();
      String newValue = access.process("key_" + keyMapping.getName(), currentValue);
      if (!currentValue.equals(newValue))
        keyMapping.setKey(InputConstants.getKey(newValue)); 
    } 
    for (SoundSource source : SoundSource.values())
      access.process("soundCategory_" + source.getName(), (OptionInstance)this.soundSourceVolumes.get(source)); 
    for (PlayerModelPart part : PlayerModelPart.values()) {
      boolean wasEnabled = this.modelParts.contains(part);
      boolean isEnabled = access.process("modelPart_" + part.getId(), wasEnabled);
      if (isEnabled != wasEnabled)
        setModelPart(part, isEnabled); 
    } 
  }
  
  public void load() {
    try {
      if (!this.optionsFile.exists())
        return; 
      CompoundTag rawOptions = new CompoundTag();
      try (BufferedReader reader = Files.newReader(this.optionsFile, StandardCharsets.UTF_8)) {
        reader.lines().forEach(line -> {
              try {
                Iterator<String> iterator = OPTION_SPLITTER.split(line).iterator();
                rawOptions.putString(iterator.next(), iterator.next());
              } catch (Exception ignored) {
                LOGGER.warn("Skipping bad option: {}", line);
              } 
            });
      } 
      final CompoundTag options = dataFix(rawOptions);
      processOptions(new FieldAccess(this) {
            private String getValue(String name) {
              Tag tag = options.get(name);
              if (tag == null)
                return null; 
              if (tag instanceof StringTag) {
                StringTag stringTag = (StringTag)tag;
                try {
                  String str1 = stringTag.value(), value = str1;
                  return value;
                } catch (Throwable e) {
                  throw new MatchException(e.toString(), e);
                } 
              } 
              throw new IllegalStateException("Cannot read field of wrong type, expected string: " + String.valueOf(tag));
            }
            
            public <T> void process(String name, OptionInstance<T> option) {
              String result = getValue(name);
              if (result != null) {
                JsonElement element = LenientJsonParser.parse(result.isEmpty() ? "\"\"" : result);
                Objects.requireNonNull(option);
                option.codec().parse((DynamicOps)JsonOps.INSTANCE, element).ifError(error -> Options.LOGGER.error("Error parsing option value {} for option {}: {}", result, option, error.message())).ifSuccess(option::set);
              } 
            }
            
            public int process(String name, int current) {
              String result = getValue(name);
              if (result != null)
                try {
                  return Integer.parseInt(result);
                } catch (NumberFormatException e) {
                  Options.LOGGER.warn("Invalid integer value for option {} = {}", name, result, e);
                }  
              return current;
            }
            
            public boolean process(String name, boolean current) {
              String result = getValue(name);
              return (result != null) ? Options.isTrue(result) : current;
            }
            
            public String process(String name, String current) {
              return (String)MoreObjects.firstNonNull(getValue(name), current);
            }
            
            public float process(String name, float current) {
              String result = getValue(name);
              if (result != null) {
                if (Options.isTrue(result))
                  return 1.0F; 
                if (Options.isFalse(result))
                  return 0.0F; 
                try {
                  return Float.parseFloat(result);
                } catch (NumberFormatException e) {
                  Options.LOGGER.warn("Invalid floating point value for option {} = {}", name, result, e);
                } 
              } 
              return current;
            }
            
            public <T> T process(String name, T current, Function<String, T> reader, Function<T, String> writer) {
              String rawResult = getValue(name);
              return (rawResult == null) ? current : reader.apply(rawResult);
            }
          });
      options.getString("fullscreenResolution").ifPresent(fullscreenResolution -> this.fullscreenVideoModeString = fullscreenResolution);
      KeyMapping.resetMapping();
    } catch (Exception e) {
      LOGGER.error("Failed to load options", (Throwable)e);
    } 
    this.preferredGraphicsBackendFromStartup = this.preferredGraphicsBackend.get();
    this.exclusiveFullscreenFromStartup = this.exclusiveFullscreen.get();
  }
  
  private static boolean isTrue(String value) {
    return "true".equals(value);
  }
  
  private static boolean isFalse(String value) {
    return "false".equals(value);
  }
  
  private CompoundTag dataFix(CompoundTag tag) {
    int version = 0;
    try {
      version = tag.getString("version").<Integer>map(Integer::parseInt).orElse(Integer.valueOf(0));
    } catch (RuntimeException e) {}
    return DataFixTypes.OPTIONS.updateToCurrentVersion(this.minecraft.getFixerUpper(), tag, version);
  }
  
  public void save() {
    try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(this.optionsFile), StandardCharsets.UTF_8))) {
      writer.println("version:" + SharedConstants.getCurrentVersion().dataVersion().version());
      processOptions(new FieldAccess(this) {
            public void writePrefix(String name) {
              writer.print(name);
              writer.print(':');
            }
            
            public <T> void process(String name, OptionInstance<T> option) {
              option.codec().encodeStart((DynamicOps)JsonOps.INSTANCE, option.get())
                .ifError(error -> Options.LOGGER.error("Error saving option {}: {}", option, error.message()))
                .ifSuccess(element -> {
                    writePrefix(name);
                    writer.println(Options.GSON.toJson(element));
                  });
            }
            
            public int process(String name, int value) {
              writePrefix(name);
              writer.println(value);
              return value;
            }
            
            public boolean process(String name, boolean value) {
              writePrefix(name);
              writer.println(value);
              return value;
            }
            
            public String process(String name, String value) {
              writePrefix(name);
              writer.println(value);
              return value;
            }
            
            public float process(String name, float value) {
              writePrefix(name);
              writer.println(value);
              return value;
            }
            
            public <T> T process(String name, T value, Function<String, T> reader, Function<T, String> converter) {
              writePrefix(name);
              writer.println(converter.apply(value));
              return value;
            }
          });
      String fullscreenVideoModeString = getFullscreenVideoModeString();
      if (fullscreenVideoModeString != null)
        writer.println("fullscreenResolution:" + fullscreenVideoModeString); 
    } catch (Exception e) {
      LOGGER.error("Failed to save options", (Throwable)e);
    } 
    broadcastOptions();
  }
  
  private String getFullscreenVideoModeString() {
    Window window = this.minecraft.getWindow();
    if (window == null)
      return this.fullscreenVideoModeString; 
    if (window.getPreferredFullscreenVideoMode().isPresent())
      return window.getPreferredFullscreenVideoMode().get().write(); 
    return null;
  }
  
  public ClientInformation buildPlayerInformation() {
    int parts = 0;
    for (PlayerModelPart part : this.modelParts)
      parts |= part.getMask(); 
    return new ClientInformation(this.languageCode, this.renderDistance.get(), this.chatVisibility.get(), this.chatColors.get(), parts, this.mainHand.get(), this.minecraft.isTextFilteringEnabled(), this.allowServerListing.get(), this.particles.get());
  }
  
  public void broadcastOptions() {
    if (this.minecraft.player != null)
      this.minecraft.player.connection.broadcastClientInformation(buildPlayerInformation()); 
  }
  
  public void setModelPart(PlayerModelPart part, boolean visible) {
    if (visible) {
      this.modelParts.add(part);
    } else {
      this.modelParts.remove(part);
    } 
  }
  
  public boolean isModelPartEnabled(PlayerModelPart part) {
    return this.modelParts.contains(part);
  }
  
  public CloudStatus getCloudStatus() {
    return this.cloudStatus.get();
  }
  
  public boolean useNativeTransport() {
    return this.useNativeTransport;
  }
  
  public void loadSelectedResourcePacks(PackRepository repository) {
    Set<String> selected = Sets.newLinkedHashSet();
    for (Iterator<String> iterator = this.resourcePacks.iterator(); iterator.hasNext(); ) {
      String id = iterator.next();
      Pack pack = repository.getPack(id);
      if (pack == null && !id.startsWith("file/"))
        pack = repository.getPack("file/" + id); 
      if (pack == null) {
        LOGGER.warn("Removed resource pack {} from options because it doesn't seem to exist anymore", id);
        iterator.remove();
        continue;
      } 
      if (!pack.getCompatibility().isCompatible() && !this.incompatibleResourcePacks.contains(id)) {
        LOGGER.warn("Removed resource pack {} from options because it is no longer compatible", id);
        iterator.remove();
        continue;
      } 
      if (pack.getCompatibility().isCompatible() && this.incompatibleResourcePacks.contains(id)) {
        LOGGER.info("Removed resource pack {} from incompatibility list because it's now compatible", id);
        this.incompatibleResourcePacks.remove(id);
        continue;
      } 
      selected.add(pack.getId());
    } 
    repository.setSelected(selected);
  }
  
  public CameraType getCameraType() {
    return this.cameraType;
  }
  
  public void setCameraType(CameraType cameraType) {
    this.cameraType = cameraType;
  }
  
  private static List<String> readListOfStrings(String value) {
    List<String> result = GsonHelper.<List<String>>fromNullableJson(GSON, value, LIST_OF_STRINGS_TYPE);
    return (result != null) ? result : Lists.newArrayList();
  }
  
  public File getFile() {
    return this.optionsFile;
  }
  
  public String dumpOptionsForReport() {
    final List<Pair<String, Object>> optionsForReport = new ArrayList<>();
    processDumpedOptions(new OptionAccess(this) {
          public <T> void process(String name, OptionInstance<T> option) {
            optionsForReport.add(Pair.of(name, option.get()));
          }
        });
    optionsForReport.add(Pair.of("fullscreenResolution", String.valueOf(this.fullscreenVideoModeString)));
    optionsForReport.add(Pair.of("glDebugVerbosity", Integer.valueOf(this.glDebugVerbosity)));
    optionsForReport.add(Pair.of("overrideHeight", Integer.valueOf(this.overrideHeight)));
    optionsForReport.add(Pair.of("overrideWidth", Integer.valueOf(this.overrideWidth)));
    optionsForReport.add(Pair.of("syncChunkWrites", Boolean.valueOf(this.syncWrites)));
    optionsForReport.add(Pair.of("useNativeTransport", Boolean.valueOf(this.useNativeTransport)));
    optionsForReport.add(Pair.of("resourcePacks", this.resourcePacks));
    return (String)optionsForReport.stream()
      .sorted(Comparator.comparing(Pair::getFirst))
      .map(e -> (String)e.getFirst() + ": " + (String)e.getFirst())
      .collect(Collectors.joining(System.lineSeparator()));
  }
  
  public void setServerRenderDistance(int serverRenderDistance) {
    this.serverRenderDistance = serverRenderDistance;
  }
  
  public int getEffectiveRenderDistance() {
    return (this.serverRenderDistance > 0) ? Math.min(this.renderDistance.get().intValue(), this.serverRenderDistance) : this.renderDistance.get();
  }
  
  private static Component pixelValueLabel(Component caption, int value) {
    return Component.translatable("options.pixel_value", new Object[] { caption, value });
  }
  
  private static Component percentValueLabel(Component caption, double value) {
    return Component.translatable("options.percent_value", new Object[] { caption, (int)(value * 100.0D) });
  }
  
  public static Component genericValueLabel(Component caption, Component value) {
    return Component.translatable("options.generic_value", new Object[] { caption, value });
  }
  
  public static Component genericValueLabel(Component caption, int value) {
    return genericValueLabel(caption, Component.literal(Integer.toString(value)));
  }
  
  public static Component genericValueOrOffLabel(Component caption, int value) {
    if (value == 0)
      return genericValueLabel(caption, CommonComponents.OPTION_OFF); 
    return genericValueLabel(caption, value);
  }
  
  private static Component percentValueOrOffLabel(Component caption, double value) {
    if (value == 0.0D)
      return genericValueLabel(caption, CommonComponents.OPTION_OFF); 
    return percentValueLabel(caption, value);
  }
  
  private static interface OptionAccess {
    <T> void process(String param1String, OptionInstance<T> param1OptionInstance);
  }
  
  private static interface FieldAccess extends OptionAccess {
    int process(String param1String, int param1Int);
    
    boolean process(String param1String, boolean param1Boolean);
    
    String process(String param1String1, String param1String2);
    
    float process(String param1String, float param1Float);
    
    <T> T process(String param1String, T param1T, Function<String, T> param1Function, Function<T, String> param1Function1);
  }
}
