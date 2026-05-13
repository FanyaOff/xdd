package net.minecraft.server.packs.repository;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.world.level.validation.DirectoryValidator;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;

public abstract class BuiltInPackSource implements RepositorySource {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final String VANILLA_ID = "vanilla";
  
  public static final String TESTS_ID = "tests";
  
  public static final KnownPack CORE_PACK_INFO = KnownPack.vanilla("core");
  
  private final PackType packType;
  
  private final VanillaPackResources vanillaPack;
  
  private final Identifier packDir;
  
  private final DirectoryValidator validator;
  
  public BuiltInPackSource(PackType packType, VanillaPackResources vanillaPack, Identifier packDir, DirectoryValidator validator) {
    this.packType = packType;
    this.vanillaPack = vanillaPack;
    this.packDir = packDir;
    this.validator = validator;
  }
  
  public void loadPacks(Consumer<Pack> result) {
    Pack vanilla = createVanillaPack(this.vanillaPack);
    if (vanilla != null)
      result.accept(vanilla); 
    listBundledPacks(result);
  }
  
  public VanillaPackResources getVanillaPack() {
    return this.vanillaPack;
  }
  
  private void listBundledPacks(Consumer<Pack> packConsumer) {
    Map<String, Function<String, Pack>> discoveredPacks = new HashMap<>();
    Objects.requireNonNull(discoveredPacks);
    populatePackList(discoveredPacks::put);
    discoveredPacks.forEach((id, packSupplier) -> {
          Pack pack = packSupplier.apply(id);
          if (pack != null)
            packConsumer.accept(pack); 
        });
  }
  
  protected void populatePackList(BiConsumer<String, Function<String, Pack>> discoveredPacks) {
    this.vanillaPack.listRawPaths(this.packType, this.packDir, path -> discoverPacksInPath(path, discoveredPacks));
  }
  
  protected void discoverPacksInPath(Path targetDir, BiConsumer<String, Function<String, Pack>> discoveredPacks) {
    if (targetDir != null && Files.isDirectory(targetDir))
      try {
        FolderRepositorySource.discoverPacks(targetDir, this.validator, (path, resources) -> 
            discoveredPacks.accept(pathToId(path), id -> createBuiltinPack(id, resources, getPackTitle(id))));
      } catch (IOException e) {
        LOGGER.warn("Failed to discover packs in {}", targetDir, e);
      }  
  }
  
  private static String pathToId(Path path) {
    return StringUtils.removeEnd(path.getFileName().toString(), ".zip");
  }
  
  protected static Pack.ResourcesSupplier fixedResources(final PackResources instance) {
    return new Pack.ResourcesSupplier() {
        public PackResources openPrimary(PackLocationInfo location) {
          return instance;
        }
        
        public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
          return instance;
        }
      };
  }
  
  protected abstract Pack createVanillaPack(PackResources paramPackResources);
  
  protected abstract Component getPackTitle(String paramString);
  
  protected abstract Pack createBuiltinPack(String paramString, Pack.ResourcesSupplier paramResourcesSupplier, Component paramComponent);
}
