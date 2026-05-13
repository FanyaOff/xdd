package net.minecraft.client.multiplayer.chat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.List;

public class ChatLog {
  private final LoggedChatEvent[] buffer;
  
  private int nextId;
  
  public static Codec<ChatLog> codec(int capacity) {
    return Codec.list(LoggedChatEvent.CODEC).comapFlatMap(loggedChatEvents -> {
          int parsedSize = loggedChatEvents.size();
          if (parsedSize > capacity)
            return DataResult.error(() -> "Expected: a buffer of size less than or equal to " + capacity + " but: " + parsedSize + " is greater than " + capacity); 
          return DataResult.success(new ChatLog(capacity, loggedChatEvents));
        }, ChatLog::loggedChatEvents);
  }
  
  public ChatLog(int capacity) {
    this.buffer = new LoggedChatEvent[capacity];
  }
  
  private ChatLog(int capacity, List<LoggedChatEvent> buffer) {
    this.buffer = (LoggedChatEvent[])buffer.toArray(size -> new LoggedChatEvent[capacity]);
    this.nextId = buffer.size();
  }
  
  private List<LoggedChatEvent> loggedChatEvents() {
    List<LoggedChatEvent> loggedChatEvents = new ArrayList<>(size());
    for (int i = start(); i <= end(); i++)
      loggedChatEvents.add(lookup(i)); 
    return loggedChatEvents;
  }
  
  public void push(LoggedChatEvent event) {
    this.buffer[index(this.nextId++)] = event;
  }
  
  public LoggedChatEvent lookup(int id) {
    return (id >= start() && id <= end()) ? this.buffer[index(id)] : null;
  }
  
  private int index(int id) {
    return id % this.buffer.length;
  }
  
  public int start() {
    return Math.max(this.nextId - this.buffer.length, 0);
  }
  
  public int end() {
    return this.nextId - 1;
  }
  
  private int size() {
    return end() - start() + 1;
  }
}
