package net.minecraft.server.packs;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Sets;
import com.mojang.logging.LogUtils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.IoSupplier;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;

public class FilePackResources extends AbstractPackResources {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final SharedZipFileAccess zipFileAccess;
  
  private final String prefix;
  
  private FilePackResources(PackLocationInfo location, SharedZipFileAccess zipFileAccess, String prefix) {
    super(location);
    this.zipFileAccess = zipFileAccess;
    this.prefix = prefix;
  }
  
  private static String getPathFromLocation(PackType type, Identifier location) {
    return String.format(Locale.ROOT, "%s/%s/%s", type.getDirectory(), location.getNamespace(), location.getPath());
  }
  
  public IoSupplier<InputStream> getRootResource(String... path) {
    return getResource(String.join("/", path));
  }
  
  public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
    return getResource(getPathFromLocation(type, location));
  }
  
  private String addPrefix(String path) {
    if (this.prefix.isEmpty())
      return path; 
    return this.prefix + "/" + this.prefix;
  }
  
  private IoSupplier<InputStream> getResource(String path) {
    ZipFile zipFile = this.zipFileAccess.getOrCreateZipFile();
    if (zipFile == null)
      return null; 
    ZipEntry entry = zipFile.getEntry(addPrefix(path));
    if (entry == null)
      return null; 
    return IoSupplier.create(zipFile, entry);
  }
  
  public Set<String> getNamespaces(PackType type) {
    ZipFile zipFile = this.zipFileAccess.getOrCreateZipFile();
    if (zipFile == null)
      return Set.of(); 
    Enumeration<? extends ZipEntry> entries = zipFile.entries();
    Set<String> namespaces = Sets.newHashSet();
    String typePrefix = addPrefix(type.getDirectory() + "/");
    while (entries.hasMoreElements()) {
      ZipEntry zipEntry = entries.nextElement();
      String name = zipEntry.getName();
      String namespace = extractNamespace(typePrefix, name);
      if (!namespace.isEmpty()) {
        if (Identifier.isValidNamespace(namespace)) {
          namespaces.add(namespace);
          continue;
        } 
        LOGGER.warn("Non {} character in namespace {} in pack {}, ignoring", "[a-z0-9_.-]", namespace, this.zipFileAccess.file);
      } 
    } 
    return namespaces;
  }
  
  @VisibleForTesting
  public static String extractNamespace(String prefix, String name) {
    if (!name.startsWith(prefix))
      return ""; 
    int prefixLength = prefix.length();
    int firstPart = name.indexOf('/', prefixLength);
    if (firstPart == -1)
      return name.substring(prefixLength); 
    return name.substring(prefixLength, firstPart);
  }
  
  public void close() {
    this.zipFileAccess.close();
  }
  
  public void listResources(PackType type, String namespace, String directory, PackResources.ResourceOutput output) {
    ZipFile zipFile = this.zipFileAccess.getOrCreateZipFile();
    if (zipFile == null)
      return; 
    Enumeration<? extends ZipEntry> entries = zipFile.entries();
    String root = addPrefix(type.getDirectory() + "/" + type.getDirectory() + "/");
    String prefix = root + root + "/";
    while (entries.hasMoreElements()) {
      ZipEntry zipEntry = entries.nextElement();
      if (zipEntry.isDirectory())
        continue; 
      String name = zipEntry.getName();
      if (!name.startsWith(prefix))
        continue; 
      String path = name.substring(root.length());
      Identifier id = Identifier.tryBuild(namespace, path);
      if (id != null) {
        output.accept(id, IoSupplier.create(zipFile, zipEntry));
        continue;
      } 
      LOGGER.warn("Invalid path in datapack: {}:{}, ignoring", namespace, path);
    } 
  }
  
  private static class SharedZipFileAccess implements AutoCloseable {
    private final File file;
    
    private ZipFile zipFile;
    
    private boolean failedToLoad;
    
    private SharedZipFileAccess(File file) {
      this.file = file;
    }
    
    private ZipFile getOrCreateZipFile() {
      if (this.failedToLoad)
        return null; 
      if (this.zipFile == null)
        try {
          this.zipFile = new ZipFile(this.file);
        } catch (IOException e) {
          FilePackResources.LOGGER.error("Failed to open pack {}", this.file, e);
          this.failedToLoad = true;
          return null;
        }  
      return this.zipFile;
    }
    
    public void close() {
      if (this.zipFile != null) {
        IOUtils.closeQuietly(this.zipFile);
        this.zipFile = null;
      } 
    }
    
    protected void finalize() throws Throwable {
      close();
      super.finalize();
    }
  }
  
  public static class FileResourcesSupplier implements Pack.ResourcesSupplier {
    private final File content;
    
    public FileResourcesSupplier(Path content) {
      this(content.toFile());
    }
    
    public FileResourcesSupplier(File content) {
      this.content = content;
    }
    
    public PackResources openPrimary(PackLocationInfo location) {
      FilePackResources.SharedZipFileAccess fileAccess = new FilePackResources.SharedZipFileAccess(this.content);
      return new FilePackResources(location, fileAccess, "");
    }
    
    public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
      FilePackResources.SharedZipFileAccess fileAccess = new FilePackResources.SharedZipFileAccess(this.content);
      PackResources primary = new FilePackResources(location, fileAccess, "");
      List<String> overlays = metadata.overlays();
      if (overlays.isEmpty())
        return primary; 
      List<PackResources> overlayResources = new ArrayList<>(overlays.size());
      for (String overlay : overlays)
        overlayResources.add(new FilePackResources(location, fileAccess, overlay)); 
      return new CompositePackResources(primary, overlayResources);
    }
  }
}
