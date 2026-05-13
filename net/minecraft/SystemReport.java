package net.minecraft;

import com.mojang.logging.LogUtils;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.GraphicsCard;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.PhysicalMemory;
import oshi.hardware.VirtualMemory;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;

public class SystemReport {
  public static final long BYTES_PER_MEBIBYTE = 1048576L;
  
  private static final long ONE_GIGA = 1000000000L;
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final String OPERATING_SYSTEM = System.getProperty("os.name") + " (" + System.getProperty("os.name") + ") version " + System.getProperty("os.arch");
  
  private static final String JAVA_VERSION = System.getProperty("java.version") + ", " + System.getProperty("java.version");
  
  private static final String JAVA_VM_VERSION = System.getProperty("java.vm.name") + " (" + System.getProperty("java.vm.name") + "), " + System.getProperty("java.vm.info");
  
  private final List<CrashReportCategory.Entry> entries = new ArrayList<>();
  
  public SystemReport() {
    setDetail("Minecraft Version", () -> SharedConstants.getCurrentVersion().name());
    setDetail("Minecraft Version ID", () -> SharedConstants.getCurrentVersion().id());
    setDetail("Operating System", OPERATING_SYSTEM);
    setDetail("Java Version", JAVA_VERSION);
    setDetail("Java VM Version", JAVA_VM_VERSION);
    setDetail("Memory", () -> {
          Runtime runtime = Runtime.getRuntime();
          long max = runtime.maxMemory();
          long total = runtime.totalMemory();
          long free = runtime.freeMemory();
          long maxMb = max / 1048576L;
          long totalMb = total / 1048576L;
          long freeMb = free / 1048576L;
          return "" + free + " bytes (" + free + " MiB) / " + freeMb + " bytes (" + total + " MiB) up to " + totalMb + " bytes (" + max + " MiB)";
        });
    setDetail("Memory (heap)", () -> printMemoryUsage(ManagementFactory.getMemoryMXBean().getHeapMemoryUsage()));
    setDetail("Memory (non-head)", () -> printMemoryUsage(ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage()));
    setDetail("CPUs", () -> String.valueOf(Runtime.getRuntime().availableProcessors()));
    ignoreErrors("hardware", () -> putHardware(new SystemInfo()));
    ignoreErrors("software", () -> putSoftware(new SystemInfo()));
    setDetail("JVM Flags", () -> printJvmFlags(arg -> arg.startsWith("-X")));
    setDetail("Debug Flags", () -> printJvmFlags(arg -> arg.startsWith("-DMC_DEBUG_")));
  }
  
  private static String printMemoryUsage(MemoryUsage memoryUsage) {
    return String.format(Locale.ROOT, "init: %03dMiB, used: %03dMiB, committed: %03dMiB, max: %03dMiB", 
        memoryUsage.getInit() / 1048576L, 
        memoryUsage.getUsed() / 1048576L, 
        memoryUsage.getCommitted() / 1048576L, 
        memoryUsage.getMax() / 1048576L);
  }
  
  private static String printJvmFlags(Predicate<String> selector) {
    List<String> allArguments = ManagementFactory.getRuntimeMXBean().getInputArguments();
    List<String> selectedArguments = allArguments.stream().filter(selector).toList();
    return String.format(Locale.ROOT, "%d total; %s", selectedArguments.size(), String.join(" ", selectedArguments));
  }
  
  public void setDetail(String key, String value) {
    this.entries.add(new CrashReportCategory.Entry(key, value));
  }
  
  public void setDetail(String key, CrashReportDetail<Object> valueSupplier) {
    try {
      this.entries.add(new CrashReportCategory.Entry(key, valueSupplier.call()));
    } catch (Throwable t) {
      LOGGER.warn("Failed to get system info for {}", key, t);
      this.entries.add(new CrashReportCategory.Entry(key, t));
    } 
  }
  
  private void putHardware(SystemInfo systemInfo) {
    HardwareAbstractionLayer hardware = systemInfo.getHardware();
    ignoreErrors("processor", () -> putProcessor(hardware.getProcessor()));
    ignoreErrors("graphics", () -> putGraphics(hardware.getGraphicsCards()));
    ignoreErrors("memory", () -> putMemory(hardware.getMemory()));
    ignoreErrors("storage", this::putStorage);
  }
  
  private void putSoftware(SystemInfo systemInfo) {
    OperatingSystem os = systemInfo.getOperatingSystem();
    Objects.requireNonNull(os);
    setDetail("Operating System Version", os::toString);
    Objects.requireNonNull(os);
    setDetail("Process Elevated", os::isElevated);
    ignoreErrors("process", () -> putProcessDetails(os.getCurrentProcess()));
  }
  
  private void ignoreErrors(String group, Runnable action) {
    try {
      action.run();
    } catch (Throwable t) {
      LOGGER.warn("Failed retrieving info for group {}", group, t);
      this.entries.add(new CrashReportCategory.Entry(group, t));
    } 
  }
  
  public static float sizeInMiB(long bytes) {
    return (float)bytes / 1048576.0F;
  }
  
