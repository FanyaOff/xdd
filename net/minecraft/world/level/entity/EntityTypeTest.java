package net.minecraft.world.level.entity;

public interface EntityTypeTest<B, T extends B> {
  static <B, T extends B> EntityTypeTest<B, T> forClass(final Class<T> cls) {
    return new EntityTypeTest<>() {
        public T tryCast(B entity) {
          return cls.isInstance(entity) ? (T)entity : null;
        }
        
        public Class<? extends B> getBaseClass() {
          return cls;
        }
      };
  }
  
  static <B, T extends B> EntityTypeTest<B, T> forExactClass(final Class<T> cls) {
    return new EntityTypeTest<>() {
        public T tryCast(B entity) {
          return cls.equals(entity.getClass()) ? (T)entity : null;
        }
        
        public Class<? extends B> getBaseClass() {
          return cls;
        }
      };
  }
  
  T tryCast(B paramB);
  
  Class<? extends B> getBaseClass();
}
