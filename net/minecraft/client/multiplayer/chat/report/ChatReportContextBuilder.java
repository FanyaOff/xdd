package net.minecraft.client.multiplayer.chat.report;

import it.unimi.dsi.fastutil.ints.IntCollection;
import it.unimi.dsi.fastutil.ints.IntRBTreeSet;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.client.multiplayer.chat.ChatLog;
import net.minecraft.client.multiplayer.chat.LoggedChatEvent;
import net.minecraft.client.multiplayer.chat.LoggedChatMessage;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.PlayerChatMessage;

public class ChatReportContextBuilder {
  private final int leadingCount;
  
  private final List<Collector> activeCollectors = new ArrayList<>();
  
  public ChatReportContextBuilder(int leadingCount) {
    this.leadingCount = leadingCount;
  }
  
  public void collectAllContext(ChatLog chatLog, IntCollection roots, Handler handler) {
    IntRBTreeSet intRBTreeSet = new IntRBTreeSet(roots);
    int id = intRBTreeSet.lastInt();
    while (id >= chatLog.start() && (isActive() || !intRBTreeSet.isEmpty())) {
      LoggedChatEvent loggedChatEvent = chatLog.lookup(id);
      if (loggedChatEvent instanceof LoggedChatMessage.Player) {
        LoggedChatMessage.Player event = (LoggedChatMessage.Player)loggedChatEvent;
        boolean context = acceptContext(event.message());
        if (intRBTreeSet.remove(id)) {
          trackContext(event.message());
          handler.accept(id, event);
        } else if (context) {
          handler.accept(id, event);
        } 
      } 
      id--;
    } 
  }
  
  public void trackContext(PlayerChatMessage message) {
    this.activeCollectors.add(new Collector(message));
  }
  
  public boolean acceptContext(PlayerChatMessage message) {
    boolean collected = false;
    Iterator<Collector> iterator = this.activeCollectors.iterator();
    while (iterator.hasNext()) {
      Collector collector = iterator.next();
      if (collector.accept(message)) {
        collected = true;
        if (collector.isComplete())
          iterator.remove(); 
      } 
    } 
    return collected;
  }
  
  public boolean isActive() {
    return !this.activeCollectors.isEmpty();
  }
  
  public static interface Handler {
    void accept(int param1Int, LoggedChatMessage.Player param1Player);
  }
  
  private class Collector {
    private final Set<MessageSignature> lastSeenSignatures;
    
    private PlayerChatMessage lastChainMessage;
    
    private boolean collectingChain = true;
    
    private int count;
    
    private Collector(PlayerChatMessage fromMessage) {
      this.lastSeenSignatures = new ObjectOpenHashSet(fromMessage.signedBody().lastSeen().entries());
      this.lastChainMessage = fromMessage;
    }
    
    private boolean accept(PlayerChatMessage message) {
      if (message.equals(this.lastChainMessage))
        return false; 
      boolean selected = this.lastSeenSignatures.remove(message.signature());
      if (this.collectingChain && this.lastChainMessage.sender().equals(message.sender()))
        if (this.lastChainMessage.link().isDescendantOf(message.link())) {
          selected = true;
          this.lastChainMessage = message;
        } else {
          this.collectingChain = false;
        }  
      if (selected)
        this.count++; 
      return selected;
    }
    
    private boolean isComplete() {
      return (this.count >= ChatReportContextBuilder.this.leadingCount || (!this.collectingChain && this.lastSeenSignatures.isEmpty()));
    }
  }
}
