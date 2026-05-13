package net.minecraft.world.inventory;

import net.minecraft.network.HashedPatchMap;
import net.minecraft.network.HashedStack;
import net.minecraft.world.item.ItemStack;

public interface RemoteSlot {
  public static final RemoteSlot PLACEHOLDER = new RemoteSlot() {
      public void receive(HashedStack incoming) {}
      
      public void force(ItemStack outgoing) {}
      
      public boolean matches(ItemStack local) {
        return true;
      }
    };
  
  void force(ItemStack paramItemStack);
  
  void receive(HashedStack paramHashedStack);
  
  boolean matches(ItemStack paramItemStack);
  
  public static class Synchronized implements RemoteSlot {
    private final HashedPatchMap.HashGenerator hasher;
    
    private ItemStack remoteStack = null;
    
    private HashedStack remoteHash = null;
    
    public Synchronized(HashedPatchMap.HashGenerator hasher) {
      this.hasher = hasher;
    }
    
    public void force(ItemStack outgoing) {
      this.remoteStack = outgoing.copy();
      this.remoteHash = null;
    }
    
    public void receive(HashedStack incoming) {
      this.remoteStack = null;
      this.remoteHash = incoming;
    }
    
    public boolean matches(ItemStack local) {
      if (this.remoteStack != null)
        return ItemStack.matches(this.remoteStack, local); 
      if (this.remoteHash != null && 
        this.remoteHash.matches(local, this.hasher)) {
        this.remoteStack = local.copy();
        return true;
      } 
      return false;
    }
    
    public void copyFrom(Synchronized other) {
      this.remoteStack = other.remoteStack;
      this.remoteHash = other.remoteHash;
    }
  }
}
