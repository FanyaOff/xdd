package net.minecraft.server.permissions;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import java.util.Collection;

public class PermissionSetUnion implements PermissionSet {
  private final ReferenceSet<PermissionSet> permissions = new ReferenceArraySet();
  
  PermissionSetUnion(PermissionSet first, PermissionSet second) {
    this.permissions.add(first);
    this.permissions.add(second);
    ensureNoUnionsWithinUnions();
  }
  
  private PermissionSetUnion(ReferenceSet<PermissionSet> oldPermissions, PermissionSet other) {
    this.permissions.addAll((Collection)oldPermissions);
    this.permissions.add(other);
    ensureNoUnionsWithinUnions();
  }
  
  private PermissionSetUnion(ReferenceSet<PermissionSet> oldPermissions, ReferenceSet<PermissionSet> other) {
    this.permissions.addAll((Collection)oldPermissions);
    this.permissions.addAll((Collection)other);
    ensureNoUnionsWithinUnions();
  }
  
  public boolean hasPermission(Permission permission) {
    for (ObjectIterator<PermissionSet> objectIterator = this.permissions.iterator(); objectIterator.hasNext(); ) {
      PermissionSet set = objectIterator.next();
      if (set.hasPermission(permission))
        return true; 
    } 
    return false;
  }
  
  public PermissionSet union(PermissionSet other) {
    if (other instanceof PermissionSetUnion) {
      PermissionSetUnion otherUnion = (PermissionSetUnion)other;
      return new PermissionSetUnion(this.permissions, otherUnion.permissions);
    } 
    return new PermissionSetUnion(this.permissions, other);
  }
  
  @VisibleForTesting
  public ReferenceSet<PermissionSet> getPermissions() {
    return new ReferenceArraySet(this.permissions);
  }
  
  private void ensureNoUnionsWithinUnions() {
    for (ObjectIterator<PermissionSet> objectIterator = this.permissions.iterator(); objectIterator.hasNext(); ) {
      PermissionSet set = objectIterator.next();
      if (set instanceof PermissionSetUnion)
        throw new IllegalArgumentException("Cannot have PermissionSetUnion within another PermissionSetUnion"); 
    } 
  }
}
