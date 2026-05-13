package net.minecraft.advancements;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.Set;

public class AdvancementNode {
  private final AdvancementHolder holder;
  
  private final AdvancementNode parent;
  
  private final Set<AdvancementNode> children = new ReferenceOpenHashSet();
  
  @VisibleForTesting
  public AdvancementNode(AdvancementHolder holder, AdvancementNode parent) {
    this.holder = holder;
    this.parent = parent;
  }
  
  public Advancement advancement() {
    return this.holder.value();
  }
  
  public AdvancementHolder holder() {
    return this.holder;
  }
  
  public AdvancementNode parent() {
    return this.parent;
  }
  
  public AdvancementNode root() {
    return getRoot(this);
  }
  
  public static AdvancementNode getRoot(AdvancementNode advancement) {
    AdvancementNode root = advancement;
    while (true) {
      AdvancementNode parent = root.parent();
      if (parent == null)
        return root; 
      root = parent;
    } 
  }
  
  public Iterable<AdvancementNode> children() {
    return this.children;
  }
  
  @VisibleForTesting
  public void addChild(AdvancementNode child) {
    this.children.add(child);
  }
  
  public boolean equals(Object obj) {
    if (this == obj)
      return true; 
    if (obj instanceof AdvancementNode) {
      AdvancementNode that = (AdvancementNode)obj;
      if (this.holder.equals(that.holder))
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return this.holder.hashCode();
  }
  
  public String toString() {
    return this.holder.id().toString();
  }
}
