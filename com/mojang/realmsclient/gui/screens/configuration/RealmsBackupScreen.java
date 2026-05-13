package com.mojang.realmsclient.gui.screens.configuration;

import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.dto.Backup;
import com.mojang.realmsclient.dto.RealmsServer;
import com.mojang.realmsclient.exception.RealmsServiceException;
import com.mojang.realmsclient.gui.screens.RealmsLongRunningMcoTaskScreen;
import com.mojang.realmsclient.gui.screens.RealmsPopups;
import com.mojang.realmsclient.util.RealmsUtil;
import com.mojang.realmsclient.util.task.DownloadTask;
import com.mojang.realmsclient.util.task.LongRunningTask;
import com.mojang.realmsclient.util.task.RestoreTask;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.PopupScreen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.realms.RealmsScreen;
import net.minecraft.util.Util;
import org.slf4j.Logger;

public class RealmsBackupScreen extends RealmsScreen {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Component TITLE = Component.translatable("mco.configure.world.backup");
  
  private static final Component RESTORE_TOOLTIP = Component.translatable("mco.backup.button.restore");
  
  private static final Component HAS_CHANGES_TOOLTIP = Component.translatable("mco.backup.changes.tooltip");
  
  private static final Component NO_BACKUPS_LABEL = Component.translatable("mco.backup.nobackups");
  
  private static final Component DOWNLOAD_LATEST = Component.translatable("mco.backup.button.download");
  
  private static final String UPLOADED_KEY = "uploaded";
  
  private static final int PADDING = 8;
  
  public static final DateTimeFormatter SHORT_DATE_FORMAT = Util.localizedDateFormatter(FormatStyle.SHORT);
  
  private final RealmsConfigureWorldScreen lastScreen;
  
  private List<Backup> backups = Collections.emptyList();
  
  private BackupObjectSelectionList backupList;
  
  private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
  
  private final int slotId;
  
  private Button downloadButton;
  
  private final RealmsServer serverData;
  
  private boolean noBackups = false;
  
  public RealmsBackupScreen(RealmsConfigureWorldScreen lastScreen, RealmsServer serverData, int slotId) {
    super(TITLE);
    this.lastScreen = lastScreen;
    this.serverData = serverData;
    this.slotId = slotId;
  }
  
  public void init() {
    this.layout.addTitleHeader(TITLE, this.font);
    this.backupList = this.layout.<BackupObjectSelectionList>addToContents(new BackupObjectSelectionList(this));
    LinearLayout footer = this.layout.<LinearLayout>addToFooter(LinearLayout.horizontal().spacing(8));
    this.downloadButton = footer.<Button>addChild(Button.builder(DOWNLOAD_LATEST, button -> downloadClicked()).build());
    this.downloadButton.active = false;
    footer.addChild(Button.builder(CommonComponents.GUI_BACK, button -> onClose()).build());
    RealmsBackupScreen realmsBackupScreen = this;
    this.layout.visitWidgets(x$0 -> rec$.addRenderableWidget(x$0));
    repositionElements();
    fetchRealmsBackups();
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    if (this.noBackups && this.backupList != null) {
      Objects.requireNonNull(this.font);
      graphics.text(this.font, NO_BACKUPS_LABEL, this.width / 2 - this.font.width(NO_BACKUPS_LABEL) / 2, this.backupList.getY() + this.backupList.getHeight() / 2 - 9 / 2, -1);
    } 
  }
  
  protected void repositionElements() {
    this.layout.arrangeElements();
    if (this.backupList != null)
      this.backupList.updateSize(this.width, this.layout); 
  }
  
  private void fetchRealmsBackups() {
    new Thread("Realms-fetch-backups") {
        public void run() {
          RealmsClient client = RealmsClient.getOrCreate();
          try {
            List<Backup> backups = client.backupsFor(RealmsBackupScreen.this.serverData.id).backups();
            RealmsBackupScreen.this.minecraft.execute(() -> {
                  RealmsBackupScreen.this.backups = backups;
                  RealmsBackupScreen.this.noBackups = RealmsBackupScreen.this.backups.isEmpty();
                  if (!RealmsBackupScreen.this.noBackups && RealmsBackupScreen.this.downloadButton != null)
                    RealmsBackupScreen.this.downloadButton.active = true; 
                  if (RealmsBackupScreen.this.backupList != null)
                    RealmsBackupScreen.this.backupList.replaceEntries(RealmsBackupScreen.this.backups.stream().map(x$0 -> new RealmsBackupScreen.Entry(x$0)).toList()); 
                });
          } catch (RealmsServiceException e) {
            RealmsBackupScreen.LOGGER.error("Couldn't request backups", (Throwable)e);
          } 
        }
      }.start();
  }
  
  public void onClose() {
    this.minecraft.gui.setScreen(this.lastScreen);
  }
  
  private void downloadClicked() {
    this.minecraft.gui.setScreen(
        RealmsPopups.infoPopupScreen(this, Component.translatable("mco.configure.world.restore.download.question.line1"), paramPopupScreen -> 
          this.minecraft.gui.setScreen(new RealmsLongRunningMcoTaskScreen(
              this.lastScreen.getNewScreen(), new LongRunningTask[] { new DownloadTask(this.serverData.id, this.slotId, 
                  (String)Objects.<String>requireNonNullElse(this.serverData.name, "") + " (" + (String)Objects.<String>requireNonNullElse(this.serverData.name, "") + ")", this) }))));
  }
  
  private class BackupObjectSelectionList extends ContainerObjectSelectionList<Entry> {
    private static final int ITEM_HEIGHT = 36;
    
