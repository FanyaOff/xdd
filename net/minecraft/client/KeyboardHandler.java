package net.minecraft.client;

import com.google.common.base.MoreObjects;
import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.ClipboardManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.platform.Window;
import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.debug.DebugOptionsScreen;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ServerboundChangeGameModePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.commands.GameModeCommand;
import net.minecraft.server.commands.VersionCommand;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Mth;
import net.minecraft.util.NativeModuleLister;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeatureCountTracker;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class KeyboardHandler {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final int DEBUG_CRASH_TIME = 10000;
  
  private final Minecraft minecraft;
  
  private final ClipboardManager clipboardManager = new ClipboardManager();
  
  public KeyboardHandler(Minecraft minecraft) {
    this.minecraft = minecraft;
  }
  
  private long debugCrashKeyTime = -1L;
  
  private long debugCrashKeyReportedTime = -1L;
  
  private long debugCrashKeyReportedCount = -1L;
  
  private boolean usedDebugKeyAsModifier;
  
  private PreeditEvent lastPreeditEvent;
  
  private boolean handleChunkDebugKeys(KeyEvent event) {
    boolean chunkSectionPaths, renderOctree, fogEnabled, sectionVisibility;
    switch (event.key()) {
      case 69:
        if (this.minecraft.player == null)
          return false; 
        chunkSectionPaths = this.minecraft.debugEntries.toggleStatus(DebugScreenEntries.CHUNK_SECTION_PATHS);
        debugFeedback("SectionPath: " + (chunkSectionPaths ? "shown" : "hidden"));
      case 76:
        this.minecraft.smartCull = !this.minecraft.smartCull;
        debugFeedbackEnabledStatus("SmartCull: ", this.minecraft.smartCull);
      case 79:
        if (this.minecraft.player == null)
          return false; 
        renderOctree = this.minecraft.debugEntries.toggleStatus(DebugScreenEntries.CHUNK_SECTION_OCTREE);
        debugFeedbackEnabledStatus("Frustum culling Octree: ", renderOctree);
      case 70:
        fogEnabled = FogRenderer.toggleFog();
        debugFeedbackEnabledStatus("Fog: ", fogEnabled);
      case 85:
        if (event.hasShiftDown()) {
          this.minecraft.gameRenderer.mainCamera().killFrustum();
          debugFeedback("Killed frustum");
        } else {
          this.minecraft.gameRenderer.mainCamera().captureFrustum();
          debugFeedback("Captured frustum");
        } 
      case 86:
        if (this.minecraft.player == null)
          return false; 
        sectionVisibility = this.minecraft.debugEntries.toggleStatus(DebugScreenEntries.CHUNK_SECTION_VISIBILITY);
        debugFeedbackEnabledStatus("SectionVisibility: ", sectionVisibility);
      case 87:
        this.minecraft.wireframe = !this.minecraft.wireframe;
        debugFeedbackEnabledStatus("WireFrame: ", this.minecraft.wireframe);
      default:
        break;
    } 
    return false;
  }
  
  private void debugFeedbackEnabledStatus(String prefix, boolean isEnabled) {
    debugFeedback(prefix + prefix);
  }
  
  private void showDebugChat(Component message) {
    this.minecraft.gui.hud.getChat().addClientSystemMessage(message);
    this.minecraft.getNarrator().saySystemQueued(message);
  }
  
  private static Component decorateDebugComponent(ChatFormatting formatting, Component component) {
    return Component.empty().append(Component.translatable("debug.prefix").withStyle(formatting, ChatFormatting.BOLD)).append(CommonComponents.SPACE).append(component);
  }
  
  private void debugWarningComponent(Component component) {
    showDebugChat(decorateDebugComponent(ChatFormatting.RED, component));
  }
  
  private void debugFeedbackComponent(Component component) {
    showDebugChat(decorateDebugComponent(ChatFormatting.YELLOW, component));
  }
  
  private void debugFeedbackTranslated(String pattern, Object... args) {
    debugFeedbackComponent(Component.translatable(pattern, args));
  }
  
  private void debugFeedback(String message) {
    debugFeedbackComponent(Component.literal(message));
  }
  
  private boolean handleDebugKeys(KeyEvent event) {
    if (this.debugCrashKeyTime > 0L && this.debugCrashKeyTime < Util.getMillis() - 100L)
      return true; 
    if (SharedConstants.DEBUG_HOTKEYS && handleChunkDebugKeys(event))
      return true; 
    if (SharedConstants.DEBUG_FEATURE_COUNT)
      switch (event.key()) {
        case 82:
          FeatureCountTracker.clearCounts();
          return true;
        case 76:
          FeatureCountTracker.logCounts();
          return true;
      }  
    Options options = this.minecraft.options;
    boolean debugAction = false;
    if (options.keyDebugReloadChunk.matches(event)) {
      this.minecraft.levelExtractor.allChanged();
      debugFeedbackTranslated("debug.reload_chunks.message", new Object[0]);
      debugAction = true;
    } 
    if (options.keyDebugShowHitboxes.matches(event) && 
      this.minecraft.player != null && !this.minecraft.player.isReducedDebugInfo()) {
      boolean renderHitBoxes = this.minecraft.debugEntries.toggleStatus(DebugScreenEntries.ENTITY_HITBOXES);
      debugFeedbackTranslated(renderHitBoxes ? "debug.show_hitboxes.on" : "debug.show_hitboxes.off", new Object[0]);
      debugAction = true;
    } 
    if (options.keyDebugClearChat.matches(event)) {
      this.minecraft.gui.hud.getChat().clearMessages(false);
      debugAction = true;
    } 
    if (options.keyDebugShowChunkBorders.matches(event) && 
      this.minecraft.player != null && !this.minecraft.player.isReducedDebugInfo()) {
      boolean displayChunkborder = this.minecraft.debugEntries.toggleStatus(DebugScreenEntries.CHUNK_BORDERS);
      debugFeedbackTranslated(displayChunkborder ? "debug.chunk_boundaries.on" : "debug.chunk_boundaries.off", new Object[0]);
      debugAction = true;
    } 
    if (options.keyDebugShowAdvancedTooltips.matches(event)) {
      options.advancedItemTooltips = !options.advancedItemTooltips;
      debugFeedbackTranslated(options.advancedItemTooltips ? "debug.advanced_tooltips.on" : "debug.advanced_tooltips.off", new Object[0]);
      options.save();
      debugAction = true;
    } 
    if (options.keyDebugCopyRecreateCommand.matches(event)) {
      if (this.minecraft.player != null && !this.minecraft.player.isReducedDebugInfo())
        copyRecreateCommand(this.minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER), !event.hasShiftDown()); 
      debugAction = true;
    } 
    if (options.keyDebugSpectate.matches(event)) {
      if (this.minecraft.player == null || !GameModeCommand.PERMISSION_CHECK.check(this.minecraft.player.permissions())) {
        debugFeedbackTranslated("debug.creative_spectator.error", new Object[0]);
      } else if (!this.minecraft.player.isSpectator()) {
        this.minecraft.player.connection.send(new ServerboundChangeGameModePacket(GameType.SPECTATOR));
      } else {
        GameType newGameType = (GameType)MoreObjects.firstNonNull(this.minecraft.gameMode.getPreviousPlayerMode(), GameType.CREATIVE);
        this.minecraft.player.connection.send(new ServerboundChangeGameModePacket(newGameType));
      } 
      debugAction = true;
    } 
    if (options.keyDebugSwitchGameMode.matches(event) && this.minecraft.level != null && this.minecraft.gui.screen() == null) {
      if (this.minecraft.canSwitchGameMode() && GameModeCommand.PERMISSION_CHECK.check(this.minecraft.player.permissions())) {
        this.minecraft.gui.setScreen(new GameModeSwitcherScreen());
      } else {
        debugFeedbackTranslated("debug.gamemodes.error", new Object[0]);
      } 
      debugAction = true;
    } 
    if (options.keyDebugDebugOptions.matches(event)) {
      if (this.minecraft.gui.screen() instanceof DebugOptionsScreen) {
        this.minecraft.gui.screen().onClose();
      } else if (this.minecraft.canInterruptScreen()) {
        if (this.minecraft.gui.screen() != null)
          this.minecraft.gui.screen().onClose(); 
        this.minecraft.gui.setScreen(new DebugOptionsScreen());
      } 
      debugAction = true;
    } 
    if (options.keyDebugFocusPause.matches(event)) {
      options.pauseOnLostFocus = !options.pauseOnLostFocus;
      options.save();
      debugFeedbackTranslated(options.pauseOnLostFocus ? "debug.pause_focus.on" : "debug.pause_focus.off", new Object[0]);
      debugAction = true;
    } 
    if (options.keyDebugDumpDynamicTextures.matches(event)) {
      Path gameDirectory = this.minecraft.gameDirectory.toPath().toAbsolutePath();
      Path debugTexturePath = TextureUtil.getDebugTexturePath(gameDirectory);
      this.minecraft.getTextureManager().dumpAllSheets(debugTexturePath);
      Component pathComponent = Component.literal(gameDirectory.relativize(debugTexturePath).toString())
        .withStyle(ChatFormatting.UNDERLINE)
        .withStyle((UnaryOperator<Style>)(s -> s.withClickEvent(new ClickEvent.OpenFile(debugTexturePath))));
      debugFeedbackComponent(Component.translatable("debug.dump_dynamic_textures", new Object[] { pathComponent }));
      debugAction = true;
    } 
    if (options.keyDebugReloadResourcePacks.matches(event)) {
      debugFeedbackTranslated("debug.reload_resourcepacks.message", new Object[0]);
      this.minecraft.reloadResourcePacks();
      debugAction = true;
    } 
    if (options.keyDebugProfiling.matches(event)) {
      if (this.minecraft.debugClientMetricsStart(this::debugFeedbackComponent))
        debugFeedbackComponent(Component.translatable("debug.profiling.start", new Object[] { 10, options.keyDebugModifier.getTranslatedKeyMessage(), options.keyDebugProfiling.getTranslatedKeyMessage() })); 
      debugAction = true;
    } 
    if (options.keyDebugCopyLocation.matches(event) && 
      this.minecraft.player != null && !this.minecraft.player.isReducedDebugInfo()) {
      debugFeedbackTranslated("debug.copy_location.message", new Object[0]);
      setClipboard(String.format(Locale.ROOT, "/execute in %s run tp @s %.2f %.2f %.2f %.2f %.2f", this.minecraft.player.level().dimension().identifier(), this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), this.minecraft.player.getYRot(), this.minecraft.player.getXRot()));
      debugAction = true;
    } 
    if (options.keyDebugDumpVersion.matches(event)) {
      debugFeedbackTranslated("debug.version.header", new Object[0]);
      VersionCommand.dumpVersion(this::showDebugChat);
      debugAction = true;
    } 
    if (options.keyDebugPofilingChart.matches(event)) {
      this.minecraft.getDebugOverlay().toggleProfilerChart();
      debugAction = true;
    } 
    if (options.keyDebugFpsCharts.matches(event)) {
      this.minecraft.getDebugOverlay().toggleFpsCharts();
      debugAction = true;
    } 
    if (options.keyDebugNetworkCharts.matches(event)) {
      this.minecraft.getDebugOverlay().toggleNetworkCharts();
      debugAction = true;
    } 
    if (options.keyDebugLightmapTexture.matches(event)) {
      this.minecraft.getDebugOverlay().toggleLightmapTexture();
      debugAction = true;
    } 
    return debugAction;
  }
  
  private void copyRecreateCommand(boolean addNbt, boolean pullFromServer) {
    BlockPos blockPos;
    Entity entity;
    Level level;
    Identifier id;
    BlockState state;
    HitResult hitResult = this.minecraft.hitResult;
    if (hitResult == null)
      return; 
    switch (hitResult.getType()) {
      case BLOCK:
        blockPos = ((BlockHitResult)hitResult).getBlockPos();
        level = this.minecraft.player.level();
        state = level.getBlockState(blockPos);
        if (addNbt) {
          if (pullFromServer) {
            this.minecraft.player.connection.getDebugQueryHandler().queryBlockEntityTag(blockPos, tag -> {
                  copyCreateBlockCommand(state, blockPos, tag);
                  debugFeedbackTranslated("debug.inspect.server.block", new Object[0]);
                });
            break;
          } 
          BlockEntity blockEntity = level.getBlockEntity(blockPos);
          CompoundTag tag = (blockEntity != null) ? blockEntity.saveWithoutMetadata(level.registryAccess()) : null;
          copyCreateBlockCommand(state, blockPos, tag);
          debugFeedbackTranslated("debug.inspect.client.block", new Object[0]);
          break;
        } 
        copyCreateBlockCommand(state, blockPos, null);
        debugFeedbackTranslated("debug.inspect.client.block", new Object[0]);
        break;
      case ENTITY:
        entity = ((EntityHitResult)hitResult).getEntity();
        id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (addNbt) {
          if (pullFromServer) {
            this.minecraft.player.connection.getDebugQueryHandler().queryEntityTag(entity.getId(), tag -> {
                  copyCreateEntityCommand(id, entity.position(), tag);
                  debugFeedbackTranslated("debug.inspect.server.entity", new Object[0]);
                });
            break;
          } 
          try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(entity.problemPath(), LOGGER)) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, entity.registryAccess());
            entity.saveWithoutId(output);
            copyCreateEntityCommand(id, entity.position(), output.buildResult());
          } 
          debugFeedbackTranslated("debug.inspect.client.entity", new Object[0]);
          break;
        } 
        copyCreateEntityCommand(id, entity.position(), null);
        debugFeedbackTranslated("debug.inspect.client.entity", new Object[0]);
        break;
    } 
  }
  
  private void copyCreateBlockCommand(BlockState state, BlockPos blockPos, CompoundTag entityTag) {
    StringBuilder description = new StringBuilder(BlockStateParser.serialize(state));
    if (entityTag != null)
      description.append(entityTag); 
    String command = String.format(Locale.ROOT, "/setblock %d %d %d %s", blockPos.getX(), blockPos.getY(), blockPos.getZ(), description);
    setClipboard(command);
  }
  
  private void copyCreateEntityCommand(Identifier id, Vec3 pos, CompoundTag entityTag) {
    String command;
    if (entityTag != null) {
      entityTag.remove("UUID");
      entityTag.remove("Pos");
      String snbt = NbtUtils.toPrettyComponent(entityTag).getString();
      command = String.format(Locale.ROOT, "/summon %s %.2f %.2f %.2f %s", id, pos.x, pos.y, pos.z, snbt);
    } else {
      command = String.format(Locale.ROOT, "/summon %s %.2f %.2f %.2f", id, pos.x, pos.y, pos.z);
    } 
    setClipboard(command);
  }
  
  private void keyPress(long handle, int action, KeyEvent event) {
    assert false : "Decompilation failed at line #417 -> offsets [0]";
    assert false : "Decompilation failed at line #418 -> offsets [9]";
    assert false : "Decompilation failed at line #419 -> offsets [19]";
    assert false : "Decompilation failed at line #422 -> offsets [20]";
    assert false : "Decompilation failed at line #425 -> offsets [30]";
    assert false : "Decompilation failed at line #426 -> offsets [39]";
    assert false : "Decompilation failed at line #427 -> offsets [71]";
    assert false : "Decompilation failed at line #428 -> offsets [81]";
    assert false : "Decompilation failed at line #429 -> offsets [123]";
    assert false : "Decompilation failed at line #430 -> offsets [132]";
    assert false : "Decompilation failed at line #431 -> offsets [142]";
    assert false : "Decompilation failed at line #433 -> offsets [152]";
    assert false : "Decompilation failed at line #434 -> offsets [162]";
    assert false : "Decompilation failed at line #435 -> offsets [168]";
    assert false : "Decompilation failed at line #436 -> offsets [175]";
    assert false : "Decompilation failed at line #437 -> offsets [182]";
    assert false : "Decompilation failed at line #444 -> offsets [187]";
    assert false : "Decompilation failed at line #446 -> offsets [199]";
    assert false : "Decompilation failed at line #447 -> offsets [204]";
    assert false : "Decompilation failed at line #449 -> offsets [256]";
    assert false : "Decompilation failed at line #450 -> offsets [269]";
    assert false : "Decompilation failed at line #454 -> offsets [279]";
    assert false : "Decompilation failed at line #455 -> offsets [284]";
    assert false : "Decompilation failed at line #456 -> offsets [315]";
    assert false : "Decompilation failed at line #457 -> offsets [328]";
    assert false : "Decompilation failed at line #458 -> offsets [333]";
    assert false : "Decompilation failed at line #459 -> offsets [340]";
    assert false : "Decompilation failed at line #460 -> offsets [353]";
    assert false : "Decompilation failed at line #461 -> offsets [358]";
    assert false : "Decompilation failed at line #462 -> offsets [385]";
    assert false : "Decompilation failed at line #464 -> offsets [392]";
    assert false : "Decompilation failed at line #465 -> offsets [393]";
    assert false : "Decompilation failed at line #466 -> offsets [406]";
    assert false : "Decompilation failed at line #467 -> offsets [420]";
    assert false : "Decompilation failed at line #469 -> offsets [441]";
    assert false : "Decompilation failed at line #471 -> offsets [467]";
    assert false : "Decompilation failed at line #472 -> offsets [468]";
    assert false : "Decompilation failed at line #473 -> offsets [502]";
    assert false : "Decompilation failed at line #474 -> offsets [515]";
    assert false : "Decompilation failed at line #480 -> offsets [534]";
    assert false : "Decompilation failed at line #481 -> offsets [538]";
    assert false : "Decompilation failed at line #482 -> offsets [575]";
    assert false : "Decompilation failed at line #484 -> offsets [580]";
    assert false : "Decompilation failed at line #485 -> offsets [628]";
    assert false : "Decompilation failed at line #486 -> offsets [649]";
    assert false : "Decompilation failed at line #487 -> offsets [676]";
    assert false : "Decompilation failed at line #488 -> offsets [681]";
    assert false : "Decompilation failed at line #489 -> offsets [686]";
    assert false : "Decompilation failed at line #493 -> offsets [693]";
    assert false : "Decompilation failed at line #501 -> offsets [702]";
    assert false : "Decompilation failed at line #504 -> offsets [707]";
    assert false : "Decompilation failed at line #505 -> offsets [717]";
    assert false : "Decompilation failed at line #506 -> offsets [722]";
    assert false : "Decompilation failed at line #509 -> offsets [732]";
    assert false : "Decompilation failed at line #510 -> offsets [745]";
    assert false : "Decompilation failed at line #511 -> offsets [752]";
    assert false : "Decompilation failed at line #513 -> offsets [758]";
    assert false : "Decompilation failed at line #515 -> offsets [759]";
    assert false : "Decompilation failed at line #516 -> offsets [763]";
    assert false : "Decompilation failed at line #517 -> offsets [773]";
    assert false : "Decompilation failed at line #518 -> offsets [786]";
    assert false : "Decompilation failed at line #520 -> offsets [791]";
    assert false : "Decompilation failed at line #523 -> offsets [795]";
    assert false : "Decompilation failed at line #524 -> offsets [797]";
    assert false : "Decompilation failed at line #525 -> offsets [807]";
    assert false : "Decompilation failed at line #526 -> offsets [814]";
    assert false : "Decompilation failed at line #527 -> offsets [824]";
    assert false : "Decompilation failed at line #528 -> offsets [841]";
    assert false : "Decompilation failed at line #529 -> offsets [858]";
    assert false : "Decompilation failed at line #530 -> offsets [875]";
    assert false : "Decompilation failed at line #531 -> offsets [792]";
    assert false : "Decompilation failed at line #535 -> offsets [885]";
    assert false : "Decompilation failed at line #537 -> offsets [892]";
    assert false : "Decompilation failed at line #539 -> offsets [917]";
    assert false : "Decompilation failed at line #540 -> offsets [912, 959]";
    assert false : "Decompilation failed at line #542 -> offsets [975]";
    assert false : "Decompilation failed at line #543 -> offsets [987]";
    assert false : "Decompilation failed at line #547 -> offsets [997]";
    assert false : "Decompilation failed at line #548 -> offsets [1004]";
    assert false : "Decompilation failed at line #550 -> offsets [1012]";
    assert false : "Decompilation failed at line #552 -> offsets [1025]";
    assert false : "Decompilation failed at line #553 -> offsets [1037]";
    assert false : "Decompilation failed at line #556 -> offsets [1048]";
    assert false : "Decompilation failed at line #559 -> offsets [1058]";
    assert false : "Decompilation failed at line #560 -> offsets [1062]";
    assert false : "Decompilation failed at line #561 -> offsets [1068]";
    assert false : "Decompilation failed at line #564 -> offsets [1069]";
    assert false : "Decompilation failed at line #565 -> offsets [1072]";
    assert false : "Decompilation failed at line #566 -> offsets [1085]";
    assert false : "Decompilation failed at line #567 -> offsets [1094]";
    assert false : "Decompilation failed at line #568 -> offsets [1101]";
    assert false : "Decompilation failed at line #569 -> offsets [1106]";
    assert false : "Decompilation failed at line #570 -> offsets [1114]";
    assert false : "Decompilation failed at line #571 -> offsets [1119]";
    assert false : "Decompilation failed at line #572 -> offsets [1134]";
    assert false : "Decompilation failed at line #573 -> offsets [1141]";
    assert false : "Decompilation failed at line #574 -> offsets [1146]";
    assert false : "Decompilation failed at line #580 -> offsets [1161]";
    assert false : "Decompilation failed at line #581 -> offsets [1166]";
    assert false : "Decompilation failed at line #584 -> offsets [1177]";
    assert false : "Decompilation failed at line #585 -> offsets [1195]";
    assert false : "Decompilation failed at line #586 -> offsets [1202]";
    assert false : "Decompilation failed at line #587 -> offsets [1208]";
    assert false : "Decompilation failed at line #591 -> offsets [1223]";
    assert false : "Decompilation failed at line #593 -> offsets [1241]";
    assert false : "Decompilation failed at line #594 -> offsets [1246]";
    assert false : "Decompilation failed at line #596 -> offsets [1255]";
    assert false : "Decompilation failed at line #597 -> offsets [1261]";
    assert false : "Decompilation failed at line #600 -> offsets [1266]";
  }
  
  private void charTyped(long handle, CharacterEvent event) {
    if (handle != this.minecraft.getWindow().handle())
      return; 
    Screen screen = this.minecraft.gui.screen();
    if (screen == null || this.minecraft.gui.overlay() != null)
      return; 
    try {
      screen.charTyped(event);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "charTyped event handler");
      screen.fillCrashDetails(report);
      CrashReportCategory keyDetails = report.addCategory("Key");
      keyDetails.setDetail("Codepoint", Integer.valueOf(event.codepoint()));
      throw new ReportedException(report);
    } 
  }
  
  private void preeditCallback(long handle, PreeditEvent event) {
    if (handle != this.minecraft.getWindow().handle())
      return; 
    this.lastPreeditEvent = event;
    Screen screen = this.minecraft.gui.screen();
    if (screen == null || this.minecraft.gui.overlay() != null)
      return; 
    submitPreeditEvent(screen, event);
  }
  
  public void resubmitLastPreeditEvent(GuiEventListener screen) {
    submitPreeditEvent(screen, this.lastPreeditEvent);
  }
  
  public static void submitPreeditEvent(GuiEventListener element, PreeditEvent event) {
    try {
      element.preeditUpdated(event);
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "IME pre-edit event handler");
      if (element instanceof Screen) {
        Screen screen = (Screen)element;
        screen.fillCrashDetails(report);
      } 
      CrashReportCategory keyDetails = report.addCategory("Event");
      keyDetails.setDetail("Contents", (CrashReportDetail<String>)(() -> String.valueOf(event)));
      throw new ReportedException(report);
    } 
  }
  
  public void setup(Window window) {
    InputConstants.setupKeyboardCallbacks(window, (window1, keysym, scancode, action, mods) -> {
          KeyEvent event = new KeyEvent(keysym, scancode, mods);
          this.minecraft.execute(() -> keyPress(window1, action, event));
        }, (window1, codepoint) -> {
          CharacterEvent event = new CharacterEvent(codepoint);
          this.minecraft.execute(() -> charTyped(window1, event));
        }, (window1, preeditSize, preeditPtr, blockCount, blockSizesPtr, focusedBlock, caret) -> {
          PreeditEvent event = PreeditEvent.createFromCallback(preeditSize, preeditPtr, blockCount, blockSizesPtr, focusedBlock, caret);
          this.minecraft.execute(() -> preeditCallback(window1, event));
        }, window1 -> this.minecraft.textInputManager().notifyIMEChanged());
  }
  
  public String getClipboard() {
    return this.clipboardManager.getClipboard(this.minecraft.getWindow(), (error, description) -> {
          if (error != 65545)
            this.minecraft.getWindow().defaultErrorCallback(error, description); 
        });
  }
  
  public void setClipboard(String clipboard) {
    if (!clipboard.isEmpty())
      this.clipboardManager.setClipboard(this.minecraft.getWindow(), clipboard); 
  }
  
  public void tick() {
    if (this.debugCrashKeyTime > 0L) {
      long now = Util.getMillis();
      long remainingTime = 10000L - (now - this.debugCrashKeyTime);
      long reportedTime = now - this.debugCrashKeyReportedTime;
      if (remainingTime < 0L) {
        if (this.minecraft.hasControlDown())
          Blaze3D.youJustLostTheGame(); 
        String message = "Manually triggered debug crash";
        CrashReport report = new CrashReport("Manually triggered debug crash", new Throwable("Manually triggered debug crash"));
        CrashReportCategory manualCrashDetails = report.addCategory("Manual crash details");
        NativeModuleLister.addCrashSection(manualCrashDetails);
        throw new ReportedException(report);
      } 
      if (reportedTime >= 1000L) {
        if (this.debugCrashKeyReportedCount == 0L) {
          debugFeedbackTranslated("debug.crash.message", new Object[] { this.minecraft.options.keyDebugModifier.getTranslatedKeyMessage().getString(), 
                this.minecraft.options.keyDebugCrash.getTranslatedKeyMessage().getString() });
        } else {
          debugWarningComponent(Component.translatable("debug.crash.warning", new Object[] { Mth.ceil((float)remainingTime / 1000.0F) }));
        } 
        this.debugCrashKeyReportedTime = now;
        this.debugCrashKeyReportedCount++;
      } 
    } 
  }
}
