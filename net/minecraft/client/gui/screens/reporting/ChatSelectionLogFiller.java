package net.minecraft.client.gui.screens.reporting;

import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.ChatLog;
import net.minecraft.client.multiplayer.chat.LoggedChatEvent;
import net.minecraft.client.multiplayer.chat.LoggedChatMessage;
import net.minecraft.client.multiplayer.chat.report.ChatReportContextBuilder;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.SignedMessageLink;

public class ChatSelectionLogFiller {
  private final ChatLog log;
  
  private final ChatReportContextBuilder contextBuilder;
  
  private final Predicate<LoggedChatMessage.Player> canReport;
  
  private SignedMessageLink previousLink = null;
  
  private int eventId;
  
  private int missedCount;
  
  private PlayerChatMessage lastMessage;
  
  public ChatSelectionLogFiller(ReportingContext reportingContext, Predicate<LoggedChatMessage.Player> canReport) {
    this.log = reportingContext.chatLog();
    this.contextBuilder = new ChatReportContextBuilder(reportingContext.sender().reportLimits().leadingContextMessageCount());
    this.canReport = canReport;
    this.eventId = this.log.end();
  }
  
  public void fillNextPage(int pageSize, Output output) {
    int count = 0;
    while (count < pageSize) {
      LoggedChatEvent event = this.log.lookup(this.eventId);
      if (event == null)
        break; 
      int eventId = this.eventId;
      this.eventId--;
      if (event instanceof LoggedChatMessage.Player) {
        LoggedChatMessage.Player message = (LoggedChatMessage.Player)event;
        if (message.message().equals(this.lastMessage))
          continue; 
        if (acceptMessage(output, message)) {
          if (this.missedCount > 0) {
            output.acceptDivider(Component.translatable("gui.chatSelection.fold", new Object[] { this.missedCount }));
            this.missedCount = 0;
          } 
          output.acceptMessage(eventId, message);
          count++;
        } else {
          this.missedCount++;
        } 
        this.lastMessage = message.message();
      } 
    } 
  }
  
  private boolean acceptMessage(Output output, LoggedChatMessage.Player event) {
    PlayerChatMessage message = event.message();
    boolean context = this.contextBuilder.acceptContext(message);
    if (this.canReport.test(event)) {
      this.contextBuilder.trackContext(message);
      if (this.previousLink != null && !this.previousLink.isDescendantOf(message.link()))
        output.acceptDivider(Component.translatable("gui.chatSelection.join", new Object[] { event.profile().name() }).withStyle(ChatFormatting.YELLOW)); 
      this.previousLink = message.link();
      return true;
    } 
    return context;
  }
  
  public static interface Output {
    void acceptMessage(int param1Int, LoggedChatMessage.Player param1Player);
    
    void acceptDivider(Component param1Component);
  }
}
