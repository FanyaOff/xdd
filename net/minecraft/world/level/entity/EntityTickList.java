package net.minecraft.world.level.entity;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;

public class EntityTickList {
  private Int2ObjectMap<Entity> active = new Int2ObjectLinkedOpenHashMap();
  
  private Int2ObjectMap<Entity> passive = new Int2ObjectLinkedOpenHashMap();
  
  private Int2ObjectMap<Entity> iterated;
  
  private void ensureActiveIsNotIterated() {
    if (this.iterated == this.active) {
      this.passive.clear();
      for (ObjectIterator<Int2ObjectMap.Entry<Entity>> objectIterator = Int2ObjectMaps.fastIterable(this.active).iterator(); objectIterator.hasNext(); ) {
        Int2ObjectMap.Entry<Entity> entry = objectIterator.next();
        this.passive.put(entry.getIntKey(), entry.getValue());
      } 
      Int2ObjectMap<Entity> tmp = this.active;
      this.active = this.passive;
      this.passive = tmp;
    } 
  }
  
  public void add(Entity entity) {
    ensureActiveIsNotIterated();
    this.active.put(entity.getId(), entity);
  }
  
  public void remove(Entity entity) {
    ensureActiveIsNotIterated();
    this.active.remove(entity.getId());
  }
  
  public boolean contains(Entity entity) {
    return this.active.containsKey(entity.getId());
  }
  
  public void forEach(Consumer<Entity> output) {
    if (this.iterated != null)
      throw new UnsupportedOperationException("Only one concurrent iteration supported"); 
    this.iterated = this.active;
    try {
      for (ObjectIterator<Entity> objectIterator = this.active.values().iterator(); objectIterator.hasNext(); ) {
        Entity entity = objectIterator.next();
        output.accept(entity);
      } 
    } finally {
      this.iterated = null;
    } 
  }
}
