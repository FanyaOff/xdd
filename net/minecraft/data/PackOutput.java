package net.minecraft.data;

import java.nio.file.Path;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public class PackOutput {
  private final Path outputFolder;
  
  public PackOutput(Path outputFolder) {
    this.outputFolder = outputFolder;
  }
  
  public Path getOutputFolder() {
    return this.outputFolder;
  }
  
  public Path getOutputFolder(Target target) {
    return getOutputFolder().resolve(target.directory);
  }
  
  public enum Target {
    DATA_PACK("data"),
    RESOURCE_PACK("assets"),
    REPORTS("reports");
    
    private final String directory;
    
    Target(String directory) {
      this.directory = directory;
    }
  }
  
  public static class PathProvider {
    private final Path root;
    
    private final String kind;
    
    private PathProvider(PackOutput output, PackOutput.Target target, String kind) {
      this.root = output.getOutputFolder(target);
      this.kind = kind;
    }
    
    public Path file(Identifier element, String extension) {
      return element.withPath((UnaryOperator<String>)(path -> this.kind + "/" + this.kind + "." + path)).resolveAgainst(this.root);
    }
    
    public Path json(Identifier element) {
      return element.withPath((UnaryOperator<String>)(path -> this.kind + "/" + this.kind + ".json")).resolveAgainst(this.root);
    }
    
    public Path json(ResourceKey<?> element) {
      return json(element.identifier());
    }
  }
  
  public PathProvider createPathProvider(Target target, String kind) {
    return new PathProvider(this, target, kind);
  }
  
  public PathProvider createRegistryElementsPathProvider(ResourceKey<? extends Registry<?>> registryKey) {
    return createPathProvider(Target.DATA_PACK, Registries.elementsDirPath(registryKey));
  }
  
  public PathProvider createRegistryTagsPathProvider(ResourceKey<? extends Registry<?>> registryKey) {
    return createPathProvider(Target.DATA_PACK, Registries.tagsDirPath(registryKey));
  }
  
  public PathProvider createRegistryComponentPathProvider(ResourceKey<? extends Registry<?>> registryKey) {
    return createPathProvider(Target.REPORTS, Registries.componentsDirPath(registryKey));
  }
}
