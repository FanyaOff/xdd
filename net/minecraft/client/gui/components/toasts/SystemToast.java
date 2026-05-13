package net.minecraft.client.gui.components.toasts;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.ChunkPos;

public class SystemToast implements Toast {
  private static final Identifier BACKGROUND_SPRITE = Identifier.withDefaultNamespace("toast/system");
  
  private static final int MAX_LINE_SIZE = 200;
  
  private static final int LINE_SPACING = 12;
  
  private static final int MARGIN = 10;
  
  private static final int TEXT_X_START = 18;
  
  private final SystemToastId id;
  
  private List<FormattedCharSequence> titleLines;
  
  private List<FormattedCharSequence> messageLines;
  
  private long lastChanged;
  
  private boolean changed;
  
  private int width;
  
  private boolean forceHide;
  
  private Toast.Visibility wantedVisibility = Toast.Visibility.HIDE;
  
  public SystemToast(SystemToastId id, Component title, Component message) {
    this.id = id;
    update(title, message);
  }
  
  private static List<FormattedCharSequence> nullToEmpty(Component text) {
    return (text == null) ? (List<FormattedCharSequence>)ImmutableList.of() : splitToLength(text);
  }
  
  private static List<FormattedCharSequence> splitToLength(Component text) {
    return (Minecraft.getInstance()).font.split(text, 200);
  }
  
  public int width() {
    return this.width;
  }
  
  public int height() {
    int titleHeight = (this.titleLines.size() - 1) * 12;
    int messageHeight = Math.max(this.messageLines.size(), 1) * 12;
    return 20 + titleHeight + messageHeight;
  }
  
  public void forceHide() {
    this.forceHide = true;
  }
  
  public Toast.Visibility getWantedVisibility() {
    return this.wantedVisibility;
  }
  
