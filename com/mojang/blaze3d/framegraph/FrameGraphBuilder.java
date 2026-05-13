package com.mojang.blaze3d.framegraph;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.ResourceDescriptor;
import com.mojang.blaze3d.resource.ResourceHandle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class FrameGraphBuilder {
  private final List<InternalVirtualResource<?>> internalResources = new ArrayList<>();
  
  private final List<ExternalResource<?>> externalResources = new ArrayList<>();
  
  private final List<Pass> passes = new ArrayList<>();
  
  public FramePass addPass(String name) {
    Pass pass = new Pass(this.passes.size(), name);
    this.passes.add(pass);
    return pass;
  }
  
  public <T> ResourceHandle<T> importExternal(String name, T resource) {
    ExternalResource<T> holder = new ExternalResource<>(name, null, resource);
    this.externalResources.add(holder);
    return holder.handle;
  }
  
  public <T> ResourceHandle<T> createInternal(String name, ResourceDescriptor<T> descriptor) {
    return (createInternalResource(name, descriptor, null)).handle;
  }
  
  private <T> InternalVirtualResource<T> createInternalResource(String name, ResourceDescriptor<T> descriptor, Pass createdBy) {
    int id = this.internalResources.size();
    InternalVirtualResource<T> resource = new InternalVirtualResource<>(id, name, createdBy, descriptor);
    this.internalResources.add(resource);
    return resource;
  }
  
  public void execute(GraphicsResourceAllocator resourceAllocator) {
    execute(resourceAllocator, Inspector.NONE);
  }
  
  public void execute(GraphicsResourceAllocator resourceAllocator, Inspector inspector) {
    BitSet passesToKeep = identifyPassesToKeep();
    List<Pass> passesInOrder = new ArrayList<>(passesToKeep.cardinality());
    BitSet visiting = new BitSet(this.passes.size());
    for (Pass pass : this.passes)
      resolvePassOrder(pass, passesToKeep, visiting, passesInOrder); 
    assignResourceLifetimes(passesInOrder);
    for (Pass pass : passesInOrder) {
      for (InternalVirtualResource<?> resource : pass.resourcesToAcquire) {
        inspector.acquireResource(resource.name);
        resource.acquire(resourceAllocator);
      } 
      inspector.beforeExecutePass(pass.name);
      pass.task.run();
      inspector.afterExecutePass(pass.name);
      for (int id = pass.resourcesToRelease.nextSetBit(0); id >= 0; id = pass.resourcesToRelease.nextSetBit(id + 1)) {
        InternalVirtualResource<?> resource = this.internalResources.get(id);
        inspector.releaseResource(resource.name);
        resource.release(resourceAllocator);
      } 
    } 
  }
  
  private BitSet identifyPassesToKeep() {
    Deque<Pass> scratchQueue = new ArrayDeque<>(this.passes.size());
    BitSet passesToKeep = new BitSet(this.passes.size());
    for (VirtualResource<?> resource : this.externalResources) {
      Pass pass = resource.handle.createdBy;
      if (pass != null)
        discoverAllRequiredPasses(pass, passesToKeep, scratchQueue); 
    } 
    for (Pass pass : this.passes) {
      if (pass.disableCulling)
        discoverAllRequiredPasses(pass, passesToKeep, scratchQueue); 
    } 
    return passesToKeep;
  }
  
  private void discoverAllRequiredPasses(Pass sourcePass, BitSet visited, Deque<Pass> passesToTrace) {
    passesToTrace.add(sourcePass);
    while (!passesToTrace.isEmpty()) {
      Pass pass = passesToTrace.poll();
      if (visited.get(pass.id))
        continue; 
      visited.set(pass.id);
      for (int id = pass.requiredPassIds.nextSetBit(0); id >= 0; id = pass.requiredPassIds.nextSetBit(id + 1))
        passesToTrace.add(this.passes.get(id)); 
    } 
  }
  
  private void resolvePassOrder(Pass pass, BitSet passesToFind, BitSet visiting, List<Pass> output) {
    if (visiting.get(pass.id)) {
      String involvedPasses = (String)visiting.stream()
        .mapToObj(id -> ((Pass)this.passes.get(id)).name)
        .collect(Collectors.joining(", "));
      throw new IllegalStateException("Frame graph cycle detected between " + involvedPasses);
    } 
    if (!passesToFind.get(pass.id))
      return; 
    visiting.set(pass.id);
    passesToFind.clear(pass.id);
    for (int id = pass.requiredPassIds.nextSetBit(0); id >= 0; id = pass.requiredPassIds.nextSetBit(id + 1))
      resolvePassOrder(this.passes.get(id), passesToFind, visiting, output); 
    for (Handle<?> handle : pass.writesFrom) {
      for (int i = handle.readBy.nextSetBit(0); i >= 0; i = handle.readBy.nextSetBit(i + 1)) {
        if (i != pass.id)
          resolvePassOrder(this.passes.get(i), passesToFind, visiting, output); 
      } 
    } 
    output.add(pass);
    visiting.clear(pass.id);
  }
  
  private void assignResourceLifetimes(Collection<Pass> passesInOrder) {
    Pass[] lastPassByResource = new Pass[this.internalResources.size()];
    for (Pass pass : passesInOrder) {
      for (int id = pass.requiredResourceIds.nextSetBit(0); id >= 0; id = pass.requiredResourceIds.nextSetBit(id + 1)) {
        InternalVirtualResource<?> resource = this.internalResources.get(id);
        Pass lastPass = lastPassByResource[id];
        lastPassByResource[id] = pass;
        if (lastPass == null) {
          pass.resourcesToAcquire.add(resource);
        } else {
          lastPass.resourcesToRelease.clear(id);
        } 
        pass.resourcesToRelease.set(id);
      } 
    } 
  }
  
  private class Pass implements FramePass {
    private final int id;
    
    private final String name;
    
    private final List<FrameGraphBuilder.Handle<?>> writesFrom = new ArrayList<>();
    
    private final BitSet requiredResourceIds = new BitSet();
    
    private final BitSet requiredPassIds = new BitSet();
    
    private Runnable task = () -> {
      
      };
    
    private final List<FrameGraphBuilder.InternalVirtualResource<?>> resourcesToAcquire = new ArrayList<>();
    
    private final BitSet resourcesToRelease = new BitSet();
    
    private boolean disableCulling;
    
    public Pass(int id, String name) {
      this.id = id;
      this.name = name;
    }
    
    private <T> void markResourceRequired(FrameGraphBuilder.Handle<T> handle) {
      FrameGraphBuilder.VirtualResource<T> virtualResource = handle.holder;
      if (virtualResource instanceof FrameGraphBuilder.InternalVirtualResource) {
        FrameGraphBuilder.InternalVirtualResource<?> resource = (FrameGraphBuilder.InternalVirtualResource)virtualResource;
        this.requiredResourceIds.set(resource.id);
      } 
    }
    
    private void markPassRequired(Pass pass) {
      this.requiredPassIds.set(pass.id);
    }
    
    public <T> ResourceHandle<T> createsInternal(String name, ResourceDescriptor<T> descriptor) {
      FrameGraphBuilder.InternalVirtualResource<T> resource = FrameGraphBuilder.this.createInternalResource(name, descriptor, this);
      this.requiredResourceIds.set(resource.id);
      return resource.handle;
    }
    
    public <T> void reads(ResourceHandle<T> handle) {
      _reads((FrameGraphBuilder.Handle)handle);
    }
    
    private <T> void _reads(FrameGraphBuilder.Handle<T> handle) {
      markResourceRequired(handle);
      if (handle.createdBy != null)
        markPassRequired(handle.createdBy); 
      handle.readBy.set(this.id);
    }
    
    public <T> ResourceHandle<T> readsAndWrites(ResourceHandle<T> handle) {
      return _readsAndWrites((FrameGraphBuilder.Handle<T>)handle);
    }
    
    public void requires(FramePass pass) {
      this.requiredPassIds.set(((Pass)pass).id);
    }
    
    public void disableCulling() {
      this.disableCulling = true;
    }
    
    private <T> FrameGraphBuilder.Handle<T> _readsAndWrites(FrameGraphBuilder.Handle<T> handle) {
      this.writesFrom.add(handle);
      _reads(handle);
      return handle.writeAndAlias(this);
    }
    
    public void executes(Runnable task) {
      this.task = task;
    }
    
    public String toString() {
      return this.name;
    }
  }
  
  private static class Handle<T> implements ResourceHandle<T> {
    private final FrameGraphBuilder.VirtualResource<T> holder;
    
    private final int version;
    
    private final FrameGraphBuilder.Pass createdBy;
    
    private final BitSet readBy = new BitSet();
    
    private Handle<T> aliasedBy;
    
    private Handle(FrameGraphBuilder.VirtualResource<T> holder, int version, FrameGraphBuilder.Pass createdBy) {
      this.holder = holder;
      this.version = version;
      this.createdBy = createdBy;
    }
    
    public T get() {
      return this.holder.get();
    }
    
    private Handle<T> writeAndAlias(FrameGraphBuilder.Pass pass) {
      if (this.holder.handle != this)
        throw new IllegalStateException("Handle " + String.valueOf(this) + " is no longer valid, as its contents were moved into " + String.valueOf(this.aliasedBy)); 
      Handle<T> newHandle = new Handle(this.holder, this.version + 1, pass);
      this.holder.handle = newHandle;
      this.aliasedBy = newHandle;
      return newHandle;
    }
    
    public String toString() {
      if (this.createdBy != null)
        return String.valueOf(this.holder) + "#" + String.valueOf(this.holder) + " (from " + this.version + ")"; 
      return String.valueOf(this.holder) + "#" + String.valueOf(this.holder);
    }
  }
  
  private static abstract class VirtualResource<T> {
    public final String name;
    
    public FrameGraphBuilder.Handle<T> handle;
    
    public VirtualResource(String name, FrameGraphBuilder.Pass createdBy) {
      this.name = name;
      this.handle = new FrameGraphBuilder.Handle<>(this, 0, createdBy);
    }
    
    public abstract T get();
    
    public String toString() {
      return this.name;
    }
  }
  
  private static class InternalVirtualResource<T> extends VirtualResource<T> {
    private final int id;
    
    private final ResourceDescriptor<T> descriptor;
    
    private T physicalResource;
    
    public InternalVirtualResource(int id, String name, FrameGraphBuilder.Pass createdBy, ResourceDescriptor<T> descriptor) {
      super(name, createdBy);
      this.id = id;
      this.descriptor = descriptor;
    }
    
    public T get() {
      return Objects.requireNonNull(this.physicalResource, "Resource is not currently available");
    }
    
    public void acquire(GraphicsResourceAllocator allocator) {
      if (this.physicalResource != null)
        throw new IllegalStateException("Tried to acquire physical resource, but it was already assigned"); 
      this.physicalResource = allocator.acquire(this.descriptor);
    }
    
    public void release(GraphicsResourceAllocator allocator) {
      if (this.physicalResource == null)
        throw new IllegalStateException("Tried to release physical resource that was not allocated"); 
      allocator.release(this.descriptor, this.physicalResource);
      this.physicalResource = null;
    }
  }
  
  private static class ExternalResource<T> extends VirtualResource<T> {
    private final T resource;
    
    public ExternalResource(String name, FrameGraphBuilder.Pass createdBy, T resource) {
      super(name, createdBy);
      this.resource = resource;
    }
    
    public T get() {
      return this.resource;
    }
  }
  
  public static interface Inspector {
    public static final Inspector NONE = new Inspector() {
      
      };
    
    default void acquireResource(String name) {}
    
    default void releaseResource(String name) {}
    
    default void beforeExecutePass(String name) {}
    
    default void afterExecutePass(String name) {}
  }
  
  class null implements Inspector {}
}
