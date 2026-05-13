package net.minecraft.server.packs;

import com.google.common.base.Joiner;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.FileUtil;
import net.minecraft.util.Util;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;

public class PathPackResources extends AbstractPackResources {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Joiner PATH_JOINER = Joiner.on("/");
  
  private final Path root;
  
  public PathPackResources(PackLocationInfo location, Path root) {
    super(location);
    this.root = root;
  }
  
  public IoSupplier<InputStream> getRootResource(String... path) {
    FileUtil.validatePath(path);
    Path pathInRoot = FileUtil.resolvePath(this.root, List.of(path));
    if (Files.exists(pathInRoot))
      return IoSupplier.create(pathInRoot); 
    return null;
  }
  
  public static boolean validatePath(Path path) {
    if (!SharedConstants.DEBUG_VALIDATE_RESOURCE_PATH_CASE)
      return true; 
    if (path.getFileSystem() != FileSystems.getDefault())
      return true; 
    try {
      return path.toRealPath().endsWith(path);
    } catch (IOException e) {
      LOGGER.warn("Failed to resolve real path for {}", path, e);
      return false;
    } 
  }
  
  private Path topPackDir(PackType type) {
    return this.root.resolve(type.getDirectory());
  }
  
  public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
    Path topDir = topPackDir(type);
    return getResource(topDir, location);
  }
  
  public static IoSupplier<InputStream> getResource(Path topDir, Identifier location) {
    Path namespaceDir = topDir.resolve(location.getNamespace());
    return (IoSupplier<InputStream>)FileUtil.decomposePath(location.getPath()).mapOrElse(decomposedPath -> {
          Path resolvedPath = FileUtil.resolvePath(namespaceDir, decomposedPath);
          return returnFileIfExists(resolvedPath);
        }, error -> {
          LOGGER.error("Invalid path {}: {}", location, error.message());
          return null;
        });
  }
  
  private static IoSupplier<InputStream> returnFileIfExists(Path resolvedPath) {
    if (Files.exists(resolvedPath) && validatePath(resolvedPath))
      return IoSupplier.create(resolvedPath); 
    return null;
  }
  
  public void listResources(PackType type, String namespace, String directory, PackResources.ResourceOutput output) {
    Path topDir = topPackDir(type);
    listResources(topDir, namespace, directory, output);
  }
  
  public static void listResources(Path topPath, String namespace, String directory, PackResources.ResourceOutput output) {
    FileUtil.decomposePath(directory)
      .ifSuccess(decomposedPath -> {
          Path namespaceDir = topPath.resolve(namespace);
          listPath(namespace, namespaceDir, decomposedPath, output);
        }).ifError(error -> 
        LOGGER.error("Invalid path {}: {}", directory, error.message()));
  }
  
  public static void listPath(String namespace, Path topDir, List<String> decomposedPrefixPath, PackResources.ResourceOutput output) {
    Path targetPath = FileUtil.resolvePath(topDir, decomposedPrefixPath);
    try (Stream<Path> files = Files.find(targetPath, Integer.MAX_VALUE, PathPackResources::isRegularFile)) {
      files.forEach(file -> {
            String resourcePath = PATH_JOINER.join(topDir.relativize(file));
            Identifier identifier = Identifier.tryBuild(namespace, resourcePath);
            if (identifier == null) {
              Util.logAndPauseIfInIde(String.format(Locale.ROOT, "Invalid path in pack: %s:%s, ignoring", namespace, resourcePath));
            } else {
              output.accept(identifier, IoSupplier.create(file));
            } 
          });
    } catch (NoSuchFileException|java.nio.file.NotDirectoryException e) {
    
    } catch (IOException e) {
      LOGGER.error("Failed to list path {}", targetPath, e);
    } 
  }
  
  private static boolean isRegularFile(Path file, BasicFileAttributes attributes) {
    if (SharedConstants.IS_RUNNING_IN_IDE)
      return (attributes.isRegularFile() && !StringUtils.equalsIgnoreCase(file.getFileName().toString(), ".ds_store")); 
    return attributes.isRegularFile();
  }
  
  public Set<String> getNamespaces(PackType type) {
    Path assetRoot = topPackDir(type);
    return getNamespaces(assetRoot);
  }
  
  public static Set<String> getNamespaces(Path rootDir) {
    Set<String> namespaces = new HashSet<>();
    try (DirectoryStream<Path> directDirs = Files.newDirectoryStream(rootDir)) {
      for (Path directDir : directDirs) {
        if (!Files.isDirectory(directDir)) {
          LOGGER.warn("Non-directory entry {} found in namespace directory, rejecting", directDir);
          continue;
        } 
        String namespace = directDir.getFileName().toString();
        if (Identifier.isValidNamespace(namespace)) {
          namespaces.add(namespace);
          continue;
        } 
        LOGGER.warn("Non {} character in namespace {} in pack directory {}, ignoring", "[a-z0-9_.-]", namespace, rootDir);
      } 
    } catch (NoSuchFileException|java.nio.file.NotDirectoryException e) {
    
    } catch (IOException e) {
      LOGGER.error("Failed to list path {}", rootDir, e);
    } 
    return namespaces;
  }
  
  public void close() {}
  
  public static class PathResourcesSupplier implements Pack.ResourcesSupplier {
    private final Path content;
    
    public PathResourcesSupplier(Path content) {
      this.content = content;
    }
    
    public PackResources openPrimary(PackLocationInfo location) {
      return new PathPackResources(location, this.content);
    }
    
    public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
      PackResources primary = openPrimary(location);
      List<String> overlays = metadata.overlays();
      if (overlays.isEmpty())
        return primary; 
      List<PackResources> overlayResources = new ArrayList<>(overlays.size());
      for (String overlay : overlays) {
        Path overlayRoot = this.content.resolve(overlay);
        overlayResources.add(new PathPackResources(location, overlayRoot));
      } 
      return new CompositePackResources(primary, overlayResources);
    }
  }
}