  public void update(ToastManager manager, long fullyVisibleForMs) {
    if (this.changed) {
      this.lastChanged = fullyVisibleForMs;
      this.changed = false;
    } 
    double timeToDisplayUpdate = (double)this.id.displayTime * manager.getNotificationDisplayTimeMultiplier();
    long timeSinceUpdate = fullyVisibleForMs - this.lastChanged;
    this.wantedVisibility = (!this.forceHide && (double)timeSinceUpdate < timeToDisplayUpdate) ? Toast.Visibility.SHOW : Toast.Visibility.HIDE;
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND_SPRITE, 0, 0, width(), height());
    if (this.messageLines.isEmpty()) {
      extractTextLines(graphics, font, this.titleLines, 12, -256);
    } else {
      extractTextLines(graphics, font, this.titleLines, 7, -256);
      extractTextLines(graphics, font, this.messageLines, 7 + this.titleLines.size() * 12, -1);
    } 
  }
  
  private void extractTextLines(GuiGraphicsExtractor graphics, Font font, List<FormattedCharSequence> textLines, int yStart, int textColor) {
    for (int i = 0; i < textLines.size(); i++)
      graphics.text(font, textLines.get(i), 18, yStart + i * 12, textColor, false); 
  }
  
  public void reset(Component title, Component message) {
    update(title, message);
    this.changed = true;
  }
  
  private void update(Component title, Component message) {
    this.titleLines = splitToLength(title);
    this.messageLines = nullToEmpty(message);
    recalculateWidth();
  }
  
  public void recalculateWidth() {
    Objects.requireNonNull((Minecraft.getInstance()).font);
    int width = Math.max(160, Stream.concat(this.titleLines.stream(), this.messageLines.stream()).mapToInt((Minecraft.getInstance()).font::width)
        .max()
        .orElse(200));
    this.width = width + 30;
  }
  
  public SystemToastId getToken() {
    return this.id;
  }
  
  public static class SystemToastId {
    public static final SystemToastId NARRATOR_TOGGLE = new SystemToastId();
    
    public static final SystemToastId WORLD_BACKUP = new SystemToastId();
    
    public static final SystemToastId PACK_LOAD_FAILURE = new SystemToastId();
    
    public static final SystemToastId WORLD_ACCESS_FAILURE = new SystemToastId();
    
    public static final SystemToastId PACK_COPY_FAILURE = new SystemToastId();
    
    public static final SystemToastId FILE_DROP_FAILURE = new SystemToastId();
    
    public static final SystemToastId PERIODIC_NOTIFICATION = new SystemToastId();
    
    public static final SystemToastId LOW_DISK_SPACE = new SystemToastId(10000L);
    
    public static final SystemToastId CHUNK_LOAD_FAILURE = new SystemToastId();
    
    public static final SystemToastId CHUNK_SAVE_FAILURE = new SystemToastId();
    
    public static final SystemToastId UNSECURE_SERVER_WARNING = new SystemToastId(10000L);
    
    public static final SystemToastId FRIEND_SYSTEM_NOTIFICATION = new SystemToastId();
    
    private final long displayTime;
    
    public SystemToastId(long displayTime) {
      this.displayTime = displayTime;
    }
    
    public SystemToastId() {
      this(5000L);
    }
  }
  
  public static void add(ToastManager toastManager, SystemToastId id, Component title, Component message) {
    toastManager.addToast(new SystemToast(id, title, message));
  }
  
  public static void addOrUpdate(ToastManager toastManager, SystemToastId id, Component title, Component message) {
    SystemToast toast = toastManager.<SystemToast>getToast(SystemToast.class, id);
    if (toast == null) {
      add(toastManager, id, title, message);
    } else {
      toast.reset(title, message);
    } 
  }
  
  public static void forceHide(ToastManager toastManager, SystemToastId id) {
    SystemToast toast = toastManager.<SystemToast>getToast(SystemToast.class, id);
    if (toast != null)
      toast.forceHide(); 
  }
  
  public static void onWorldAccessFailure(Minecraft minecraft, String levelId) {
    add(minecraft.gui.toastManager(), SystemToastId.WORLD_ACCESS_FAILURE, Component.translatable("selectWorld.access_failure"), Component.literal(levelId));
  }
  
  public static void onWorldDeleteFailure(Minecraft minecraft, String levelId) {
    add(minecraft.gui.toastManager(), SystemToastId.WORLD_ACCESS_FAILURE, Component.translatable("selectWorld.delete_failure"), Component.literal(levelId));
  }
  
  public static void onPackCopyFailure(Minecraft minecraft, String extraInfo) {
    add(minecraft.gui.toastManager(), SystemToastId.PACK_COPY_FAILURE, Component.translatable("pack.copyFailure"), Component.literal(extraInfo));
  }
  
  public static void onFileDropFailure(Minecraft minecraft, int count) {
    add(minecraft.gui.toastManager(), SystemToastId.FILE_DROP_FAILURE, Component.translatable("gui.fileDropFailure.title"), Component.translatable("gui.fileDropFailure.detail", new Object[] { count }));
  }
  
  public static void onLowDiskSpace(Minecraft minecraft) {
    addOrUpdate(minecraft.gui.toastManager(), SystemToastId.LOW_DISK_SPACE, Component.translatable("chunk.toast.lowDiskSpace"), Component.translatable("chunk.toast.lowDiskSpace.description"));
  }
  
  public static void onChunkLoadFailure(Minecraft minecraft, ChunkPos pos) {
    addOrUpdate(
        minecraft.gui.toastManager(), SystemToastId.CHUNK_LOAD_FAILURE, 
        
        Component.translatable("chunk.toast.loadFailure", new Object[] { Component.translationArg(pos) }).withStyle(ChatFormatting.RED), 
        Component.translatable("chunk.toast.checkLog"));
  }
  
  public static void onChunkSaveFailure(Minecraft minecraft, ChunkPos pos) {
    addOrUpdate(
        minecraft.gui.toastManager(), SystemToastId.CHUNK_SAVE_FAILURE, 
        
        Component.translatable("chunk.toast.saveFailure", new Object[] { Component.translationArg(pos) }).withStyle(ChatFormatting.RED), 
        Component.translatable("chunk.toast.checkLog"));
  }
}
