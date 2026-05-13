package net.minecraft.server.packs.resources;

import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import org.slf4j.Logger;

public class MultiPackResourceManager implements CloseableResourceManager {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final Map<String, FallbackResourceManager> namespacedManagers;
  
  private final List<PackResources> packs;
  
  public MultiPackResourceManager(PackType type, List<PackResources> packs) {
    this.packs = List.copyOf(packs);
    Map<String, FallbackResourceManager> namespacedManagers = new HashMap<>();
    List<String> namespaces = packs.stream().flatMap(p -> p.getNamespaces(type).stream()).distinct().toList();
    for (PackResources pack : packs) {
      ResourceFilterSection filterSection = getPackFilterSection(pack);
      Set<String> providedNamespaces = pack.getNamespaces(type);
      Predicate<Identifier> pathFilter = (filterSection != null) ? (location -> filterSection.isPathFiltered(location.getPath())) : null;
      for (String namespace : namespaces) {
        boolean packContainsNamespace = providedNamespaces.contains(namespace);
        boolean filterMatchesNamespace = (filterSection != null && filterSection.isNamespaceFiltered(namespace));
        if (packContainsNamespace || filterMatchesNamespace) {
          FallbackResourceManager fallbackResourceManager = namespacedManagers.get(namespace);
          if (fallbackResourceManager == null) {
            fallbackResourceManager = new FallbackResourceManager(type, namespace);
            namespacedManagers.put(namespace, fallbackResourceManager);
          } 
          if (packContainsNamespace && filterMatchesNamespace) {
            fallbackResourceManager.push(pack, pathFilter);
            continue;
          } 
          if (packContainsNamespace) {
            fallbackResourceManager.push(pack);
            continue;
          } 
          fallbackResourceManager.pushFilterOnly(pack.packId(), pathFilter);
        } 
      } 
    } 
    this.namespacedManagers = namespacedManagers;
  }
  
  private ResourceFilterSection getPackFilterSection(PackResources pack) {
    try {
      return pack.<ResourceFilterSection>getMetadataSection(ResourceFilterSection.TYPE);
    } catch (Exception e) {
      LOGGER.error("Failed to get filter section from pack {}", pack.packId());
      return null;
    } 
  }
  
  public Set<String> getNamespaces() {
    return this.namespacedManagers.keySet();
  }
  
  public Optional<Resource> getResource(Identifier location) {
    ResourceManager pack = this.namespacedManagers.get(location.getNamespace());
    if (pack != null)
      return pack.getResource(location); 
    return Optional.empty();
  }
  
  public List<Resource> getResourceStack(Identifier location) {
    ResourceManager pack = this.namespacedManagers.get(location.getNamespace());
    if (pack != null)
      return pack.getResourceStack(location); 
    return List.of();
  }
  
  public Map<Identifier, Resource> listResources(String directory, Predicate<Identifier> filter) {
    checkTrailingDirectoryPath(directory);
    Map<Identifier, Resource> result = new TreeMap<>();
    for (FallbackResourceManager manager : this.namespacedManagers.values())
      result.putAll(manager.listResources(directory, filter)); 
    return result;
  }
  
  public Map<Identifier, List<Resource>> listResourceStacks(String directory, Predicate<Identifier> filter) {
    checkTrailingDirectoryPath(directory);
    Map<Identifier, List<Resource>> result = new TreeMap<>();
    for (FallbackResourceManager manager : this.namespacedManagers.values())
      result.putAll(manager.listResourceStacks(directory, filter)); 
    return result;
  }
  
  private static void checkTrailingDirectoryPath(String directory) {
    if (directory.endsWith("/"))
      throw new IllegalArgumentException("Trailing slash in path " + directory); 
  }
  
  public Stream<PackResources> listPacks() {
    return this.packs.stream();
  }
  
  public void close() {
    this.packs.forEach(PackResources::close);
  }
}
