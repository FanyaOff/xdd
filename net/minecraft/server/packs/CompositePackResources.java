package net.minecraft.server.packs;

import com.google.common.collect.Lists;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;

public class CompositePackResources implements PackResources {
  private final PackResources primaryPackResources;
  
  private final List<PackResources> packResourcesStack;
  
  public CompositePackResources(PackResources primaryPackResources, List<PackResources> overlayPackResources) {
    this.primaryPackResources = primaryPackResources;
    List<PackResources> stack = new ArrayList<>(overlayPackResources.size() + 1);
    stack.addAll(Lists.reverse(overlayPackResources));
    stack.add(primaryPackResources);
    this.packResourcesStack = List.copyOf(stack);
  }
  
  public IoSupplier<InputStream> getRootResource(String... path) {
    return this.primaryPackResources.getRootResource(path);
  }
  
  public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
    for (PackResources packResources : this.packResourcesStack) {
      IoSupplier<InputStream> resource = packResources.getResource(type, location);
      if (resource != null)
        return resource; 
    } 
    return null;
  }
  
  public void listResources(PackType type, String namespace, String directory, PackResources.ResourceOutput output) {
    Map<Identifier, IoSupplier<InputStream>> result = new HashMap<>();
    for (PackResources packResources : this.packResourcesStack) {
      Objects.requireNonNull(result);
      packResources.listResources(type, namespace, directory, result::putIfAbsent);
    } 
    result.forEach(output);
  }
  
  public Set<String> getNamespaces(PackType type) {
    Set<String> result = new HashSet<>();
    for (PackResources overlayPackResource : this.packResourcesStack)
      result.addAll(overlayPackResource.getNamespaces(type)); 
    return result;
  }
  
  public <T> T getMetadataSection(MetadataSectionType<T> metadataSerializer) throws IOException {
    return this.primaryPackResources.getMetadataSection(metadataSerializer);
  }
  
  public PackLocationInfo location() {
    return this.primaryPackResources.location();
  }
  
  public void close() {
    this.packResourcesStack.forEach(PackResources::close);
  }
}