    public BackupObjectSelectionList(RealmsBackupScreen this$0) {
      super(Minecraft.getInstance(), this$0.width, this$0.layout.getContentHeight(), this$0.layout.getHeaderHeight(), 36);
    }
    
    public int getRowWidth() {
      return 300;
    }
  }
  
  private class Entry extends ContainerObjectSelectionList.Entry<Entry> {
    private static final int Y_PADDING = 2;
    
    private final Backup backup;
    
    private Button restoreButton;
    
    private Button changesButton;
    
    private final List<AbstractWidget> children = new ArrayList<>();
    
    public Entry(Backup backup) {
      this.backup = backup;
      populateChangeList(backup);
      if (!backup.changeList.isEmpty()) {
        this

          
          .changesButton = Button.builder(RealmsBackupScreen.HAS_CHANGES_TOOLTIP, param1Button -> RealmsBackupScreen.this.minecraft.gui.setScreen(new RealmsBackupInfoScreen(RealmsBackupScreen.this, this.backup))).width(8 + RealmsBackupScreen.this.font.width(RealmsBackupScreen.HAS_CHANGES_TOOLTIP)).createNarration(this::narrationForBackupEntry).build();
        this.children.add(this.changesButton);
      } 
      if (!RealmsBackupScreen.this.serverData.expired) {
        this

          
          .restoreButton = Button.builder(RealmsBackupScreen.RESTORE_TOOLTIP, button -> restoreClicked()).width(8 + RealmsBackupScreen.this.font.width(RealmsBackupScreen.HAS_CHANGES_TOOLTIP)).createNarration(this::narrationForBackupEntry).build();
        this.children.add(this.restoreButton);
      } 
    }
    
    private MutableComponent narrationForBackupEntry(Supplier<MutableComponent> defaultNarrationSupplier) {
      return CommonComponents.joinForNarration(new Component[] { Component.translatable("mco.backup.narration", new Object[] { RealmsBackupScreen.SHORT_DATE_FORMAT.format(this.backup.lastModifiedDate()) }), defaultNarrationSupplier.get() });
    }
    
    private void populateChangeList(Backup backup) {
      int index = RealmsBackupScreen.this.backups.indexOf(backup);
      if (index == RealmsBackupScreen.this.backups.size() - 1)
        return; 
      Backup olderBackup = RealmsBackupScreen.this.backups.get(index + 1);
      for (String key : backup.metadata.keySet()) {
        if (!key.contains("uploaded") && olderBackup.metadata.containsKey(key)) {
          if (!backup.metadata.get(key).equals(olderBackup.metadata.get(key)))
            addToChangeList(key); 
          continue;
        } 
        addToChangeList(key);
      } 
    }
    
    private void addToChangeList(String key) {
      if (key.contains("uploaded")) {
        String uploadedTime = RealmsBackupScreen.SHORT_DATE_FORMAT.format(this.backup.lastModifiedDate());
        this.backup.changeList.put(key, uploadedTime);
        this.backup.uploadedVersion = true;
      } else {
        this.backup.changeList.put(key, this.backup.metadata.get(key));
      } 
    }
    
    private void restoreClicked() {
      Component age = RealmsUtil.convertToAgePresentationFromInstant(this.backup.lastModified);
      String lastModifiedDate = RealmsBackupScreen.SHORT_DATE_FORMAT.format(this.backup.lastModifiedDate());
      Component popupMessage = Component.translatable("mco.configure.world.restore.question.line1", new Object[] { lastModifiedDate, age });
      RealmsBackupScreen.this.minecraft.gui.setScreen(RealmsPopups.warningPopupScreen(RealmsBackupScreen.this, popupMessage, param1PopupScreen -> {
              RealmsConfigureWorldScreen newScreen = RealmsBackupScreen.this.lastScreen.getNewScreen();
              RealmsBackupScreen.this.minecraft.gui.setScreen(new RealmsLongRunningMcoTaskScreen(newScreen, new LongRunningTask[] { new RestoreTask(this.backup, RealmsBackupScreen.this.serverData.id, newScreen) }));
            }));
    }
    
    public List<? extends GuiEventListener> children() {
      return this.children;
    }
    
    public List<? extends NarratableEntry> narratables() {
      return this.children;
    }
    
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
      int middle = getContentYMiddle();
      Objects.requireNonNull(RealmsBackupScreen.this.font);
      int firstLineYPos = middle - 9 - 2;
      int secondLineYPos = middle + 2;
      int color = this.backup.uploadedVersion ? -8388737 : -1;
      graphics.text(RealmsBackupScreen.this.font, Component.translatable("mco.backup.entry", new Object[] { RealmsUtil.convertToAgePresentationFromInstant(this.backup.lastModified) }), getContentX(), firstLineYPos, color);
      graphics.text(RealmsBackupScreen.this.font, RealmsBackupScreen.SHORT_DATE_FORMAT.format(this.backup.lastModifiedDate()), getContentX(), secondLineYPos, -11776948);
      int iconXOffet = 0;
      int iconYPos = getContentYMiddle() - 10;
      if (this.restoreButton != null) {
        iconXOffet += this.restoreButton.getWidth() + 8;
        this.restoreButton.setX(getContentRight() - iconXOffet);
        this.restoreButton.setY(iconYPos);
        this.restoreButton.extractRenderState(graphics, mouseX, mouseY, a);
      } 
      if (this.changesButton != null) {
        iconXOffet += this.changesButton.getWidth() + 8;
        this.changesButton.setX(getContentRight() - iconXOffet);
        this.changesButton.setY(iconYPos);
        this.changesButton.extractRenderState(graphics, mouseX, mouseY, a);
      } 
    }
  }
}
