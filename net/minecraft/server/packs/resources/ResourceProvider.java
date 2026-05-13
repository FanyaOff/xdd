package net.minecraft.server.packs.resources;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.Identifier;

@FunctionalInterface
public interface ResourceProvider {
  public static final ResourceProvider EMPTY = location -> Optional.empty();
  
  default Resource getResourceOrThrow(Identifier location) throws FileNotFoundException {
    return getResource(location).orElseThrow(() -> new FileNotFoundException(location.toString()));
  }
  
  default InputStream open(Identifier location) throws IOException {
    return getResourceOrThrow(location).open();
  }
  
  default BufferedReader openAsReader(Identifier location) throws IOException {
    return getResourceOrThrow(location).openAsReader();
  }
  
  static ResourceProvider fromMap(Map<Identifier, Resource> map) {
    return location -> Optional.ofNullable((Resource)map.get(location));
  }
  
  Optional<Resource> getResource(Identifier paramIdentifier);
}
