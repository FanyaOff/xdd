package com.mojang.blaze3d.resource;

public interface GraphicsResourceAllocator {
  public static final GraphicsResourceAllocator UNPOOLED = new GraphicsResourceAllocator() {
      public <T> T acquire(ResourceDescriptor<T> descriptor) {
        T resource = descriptor.allocate();
        descriptor.prepare(resource);
        return resource;
      }
      
      public <T> void release(ResourceDescriptor<T> descriptor, T resource) {
        descriptor.free(resource);
      }
    };
  
  <T> T acquire(ResourceDescriptor<T> paramResourceDescriptor);
  
  <T> void release(ResourceDescriptor<T> paramResourceDescriptor, T paramT);
}
