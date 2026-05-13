package net.minecraft.server.packs;

import java.io.IOException;
import java.io.InputStream;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceMetadata;

public abstract class AbstractPackResources implements PackResources {
  private final PackLocationInfo location;
  
  private ResourceMetadata metadata;
  
  protected AbstractPackResources(PackLocationInfo location) {
    this.location = location;
  }
  
  public <T> T getMetadataSection(MetadataSectionType<T> metadataSerializer) throws IOException {
    if (this.metadata == null)
      this.metadata = loadMetadata(this); 
    return this.metadata.<T>getSection(metadataSerializer).orElse(null);
  }
  
  public static ResourceMetadata loadMetadata(PackResources packResources) throws IOException {
    IoSupplier<InputStream> metadata = packResources.getRootResource("pack.mcmeta");
    if (metadata == null)
      return ResourceMetadata.EMPTY; 
    try (InputStream resource = (InputStream)metadata.get()) {
      return ResourceMetadata.fromJsonStream(resource);
    } 
  }
  
  public PackLocationInfo location() {
    return this.location;
  }
}
