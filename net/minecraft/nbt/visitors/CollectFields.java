package net.minecraft.nbt.visitors;

import com.google.common.collect.ImmutableSet;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StreamTagVisitor;
import net.minecraft.nbt.TagType;

public class CollectFields extends CollectToTag {
  private int fieldsToGetCount;
  
  private final Set<TagType<?>> wantedTypes;
  
  private final Deque<FieldTree> stack = new ArrayDeque<>();
  
  public CollectFields(FieldSelector... wantedFields) {
    this.fieldsToGetCount = wantedFields.length;
    ImmutableSet.Builder<TagType<?>> wantedTypes = ImmutableSet.builder();
    FieldTree rootFrame = FieldTree.createRoot();
    for (FieldSelector wantedField : wantedFields) {
      rootFrame.addEntry(wantedField);
      wantedTypes.add(wantedField.type());
    } 
    this.stack.push(rootFrame);
    wantedTypes.add(CompoundTag.TYPE);
    this.wantedTypes = (Set<TagType<?>>)wantedTypes.build();
  }
  
  public StreamTagVisitor.ValueResult visitRootEntry(TagType<?> type) {
    if (type != CompoundTag.TYPE)
      return StreamTagVisitor.ValueResult.HALT; 
    return super.visitRootEntry(type);
  }
  
  public StreamTagVisitor.EntryResult visitEntry(TagType<?> type) {
    FieldTree currentFrame = this.stack.element();
    if (depth() > currentFrame.depth())
      return super.visitEntry(type); 
    if (this.fieldsToGetCount <= 0)
      return StreamTagVisitor.EntryResult.BREAK; 
    if (!this.wantedTypes.contains(type))
      return StreamTagVisitor.EntryResult.SKIP; 
    return super.visitEntry(type);
  }
  
  public StreamTagVisitor.EntryResult visitEntry(TagType<?> type, String id) {
    FieldTree currentFrame = this.stack.element();
    if (depth() > currentFrame.depth())
      return super.visitEntry(type, id); 
    if (currentFrame.selectedFields().remove(id, type)) {
      this.fieldsToGetCount--;
      return super.visitEntry(type, id);
    } 
    if (type == CompoundTag.TYPE) {
      FieldTree newFrame = currentFrame.fieldsToRecurse().get(id);
      if (newFrame != null) {
        this.stack.push(newFrame);
        return super.visitEntry(type, id);
      } 
    } 
    return StreamTagVisitor.EntryResult.SKIP;
  }
  
  public StreamTagVisitor.ValueResult visitContainerEnd() {
    if (depth() == this.stack.element().depth())
      this.stack.pop(); 
    return super.visitContainerEnd();
  }
  
  public int getMissingFieldCount() {
    return this.fieldsToGetCount;
  }
}
