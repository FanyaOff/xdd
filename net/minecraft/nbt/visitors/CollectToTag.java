package net.minecraft.nbt.visitors;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StreamTagVisitor;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagType;

public class CollectToTag implements StreamTagVisitor {
  private final Deque<ContainerBuilder> containerStack = new ArrayDeque<>();
  
  public CollectToTag() {
    this.containerStack.addLast(new RootBuilder());
  }
  
  public Tag getResult() {
    return this.containerStack.getFirst().build();
  }
  
  protected int depth() {
    return this.containerStack.size() - 1;
  }
  
  private void appendEntry(Tag instance) {
    this.containerStack.getLast().acceptValue(instance);
  }
  
  public StreamTagVisitor.ValueResult visitEnd() {
    appendEntry(EndTag.INSTANCE);
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(String value) {
    appendEntry(StringTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(byte value) {
    appendEntry(ByteTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(short value) {
    appendEntry(ShortTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(int value) {
    appendEntry(IntTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(long value) {
    appendEntry(LongTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(float value) {
    appendEntry(FloatTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(double value) {
    appendEntry(DoubleTag.valueOf(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(byte[] value) {
    appendEntry(new ByteArrayTag(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(int[] value) {
    appendEntry(new IntArrayTag(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visit(long[] value) {
    appendEntry(new LongArrayTag(value));
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visitList(TagType<?> elementType, int size) {
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.EntryResult visitElement(TagType<?> type, int index) {
    enterContainerIfNeeded(type);
    return StreamTagVisitor.EntryResult.ENTER;
  }
  
  public StreamTagVisitor.EntryResult visitEntry(TagType<?> type) {
    return StreamTagVisitor.EntryResult.ENTER;
  }
  
  public StreamTagVisitor.EntryResult visitEntry(TagType<?> type, String id) {
    this.containerStack.getLast().acceptKey(id);
    enterContainerIfNeeded(type);
    return StreamTagVisitor.EntryResult.ENTER;
  }
  
  private void enterContainerIfNeeded(TagType<?> type) {
    if (type == ListTag.TYPE) {
      this.containerStack.addLast(new ListBuilder());
    } else if (type == CompoundTag.TYPE) {
      this.containerStack.addLast(new CompoundBuilder());
    } 
  }
  
  public StreamTagVisitor.ValueResult visitContainerEnd() {
    ContainerBuilder container = this.containerStack.removeLast();
    Tag tag = container.build();
    if (tag != null)
      this.containerStack.getLast().acceptValue(tag); 
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  public StreamTagVisitor.ValueResult visitRootEntry(TagType<?> type) {
    enterContainerIfNeeded(type);
    return StreamTagVisitor.ValueResult.CONTINUE;
  }
  
  private static interface ContainerBuilder {
    default void acceptKey(String id) {}
    
    void acceptValue(Tag param1Tag);
    
    Tag build();
  }
  
  private static class RootBuilder implements ContainerBuilder {
    private Tag result;
    
    public void acceptValue(Tag tag) {
      this.result = tag;
    }
    
    public Tag build() {
      return this.result;
    }
  }
  
  private static class CompoundBuilder implements ContainerBuilder {
    private final CompoundTag compound = new CompoundTag();
    
    private String lastId = "";
    
    public void acceptKey(String id) {
      this.lastId = id;
    }
    
    public void acceptValue(Tag tag) {
      this.compound.put(this.lastId, tag);
    }
    
    public Tag build() {
      return this.compound;
    }
  }
  
  private static class ListBuilder implements ContainerBuilder {
    private final ListTag list = new ListTag();
    
    public void acceptValue(Tag tag) {
      this.list.addAndUnwrap(tag);
    }
    
    public Tag build() {
      return this.list;
    }
  }
}
