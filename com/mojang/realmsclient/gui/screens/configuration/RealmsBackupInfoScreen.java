package com.mojang.realmsclient.gui.screens.configuration;

import com.mojang.realmsclient.dto.Backup;
import com.mojang.realmsclient.dto.RealmsServer;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.realms.RealmsScreen;

public class RealmsBackupInfoScreen extends RealmsScreen {
  private static final Component TITLE = Component.translatable("mco.backup.info.title");
  
  private static final Component UNKNOWN = Component.translatable("mco.backup.unknown");
  
  private final Screen lastScreen;
  
  private final Backup backup;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private BackupInfoList backupInfoList;
  
  public RealmsBackupInfoScreen(Screen lastScreen, Backup backup) {
    super(TITLE);
    this.lastScreen = lastScreen;
    this.backup = backup;
  }
  
  public void init() {
    this.layout.addTitleHeader(TITLE, this.font);
    this.backupInfoList = this.layout.<BackupInfoList>addToContents(new BackupInfoList(this, this.minecraft));
    this.layout.addToFooter(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).build());
    repositionElements();
    RealmsBackupInfoScreen realmsBackupInfoScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
  }
  
  protected void repositionElements() {
    this.backupInfoList.updateSize(this.width, this.layout);
    this.layout.arrangeElements();
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  private Component checkForSpecificMetadata(String key, String value) {
    String k = key.toLowerCase(Locale.ROOT);
    if (k.contains("game") && k.contains("mode"))
      return gameModeMetadata(value); 
    if (k.contains("game") && k.contains("difficulty"))
      return gameDifficultyMetadata(value); 
    if (key.equals("world_type"))
      return parseWorldType(value); 
    return Component.literal(value);
  }
  
  private Component gameDifficultyMetadata(String value) {
    try {
      return RealmsSlotOptionsScreen.DIFFICULTIES.get(Integer.parseInt(value)).getDisplayName();
    } catch (Exception ignored) {
      return UNKNOWN;
    } 
  }
  
  private Component gameModeMetadata(String value) {
    try {
      return RealmsSlotOptionsScreen.GAME_MODES.get(Integer.parseInt(value)).getShortDisplayName();
    } catch (Exception ignored) {
      return UNKNOWN;
    } 
  }
  
  private Component parseWorldType(String value) {
    try {
      return RealmsServer.WorldType.valueOf(value.toUpperCase(Locale.ROOT)).getDisplayName();
    } catch (Exception ignored) {
      return RealmsServer.WorldType.UNKNOWN.getDisplayName();
    } 
  }
  
  private class BackupInfoListEntry extends ObjectSelectionList.Entry<BackupInfoListEntry> {
    private static final Component TEMPLATE_NAME = Component.translatable("mco.backup.entry.templateName");
    
    private static final Component GAME_DIFFICULTY = Component.translatable("mco.backup.entry.gameDifficulty");
    
    private static final Component NAME = Component.translatable("mco.backup.entry.name");
    
    private static final Component GAME_SERVER_VERSION = Component.translatable("mco.backup.entry.gameServerVersion");
    
    private static final Component UPLOADED = Component.translatable("mco.backup.entry.uploaded");
    
    private static final Component ENABLED_PACK = Component.translatable("mco.backup.entry.enabledPack");
    
    private static final Component DESCRIPTION = Component.translatable("mco.backup.entry.description");
    
    private static final Component GAME_MODE = Component.translatable("mco.backup.entry.gameMode");
    
    private static final Component SEED = Component.translatable("mco.backup.entry.seed");
    
    private static final Component WORLD_TYPE = Component.translatable("mco.backup.entry.worldType");
    
    private static final Component UNDEFINED = Component.translatable("mco.backup.entry.undefined");
    
    private final String key;
    
    private final String value;
    
    private final Component keyComponent;
    
    private final Component valueComponent;
    
    public BackupInfoListEntry(String key, String value) {
      this.key = key;
      this.value = value;
      this.keyComponent = translateKey(key);
      this.valueComponent = RealmsBackupInfoScreen.this.checkForSpecificMetadata(key, value);
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      graphics.text(RealmsBackupInfoScreen.this.font, this.keyComponent, getContentX(), getContentY(), -6250336);
      graphics.text(RealmsBackupInfoScreen.this.font, this.valueComponent, getContentX(), getContentY() + 12, -1);
    }
    
    private Component translateKey(String key) {
      switch (key) {
        case "template_name":
        
        case "game_difficulty":
        
        case "name":
        
        case "game_server_version":
        
        case "uploaded":
        
        case "enabled_packs":
        
        case "description":
        
        case "game_mode":
        
        case "seed":
        
        case "world_type":
        
        default:
          break;
      } 
      return 









        
        UNDEFINED;
    }
    
    public Component getNarration() {
      return Component.translatable("narrator.select", new Object[] { this.key + " " + this.key });
    }
  }
  
  private class BackupInfoList extends ObjectSelectionList<BackupInfoListEntry> {
    public BackupInfoList(RealmsBackupInfoScreen this$0, Minecraft minecraft) {
      super(minecraft, this$0.width, this$0.layout.getContentHeight(), this$0.layout.getHeaderHeight(), 36);
      if (this$0.backup.changeList != null)
        this$0.backup.changeList.forEach((key, value) -> addEntry(new RealmsBackupInfoScreen.BackupInfoListEntry(key, value))); 
    }
  }
}
