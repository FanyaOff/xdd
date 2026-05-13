package net.minecraft.client.gui.components.toasts;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

public class NowPlayingToast implements Toast {
  private static final Identifier NOW_PLAYING_BACKGROUND_SPRITE = Identifier.withDefaultNamespace("toast/now_playing");
  
  private static final Identifier MUSIC_NOTES_SPRITE = Identifier.parse("icon/music_notes");
  
  private static final int PADDING = 7;
  
  private static final int MUSIC_NOTES_SIZE = 16;
  
  private static final int HEIGHT = 30;
  
  private static final int MUSIC_NOTES_SPACE = 30;
  
  private static final int VISIBILITY_DURATION = 5000;
  
  private static final int TEXT_COLOR = DyeColor.LIGHT_GRAY.getTextColor();
  
  private static final long MUSIC_COLOR_CHANGE_FREQUENCY_MS = 25L;
  
  private static int musicNoteColorTick;
  
  private static long lastMusicNoteColorChange;
  
  private static int musicNoteColor = -1;
  
  private boolean updateToast;
  
  private double notificationDisplayTimeMultiplier;
  
  private final Minecraft minecraft;
  
  private Toast.Visibility wantedVisibility = Toast.Visibility.HIDE;
  
  public NowPlayingToast() {
    this.minecraft = Minecraft.getInstance();
  }
  
  public static void extractToast(GuiGraphicsExtractor graphics, Font font) {
    String currentSong = getCurrentSongName();
    if (currentSong != null) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, NOW_PLAYING_BACKGROUND_SPRITE, 0, 0, getWidth(currentSong, font), 30);
      int notesOffset = 7;
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, MUSIC_NOTES_SPRITE, 7, 7, 16, 16, musicNoteColor);
      Objects.requireNonNull(font);
      graphics.text(font, getNowPlayingString(currentSong), 30, 15 - 9 / 2, TEXT_COLOR);
    } 
  }
  
  private static String getCurrentSongName() {
    return Minecraft.getInstance().getMusicManager().getCurrentMusicTranslationKey();
  }
  
  public static void tickMusicNotes() {
    if (getCurrentSongName() != null) {
      long now = System.currentTimeMillis();
      if (now > lastMusicNoteColorChange + 25L) {
        musicNoteColorTick++;
        lastMusicNoteColorChange = now;
        musicNoteColor = ColorLerper.getLerpedColor(ColorLerper.Type.MUSIC_NOTE, (float)musicNoteColorTick);
      } 
    } 
  }
  
  private static Component getNowPlayingString(String currentSongKey) {
    if (currentSongKey == null)
      return Component.empty(); 
    return Component.translatable(currentSongKey.replace("/", "."));
  }
  
  public void showToast(Options options) {
    this.updateToast = true;
    this.notificationDisplayTimeMultiplier = options.notificationDisplayTime().get();
    setWantedVisibility(Toast.Visibility.SHOW);
  }
  
  public void update(ToastManager manager, long fullyVisibleForMs) {
    if (this.updateToast) {
      this.wantedVisibility = ((double)fullyVisibleForMs < 5000.0D * this.notificationDisplayTimeMultiplier) ? Toast.Visibility.SHOW : Toast.Visibility.HIDE;
      tickMusicNotes();
    } 
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
    extractToast(graphics, font);
  }
  
  public void onFinishedRendering() {
    this.updateToast = false;
  }
  
  public int width() {
    return getWidth(getCurrentSongName(), this.minecraft.font);
  }
  
  private static int getWidth(String currentSong, Font font) {
    return 30 + font.width(getNowPlayingString(currentSong)) + 7;
  }
  
  public int height() {
    return 30;
  }
  
  public float xPos(int screenWidth, float visiblePortion) {
    return (float)width() * visiblePortion - (float)width();
  }
  
  public float yPos(int firstSlotIndex) {
    return 0.0F;
  }
  
  public Toast.Visibility getWantedVisibility() {
    return this.wantedVisibility;
  }
  
  public void setWantedVisibility(Toast.Visibility visibility) {
    this.wantedVisibility = visibility;
  }
}
