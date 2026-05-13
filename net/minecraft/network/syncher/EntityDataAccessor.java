package net.minecraft.network.syncher;

public final class EntityDataAccessor<T> extends Record {
  private final int id;
  
  private final EntityDataSerializer<T> serializer;
  
  public EntityDataAccessor(int id, EntityDataSerializer<T> serializer) {
    this.id = id;
    this.serializer = serializer;
  }
  
  public int id() {
    return this.id;
  }
  
  public EntityDataSerializer<T> serializer() {
    return this.serializer;
  }
  
  public boolean equals(Object o) {
    if (this == o)
      return true; 
    if (o == null || getClass() != o.getClass())
      return false; 
    EntityDataAccessor<?> that = (EntityDataAccessor)o;
    return (this.id == that.id);
  }
  
  public int hashCode() {
    return this.id;
  }
  
  public String toString() {
    return "<entity data: " + this.id + ">";
  }
}
