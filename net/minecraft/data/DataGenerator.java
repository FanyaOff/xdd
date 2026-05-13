package net.minecraft.data;

import com.google.common.base.Stopwatch;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import net.minecraft.WorldVersion;
import net.minecraft.server.Bootstrap;
import org.slf4j.Logger;

public abstract class DataGenerator {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  protected final PackOutput vanillaPackOutput;
  
  protected final Set<String> allProviderIds = new HashSet<>();
  
  protected final Map<String, DataProvider> providersToRun = new LinkedHashMap<>();
  
  static {
    Bootstrap.bootStrap();
  }
  
  public DataGenerator(Path output) {
    this.vanillaPackOutput = new PackOutput(output);
  }
  
  public PackGenerator getVanillaPack(boolean toRun) {
    return new PackGenerator(toRun, "vanilla", this.vanillaPackOutput);
  }
  
  public PackGenerator getBuiltinDatapack(boolean toRun, String packId) {
    Path packOutputDir = this.vanillaPackOutput.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("minecraft").resolve("datapacks").resolve(packId);
    return new PackGenerator(toRun, packId, new PackOutput(packOutputDir));
  }
  
  public abstract void run() throws IOException;
  
  public static class Cached extends DataGenerator {
    private final Path rootOutputFolder;
    
    private final WorldVersion version;
    
    private final boolean alwaysGenerate;
    
    public Cached(Path output, WorldVersion version, boolean alwaysGenerate) {
      super(output);
      this.rootOutputFolder = output;
      this.alwaysGenerate = alwaysGenerate;
      this.version = version;
    }
    
    public void run() throws IOException {
      HashCache cache = new HashCache(this.rootOutputFolder, this.allProviderIds, this.version);
      Stopwatch totalTime = Stopwatch.createStarted();
      Stopwatch stopwatch = Stopwatch.createUnstarted();
      this.providersToRun.forEach((providerId, provider) -> {
            if (!this.alwaysGenerate && !cache.shouldRunInThisVersion(providerId)) {
              DataGenerator.LOGGER.debug("Generator {} already run for version {}", providerId, this.version.name());
              return;
            } 
            DataGenerator.LOGGER.info("Starting provider: {}", providerId);
            stopwatch.start();
            Objects.requireNonNull(provider);
            cache.applyUpdate(cache.generateUpdate(providerId, provider::run).join());
            stopwatch.stop();
            DataGenerator.LOGGER.info("{} finished after {} ms", providerId, Long.valueOf(stopwatch.elapsed(TimeUnit.MILLISECONDS)));
            stopwatch.reset();
          });
      DataGenerator.LOGGER.info("All providers took: {} ms", Long.valueOf(totalTime.elapsed(TimeUnit.MILLISECONDS)));
      cache.purgeStaleAndWrite();
    }
  }
  
  public static class Uncached extends DataGenerator {
    public Uncached(Path output) {
      super(output);
    }
    
    public void run() throws IOException {
      Stopwatch totalTime = Stopwatch.createStarted();
      Stopwatch stopwatch = Stopwatch.createUnstarted();
      this.providersToRun.forEach((providerId, provider) -> {
            DataGenerator.LOGGER.info("Starting uncached provider: {}", providerId);
            stopwatch.start();
            provider.run(CachedOutput.NO_CACHE).join();
            stopwatch.stop();
            DataGenerator.LOGGER.info("{} finished after {} ms", providerId, Long.valueOf(stopwatch.elapsed(TimeUnit.MILLISECONDS)));
            stopwatch.reset();
          });
      DataGenerator.LOGGER.info("All providers took: {} ms", Long.valueOf(totalTime.elapsed(TimeUnit.MILLISECONDS)));
    }
  }
  
  public class PackGenerator {
    private final boolean toRun;
    
    private final String providerPrefix;
    
    private final PackOutput output;
    
    private PackGenerator(boolean toRun, String providerPrefix, PackOutput output) {
      this.toRun = toRun;
      this.providerPrefix = providerPrefix;
      this.output = output;
    }
    
    public <T extends DataProvider> T addProvider(DataProvider.Factory<T> factory) {
      T provider = factory.create(this.output);
      String providerId = this.providerPrefix + "/" + this.providerPrefix;
      if (!DataGenerator.this.allProviderIds.add(providerId))
        throw new IllegalStateException("Duplicate provider: " + providerId); 
      if (this.toRun)
        DataGenerator.this.providersToRun.put(providerId, provider); 
      return provider;
    }
  }
}
