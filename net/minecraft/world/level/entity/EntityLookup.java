package net.minecraft.world.level.entity;

import com.google.common.collect.Iterables;
import com.google.common.collect.Maps;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.AbortableIterationConsumer;
import org.slf4j.Logger;

public class EntityLookup<T extends EntityAccess> {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final Int2ObjectMap<T> byId = new Int2ObjectLinkedOpenHashMap();
  
  private final Map<UUID, T> byUuid = Maps.newHashMap();
  
  public <U extends T> void getEntities(EntityTypeTest<T, U> type, AbortableIterationConsumer<U> consumer) {
    for (ObjectIterator<T> objectIterator = this.byId.values().iterator(); objectIterator.hasNext(); ) {
      T entity = objectIterator.next();
      EntityAccess entityAccess = (EntityAccess)type.tryCast(entity);
      if (entityAccess != null && 
        consumer.accept((U)entityAccess).shouldAbort())
        return; 
    } 
  }
  
  public Iterable<T> getAllEntities() {
    return Iterables.unmodifiableIterable((Iterable)this.byId.values());
  }
  
  public void add(T entity) {
    UUID uuid = entity.getUUID();
    if (this.byUuid.containsKey(uuid)) {
      LOGGER.warn("Duplicate entity UUID {}: {}", uuid, entity);
      return;
    } 
    this.byUuid.put(uuid, entity);
    this.byId.put(entity.getId(), entity);
  }
  
  public void remove(T entity) {
    this.byUuid.remove(entity.getUUID());
    this.byId.remove(entity.getId());
  }
  
  public T getEntity(int id) {
    return (T)this.byId.get(id);
  }
  
  public T getEntity(UUID id) {
    return this.byUuid.get(id);
  }
  
  public int count() {
    return this.byUuid.size();
  }
}