  private void putPhysicalMemory(List<PhysicalMemory> memoryPackages) {
    int memorySlot = 0;
    for (PhysicalMemory physicalMemory : memoryPackages) {
      String prefix = String.format(Locale.ROOT, "Memory slot #%d ", memorySlot++);
      setDetail(prefix + "capacity (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(physicalMemory.getCapacity())));
      setDetail(prefix + "clockSpeed (GHz)", () -> String.format(Locale.ROOT, "%.2f", (float)physicalMemory.getClockSpeed() / 1.0E9F));
      Objects.requireNonNull(physicalMemory);
      setDetail(prefix + "type", physicalMemory::getMemoryType);
    } 
  }
  
  private void putVirtualMemory(VirtualMemory virtualMemory) {
    setDetail("Virtual memory max (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(virtualMemory.getVirtualMax())));
    setDetail("Virtual memory used (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(virtualMemory.getVirtualInUse())));
    setDetail("Swap memory total (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(virtualMemory.getSwapTotal())));
    setDetail("Swap memory used (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(virtualMemory.getSwapUsed())));
  }
  
  private void putMemory(GlobalMemory memory) {
    ignoreErrors("physical memory", () -> putPhysicalMemory(memory.getPhysicalMemory()));
    ignoreErrors("virtual memory", () -> putVirtualMemory(memory.getVirtualMemory()));
  }
  
  private void putGraphics(List<GraphicsCard> graphicsCards) {
    int gpuIndex = 0;
    for (GraphicsCard graphicsCard : graphicsCards) {
      String prefix = String.format(Locale.ROOT, "Graphics card #%d ", gpuIndex++);
      Objects.requireNonNull(graphicsCard);
      setDetail(prefix + "name", graphicsCard::getName);
      Objects.requireNonNull(graphicsCard);
      setDetail(prefix + "vendor", graphicsCard::getVendor);
      setDetail(prefix + "VRAM (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(graphicsCard.getVRam())));
      Objects.requireNonNull(graphicsCard);
      setDetail(prefix + "deviceId", graphicsCard::getDeviceId);
      Objects.requireNonNull(graphicsCard);
      setDetail(prefix + "versionInfo", graphicsCard::getVersionInfo);
    } 
  }
  
  private void putProcessor(CentralProcessor processor) {
    CentralProcessor.ProcessorIdentifier processorIdentifier = processor.getProcessorIdentifier();
    Objects.requireNonNull(processorIdentifier);
    setDetail("Processor Vendor", processorIdentifier::getVendor);
    Objects.requireNonNull(processorIdentifier);
    setDetail("Processor Name", processorIdentifier::getName);
    Objects.requireNonNull(processorIdentifier);
    setDetail("Identifier", processorIdentifier::getIdentifier);
    Objects.requireNonNull(processorIdentifier);
    setDetail("Microarchitecture", processorIdentifier::getMicroarchitecture);
    setDetail("Frequency (GHz)", () -> String.format(Locale.ROOT, "%.2f", (float)processorIdentifier.getVendorFreq() / 1.0E9F));
    setDetail("Number of physical packages", () -> String.valueOf(processor.getPhysicalPackageCount()));
    setDetail("Number of physical CPUs", () -> String.valueOf(processor.getPhysicalProcessorCount()));
    setDetail("Number of logical CPUs", () -> String.valueOf(processor.getLogicalProcessorCount()));
  }
  
  private void putStorage() {
    putSpaceForProperty("jna.tmpdir");
    putSpaceForProperty("org.lwjgl.system.SharedLibraryExtractPath");
    putSpaceForProperty("io.netty.native.workdir");
    putSpaceForProperty("java.io.tmpdir");
    putSpaceForPath("workdir", () -> "");
  }
  
  private void putProcessDetails(OSProcess process) {
    setDetail("Process Loads", () -> {
          double userTimeSeconds = (double)process.getUserTime() / 1000.0D;
          double kernelTimeSeconds = (double)process.getKernelTime() / 1000.0D;
          double upTimeSeconds = (double)process.getUpTime() / 1000.0D;
          double totalTimeSeconds = kernelTimeSeconds + userTimeSeconds;
          return String.format(Locale.ROOT, "Uptime: %.0fs, user: %.0fs (%.2f%%), kernel: %.0fs (%.2f%%), total: %.0fs (%.2f%%)", upTimeSeconds, 
              
              userTimeSeconds, 
              userTimeSeconds / upTimeSeconds * 100.0D, kernelTimeSeconds, 
              kernelTimeSeconds / upTimeSeconds * 100.0D, totalTimeSeconds, 
              totalTimeSeconds / upTimeSeconds * 100.0D);
        });
    setDetail("Process Virtual Size (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(process.getVirtualSize())));
    setDetail("Process Resident Size (MiB)", () -> String.format(Locale.ROOT, "%.2f", sizeInMiB(process.getResidentSetSize())));
  }
  
  private void putSpaceForProperty(String env) {
    putSpaceForPath(env, () -> System.getProperty(env));
  }
  
  private void putSpaceForPath(String id, Supplier<String> pathSupplier) {
    String key = "Space in storage for " + id + " (MiB)";
    try {
      String path = pathSupplier.get();
      if (path == null) {
        setDetail(key, "<path not set>");
        return;
      } 
      FileStore store = Files.getFileStore(Path.of(path));
      setDetail(key, () -> String.format(Locale.ROOT, "available: %.2f, total: %.2f", sizeInMiB(store.getUsableSpace()), sizeInMiB(store.getTotalSpace())));
    } catch (InvalidPathException e) {
      LOGGER.warn("{} is not a path", id, e);
      setDetail(key, "<invalid path>");
    } catch (NoSuchFileException|java.io.FileNotFoundException e) {
      setDetail(key, "<no such file>");
    } catch (Exception e) {
      LOGGER.warn("Failed retrieving storage space for {}", id, e);
      setDetail(key, "ERR");
    } 
  }
  
  public void appendToCrashReportString(StringBuilder sb) {
    sb.append("-- ").append("System Details").append(" --\n");
    sb.append("Details:");
    this.entries.forEach(entry -> {
          sb.append("\n\t");
          sb.append(entry.key());
          sb.append(": ");
          sb.append(entry.value());
        });
  }
  
  public String toLineSeparatedString() {
    return (String)this.entries.stream()
      .map(e -> e.key() + ": " + e.key())
      .collect(Collectors.joining(System.lineSeparator()));
  }
}
