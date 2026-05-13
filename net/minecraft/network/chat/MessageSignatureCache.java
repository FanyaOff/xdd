package net.minecraft.network.chat;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import java.util.ArrayDeque;
import java.util.List;

public class MessageSignatureCache {
  public static final int NOT_FOUND = -1;
  
  private static final int DEFAULT_CAPACITY = 128;
  
  private final MessageSignature[] entries;
  
  public MessageSignatureCache(int capacity) {
    this.entries = new MessageSignature[capacity];
  }
  
  public static MessageSignatureCache createDefault() {
    return new MessageSignatureCache(128);
  }
  
  public int pack(MessageSignature signature) {
    for (int i = 0; i < this.entries.length; i++) {
      if (signature.equals(this.entries[i]))
        return i; 
    } 
    return -1;
  }
  
  public MessageSignature unpack(int id) {
    return this.entries[id];
  }
  
  public void push(SignedMessageBody body, MessageSignature signature) {
    List<MessageSignature> lastSeen = body.lastSeen().entries();
    ArrayDeque<MessageSignature> queue = new ArrayDeque<>(lastSeen.size() + 1);
    queue.addAll(lastSeen);
    if (signature != null)
      queue.add(signature); 
    push(queue);
  }
  
  @VisibleForTesting
  void push(List<MessageSignature> entries) {
    push(new ArrayDeque<>(entries));
  }
  
  private void push(ArrayDeque<MessageSignature> queue) {
    ObjectOpenHashSet objectOpenHashSet = new ObjectOpenHashSet(queue);
    int i = 0;
    while (!queue.isEmpty() && i < this.entries.length) {
      MessageSignature entry = this.entries[i];
      this.entries[i] = queue.removeLast();
      if (entry != null && !objectOpenHashSet.contains(entry))
        queue.addFirst(entry); 
      i++;
    } 
  }
}
