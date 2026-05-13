package net.minecraft.util;

import com.google.common.base.Ticker;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Iterators;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.escape.Escaper;
import com.google.common.escape.Escapers;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;
import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.util.Pair;
import com.mojang.jtracy.TracyClient;
import com.mojang.jtracy.Zone;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceImmutableList;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import net.minecraft.CharPredicate;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.ReportedException;
import net.minecraft.SharedConstants;
import net.minecraft.SuppressForbidden;
import net.minecraft.TracingExecutor;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.block.state.properties.Property;
import org.slf4j.Logger;

public class Util {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int DEFAULT_MAX_THREADS = 255;
  
  private static final int DEFAULT_SAFE_FILE_OPERATION_RETRIES = 10;
  
  private static final String MAX_THREADS_SYSTEM_PROPERTY = "max.bg.threads";
  
  private static final TracingExecutor BACKGROUND_EXECUTOR = makeExecutor("Main");
  
  private static final TracingExecutor IO_POOL = makeIoExecutor("IO-Worker-", false);
  
  private static final TracingExecutor DOWNLOAD_POOL = makeIoExecutor("Download-", true);
  
  private static final DateTimeFormatter FILENAME_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss", Locale.ROOT);
  
  public static final int LINEAR_LOOKUP_THRESHOLD = 8;
  
  private static final Set<String> ALLOWED_UNTRUSTED_LINK_PROTOCOLS = Set.of("http", "https");
  
  public static final long NANOS_PER_MILLI = 1000000L;
  
  public static TimeSource.NanoTimeSource timeSource = System::nanoTime;
  
  public static final Ticker TICKER = new Ticker() {
      public long read() {
        return Util.timeSource.getAsLong();
      }
    };
  
  public static final UUID NIL_UUID = new UUID(0L, 0L);
  
  public static final FileSystemProvider ZIP_FILE_SYSTEM_PROVIDER = (FileSystemProvider)FileSystemProvider.installedProviders()
    .stream()
    .filter(p -> p.getScheme().equalsIgnoreCase("jar"))
    .findFirst()
    .orElseThrow(() -> new IllegalStateException("No jar file system provider found"));
  
  public static final Escaper CONTROL_CHARACTER_ESCAPER = Util.<Escapers.Builder>make(Escapers.builder(), escaper -> {
        HexFormat hexFormat = HexFormat.of().withUpperCase();
        for (char c = '\000'; c <= 'ÿ'; c = (char)(c + 1)) {
          if (Character.isISOControl(c)) {
            switch (c) {
              case '\007':
              
              case '\b':
              
              case '\t':
              
              case '\n':
              
              case '\013':
              
              case '\f':
              
              case '\r':
              
              default:
                break;
            } 
            String replacement = "\\x" + hexFormat.toHexDigits((long)c, 2);
            escaper.addEscape(c, replacement);
          } 
        } 
        escaper.addEscape('\\', "\\\\");
      }).build();
  
  private static Consumer<String> thePauser = msg -> {
    
    };
  
  public static <K, V> Collector<Map.Entry<? extends K, ? extends V>, ?, Map<K, V>> toMap() {
    return Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue);
  }
  
  public static <T> Collector<T, ?, List<T>> toMutableList() {
    return Collectors.toCollection(Lists::newArrayList);
  }
  
  public static <T extends Comparable<T>> String getPropertyName(Property<T> key, Object value) {
    return key.getName((T)value);
  }
  
  public static String makeDescriptionId(String prefix, Identifier location) {
    if (location == null)
      return prefix + ".unregistered_sadface"; 
    return prefix + "." + prefix + "." + location.getNamespace();
  }
  
  public static long getMillis() {
    return getNanos() / 1000000L;
  }
  
  public static long getNanos() {
    return timeSource.getAsLong();
  }
  
  public static long getEpochMillis() {
    return Instant.now().toEpochMilli();
  }
  
  public static String getFilenameFormattedDateTime() {
    return FILENAME_DATE_TIME_FORMATTER.format(ZonedDateTime.now());
  }
  
  private static TracingExecutor makeExecutor(final String name) {
    ExecutorService executor;
    int threads = maxAllowedExecutorThreads();
    if (threads <= 0) {
      ListeningExecutorService listeningExecutorService = MoreExecutors.newDirectExecutorService();
    } else {
      AtomicInteger workerCount = new AtomicInteger(1);
      executor = new ForkJoinPool(threads, pool -> {
            final String threadName = "Worker-" + name + "-" + workerCount.getAndIncrement();
            ForkJoinWorkerThread thread = new ForkJoinWorkerThread(pool) {
                protected void onStart() {
                  TracyClient.setThreadName(threadName, name.hashCode());
                  super.onStart();
                }
                
                protected void onTermination(Throwable exception) {
                  if (exception != null) {
                    Util.LOGGER.warn("{} died", getName(), exception);
                  } else {
                    Util.LOGGER.debug("{} shutdown", getName());
                  } 
                  super.onTermination(exception);
                }
              },  ;
            thread.setName(threadName);
            return thread;
          }, Util::onThreadException, true);
    } 
    return new TracingExecutor(executor);
  }
  
  public static int maxAllowedExecutorThreads() {
    return Mth.clamp(Runtime.getRuntime().availableProcessors() - 1, 1, getMaxThreads());
  }
  
  private static int getMaxThreads() {
    String maxThreadsString = System.getProperty("max.bg.threads");
    if (maxThreadsString != null)
      try {
        int maxThreads = Integer.parseInt(maxThreadsString);
        if (maxThreads >= 1 && maxThreads <= 255)
          return maxThreads; 
        LOGGER.error("Wrong {} property value '{}'. Should be an integer value between 1 and {}.", "max.bg.threads", maxThreadsString, 255);
      } catch (NumberFormatException e) {
        LOGGER.error("Could not parse {} property value '{}'. Should be an integer value between 1 and {}.", "max.bg.threads", maxThreadsString, 255);
      }  
    return 255;
  }
  
  public static TracingExecutor backgroundExecutor() {
    return BACKGROUND_EXECUTOR;
  }
  
  public static TracingExecutor ioPool() {
    return IO_POOL;
  }
  
  public static TracingExecutor nonCriticalIoPool() {
    return DOWNLOAD_POOL;
  }
  
  public static void shutdownExecutors() {
    BACKGROUND_EXECUTOR.shutdownAndAwait(3L, TimeUnit.SECONDS);
    IO_POOL.shutdownAndAwait(3L, TimeUnit.SECONDS);
  }
  
  private static TracingExecutor makeIoExecutor(String prefix, boolean daemon) {
    AtomicInteger workerCount = new AtomicInteger(1);
    return new TracingExecutor(Executors.newCachedThreadPool(runnable -> {
            String name = prefix + prefix;
            Thread thread = new Thread(runnable, name);
            TracyClient.setThreadName(name, prefix.hashCode());
            thread.setDaemon(daemon);
            thread.setUncaughtExceptionHandler(Util::onThreadException);
            return thread;
          }));
  }
  
  public static void throwAsRuntime(Throwable throwable) {
    RuntimeException runtimeException = (RuntimeException)throwable;
    throw (throwable instanceof RuntimeException) ? runtimeException : new RuntimeException(throwable);
  }
  
  private static void onThreadException(Thread thread, Throwable throwable) {
    CrashReport report;
    pauseInIde(throwable);
    if (throwable instanceof java.util.concurrent.CompletionException)
      throwable = throwable.getCause(); 
    LOGGER.error("Caught exception in thread {}", thread, throwable);
    if (throwable instanceof ReportedException) {
      ReportedException reportedException = (ReportedException)throwable;
      report = reportedException.getReport();
    } else {
      report = CrashReport.forThrowable(throwable, "Exception on worker thread");
    } 
    CrashReportCategory threadInfo = report.addCategory("ThreadInfo");
    threadInfo.setDetail("Name", thread.getName());
    BlockableEventLoop.relayDelayCrash(report);
  }
  
  public static Type<?> fetchChoiceType(DSL.TypeReference reference, String name) {
    if (!SharedConstants.CHECK_DATA_FIXER_SCHEMA)
      return null; 
    return doFetchChoiceType(reference, name);
  }
  
  private static Type<?> doFetchChoiceType(DSL.TypeReference reference, String name) {
    Type<?> dataType = null;
    try {
      dataType = DataFixers.getDataFixer().getSchema(DataFixUtils.makeKey(SharedConstants.getCurrentVersion().dataVersion().version())).getChoiceType(reference, name);
    } catch (IllegalArgumentException e) {
      LOGGER.error("No data fixer registered for {}", name);
      if (SharedConstants.IS_RUNNING_IN_IDE)
        throw e; 
    } 
    return dataType;
  }
  
  public static void runNamed(Runnable runnable, String name) {
    if (SharedConstants.IS_RUNNING_IN_IDE) {
      Thread thread = Thread.currentThread();
      String oldName = thread.getName();
      thread.setName(name);
      try (Zone ignored = TracyClient.beginZone(name, SharedConstants.IS_RUNNING_IN_IDE)) {
        runnable.run();
      } finally {
        thread.setName(oldName);
      } 
    } else {
      try (Zone ignored = TracyClient.beginZone(name, SharedConstants.IS_RUNNING_IN_IDE)) {
        runnable.run();
      } 
    } 
  }
  
  public static <T> String getRegisteredName(Registry<T> registry, T entry) {
    Identifier key = registry.getKey(entry);
    if (key == null)
      return "[unregistered]"; 
    return key.toString();
  }
  
  public static <T> Predicate<T> allOf() {
    return context -> true;
  }
  
  public static <T> Predicate<T> allOf(Predicate<? super T> condition) {
    return (Predicate<T>)condition;
  }
  
  public static <T> Predicate<T> allOf(Predicate<? super T> condition1, Predicate<? super T> condition2) {
    return context -> (condition1.test(context) && condition2.test(context));
  }
  
  public static <T> Predicate<T> allOf(Predicate<? super T> condition1, Predicate<? super T> condition2, Predicate<? super T> condition3) {
    return context -> (condition1.test(context) && condition2.test(context) && condition3.test(context));
  }
  
  public static <T> Predicate<T> allOf(Predicate<? super T> condition1, Predicate<? super T> condition2, Predicate<? super T> condition3, Predicate<? super T> condition4) {
    return context -> (condition1.test(context) && condition2.test(context) && condition3.test(context) && condition4.test(context));
  }
  
  public static <T> Predicate<T> allOf(Predicate<? super T> condition1, Predicate<? super T> condition2, Predicate<? super T> condition3, Predicate<? super T> condition4, Predicate<? super T> condition5) {
    return context -> (condition1.test(context) && condition2.test(context) && condition3.test(context) && condition4.test(context) && condition5.test(context));
  }
  
  @SafeVarargs
  public static <T> Predicate<T> allOf(Predicate<? super T>... conditions) {
    return context -> {
        for (Predicate<? super T> entry : conditions) {
          if (!entry.test(context))
            return false; 
        } 
        return true;
      };
  }
  
  public static <T> Predicate<T> allOf(List<? extends Predicate<? super T>> conditions) {
    Predicate<? super T>[] conditionsCopy;
    switch (conditions.size()) {
      case 0:
      
      case 1:
      
      case 2:
      
      case 3:
      
      case 4:
      
      case 5:
      
      default:
        conditionsCopy = (Predicate<? super T>[])conditions.toArray(x$0 -> new Predicate[x$0]);
    } 
    return allOf(conditionsCopy);
  }
  
  public static <T> Predicate<T> anyOf() {
    return context -> false;
  }
  
  public static <T> Predicate<T> anyOf(Predicate<? super T> condition1) {
    return (Predicate<T>)condition1;
  }
  
  public static <T> Predicate<T> anyOf(Predicate<? super T> condition1, Predicate<? super T> condition2) {
    return context -> (condition1.test(context) || condition2.test(context));
  }
  
  public static <T> Predicate<T> anyOf(Predicate<? super T> condition1, Predicate<? super T> condition2, Predicate<? super T> condition3) {
    return context -> (condition1.test(context) || condition2.test(context) || condition3.test(context));
  }
  
  public static <T> Predicate<T> anyOf(Predicate<? super T> condition1, Predicate<? super T> condition2, Predicate<? super T> condition3, Predicate<? super T> condition4) {
    return context -> (condition1.test(context) || condition2.test(context) || condition3.test(context) || condition4.test(context));
  }
  
  public static <T> Predicate<T> anyOf(Predicate<? super T> condition1, Predicate<? super T> condition2, Predicate<? super T> condition3, Predicate<? super T> condition4, Predicate<? super T> condition5) {
    return context -> (condition1.test(context) || condition2.test(context) || condition3.test(context) || condition4.test(context) || condition5.test(context));
  }
  
  @SafeVarargs
  public static <T> Predicate<T> anyOf(Predicate<? super T>... conditions) {
    return context -> {
        for (Predicate<? super T> entry : conditions) {
          if (entry.test(context))
            return true; 
        } 
        return false;
      };
  }
  
  public static <T> Predicate<T> anyOf(List<? extends Predicate<? super T>> conditions) {
    Predicate<? super T>[] conditionsCopy;
    switch (conditions.size()) {
      case 0:
      
      case 1:
      
      case 2:
      
      case 3:
      
      case 4:
      
      case 5:
      
      default:
        conditionsCopy = (Predicate<? super T>[])conditions.toArray(x$0 -> new Predicate[x$0]);
    } 
    return anyOf(conditionsCopy);
  }
  
  public static <T> boolean isSymmetrical(int width, int height, List<T> ingredients) {
    if (width == 1)
      return true; 
    int centerX = width / 2;
    for (int y = 0; y < height; y++) {
      for (int leftX = 0; leftX < centerX; leftX++) {
        int rightX = width - 1 - leftX;
        T left = ingredients.get(leftX + y * width);
        T right = ingredients.get(rightX + y * width);
        if (!left.equals(right))
          return false; 
      } 
    } 
    return true;
  }
  
  public static int growByHalf(int currentSize, int minimalNewSize) {
    return (int)Math.max(Math.min((long)currentSize + (long)(currentSize >> 1), 2147483639L), (long)minimalNewSize);
  }
  
  @SuppressForbidden(reason = "Intentional use of default locale for user-visible date")
  public static DateTimeFormatter localizedDateFormatter(FormatStyle formatStyle) {
    return DateTimeFormatter.ofLocalizedDateTime(formatStyle);
  }
  
  public static ThreadInfo[] dumpThreadInfo() {
    ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
    return threadMXBean.dumpAllThreads(threadMXBean.isObjectMonitorUsageSupported(), threadMXBean.isSynchronizerUsageSupported());
  }
  
  public enum OS {
    LINUX("linux"),
    SOLARIS("solaris"),
    WINDOWS("windows") {
      protected String[] getOpenUriArguments(URI uri) {
        return new String[] { "rundll32", "url.dll,FileProtocolHandler", uri.toString() };
      }
    },
    OSX("mac") {
      protected String[] getOpenUriArguments(URI uri) {
        return new String[] { "open", uri.toString() };
      }
    },
    UNKNOWN("unknown");
    
    private final String telemetryName;
    
    OS(String telemetryName) {
      this.telemetryName = telemetryName;
    }
    
    public void openUri(URI uri) {
      try {
        Process process = Runtime.getRuntime().exec(getOpenUriArguments(uri));
        process.getInputStream().close();
        process.getErrorStream().close();
        process.getOutputStream().close();
      } catch (IOException e) {
        Util.LOGGER.error("Couldn't open location '{}'", uri, e);
      } 
    }
    
    public void openFile(File file) {
      openUri(file.toURI());
    }
    
    public void openPath(Path path) {
      openUri(path.toUri());
    }
    
    protected String[] getOpenUriArguments(URI uri) {
      String string = uri.toString();
      if ("file".equals(uri.getScheme()))
        string = string.replace("file:", "file://"); 
      return new String[] { "xdg-open", string };
    }
    
    public void openUri(String uri) {
      try {
        openUri(new URI(uri));
      } catch (URISyntaxException|IllegalArgumentException e) {
        Util.LOGGER.error("Couldn't open uri '{}'", uri, e);
      } 
    }
    
    public String telemetryName() {
      return this.telemetryName;
    }
  }
  
  enum null {
    protected String[] getOpenUriArguments(URI uri) {
      return new String[] { "rundll32", "url.dll,FileProtocolHandler", uri.toString() };
    }
  }
  
  enum null {
    protected String[] getOpenUriArguments(URI uri) {
      return new String[] { "open", uri.toString() };
    }
  }
  
  public static OS getPlatform() {
    String osName = System.getProperty("os.name").toLowerCase(Locale.ROOT);
    if (osName.contains("win"))
      return OS.WINDOWS; 
    if (osName.contains("mac"))
      return OS.OSX; 
    if (osName.contains("solaris"))
      return OS.SOLARIS; 
    if (osName.contains("sunos"))
      return OS.SOLARIS; 
    if (osName.contains("linux"))
      return OS.LINUX; 
    if (osName.contains("unix"))
      return OS.LINUX; 
    return OS.UNKNOWN;
  }
  
  public static boolean isAarch64() {
    String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
    return arch.equals("aarch64");
  }
  
  public static URI parseAndValidateUntrustedUri(String uri) throws URISyntaxException {
    URI parsedUri = new URI(uri);
    String scheme = parsedUri.getScheme();
    if (scheme == null)
      throw new URISyntaxException(uri, "Missing protocol in URI: " + uri); 
    String protocol = scheme.toLowerCase(Locale.ROOT);
    if (!ALLOWED_UNTRUSTED_LINK_PROTOCOLS.contains(protocol))
      throw new URISyntaxException(uri, "Unsupported protocol in URI: " + uri); 
    return parsedUri;
  }
  
  public static <T> T findNextInIterable(Iterable<T> collection, T current) {
    Iterator<T> iterator = collection.iterator();
    T first = iterator.next();
    if (current != null) {
      T property = first;
      while (true) {
        if (property == current) {
          if (iterator.hasNext())
            return iterator.next(); 
          break;
        } 
        if (iterator.hasNext())
          property = iterator.next(); 
      } 
    } 
    return first;
  }
  
  public static <T> T findPreviousInIterable(Iterable<T> collection, T current) {
    Iterator<T> iterator = collection.iterator();
    T last = null;
    while (iterator.hasNext()) {
      T next = iterator.next();
      if (next == current) {
        if (last == null) {
          last = iterator.hasNext() ? (T)Iterators.getLast(iterator) : current;
          break;
        } 
        break;
      } 
      last = next;
    } 
    return last;
  }
  
  public static <T> T make(Supplier<T> factory) {
    return factory.get();
  }
  
  public static <T> T make(T t, Consumer<? super T> consumer) {
    consumer.accept(t);
    return t;
  }
  
  public static <K extends Enum<K>, V> Map<K, V> makeEnumMap(Class<K> keyType, Function<K, V> function) {
    EnumMap<K, V> map = new EnumMap<>(keyType);
    for (K key : keyType.getEnumConstants())
      map.put(key, function.apply(key)); 
    return map;
  }
  
  public static <K, V1, V2> Map<K, V2> mapValues(Map<K, V1> map, Function<? super V1, V2> valueMapper) {
    return (Map<K, V2>)map.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> valueMapper.apply(e.getValue())));
  }
  
  public static <K, V1, V2> Map<K, V2> mapValuesLazy(Map<K, V1> map, com.google.common.base.Function<V1, V2> valueMapper) {
    return Maps.transformValues(map, valueMapper);
  }
  
  public static <T extends Enum<T>> Set<T> allOfEnumExcept(T value) {
    return EnumSet.complementOf(EnumSet.of(value));
  }
  
  public static <V> CompletableFuture<List<V>> sequence(List<? extends CompletableFuture<V>> futures) {
    if (futures.isEmpty())
      return CompletableFuture.completedFuture(List.of()); 
    if (futures.size() == 1)
      return futures.getFirst().thenApply(ObjectLists::singleton); 
    CompletableFuture<Void> all = CompletableFuture.allOf(futures.<CompletableFuture>toArray(new CompletableFuture[0]));
    return all.thenApply(ignored -> futures.stream().map(CompletableFuture::join).toList());
  }
  
  public static <V> CompletableFuture<List<V>> sequenceFailFast(List<? extends CompletableFuture<? extends V>> futures) {
    CompletableFuture<List<V>> failureFuture = new CompletableFuture<>();
    Objects.requireNonNull(failureFuture);
    return Util.<V>fallibleSequence(futures, failureFuture::completeExceptionally)
      .applyToEither(failureFuture, (Function)Function.identity());
  }
  
  public static <V> CompletableFuture<List<V>> sequenceFailFastAndCancel(List<? extends CompletableFuture<? extends V>> futures) {
    CompletableFuture<List<V>> failureFuture = new CompletableFuture<>();
    return Util.<V>fallibleSequence(futures, exception -> {
          if (failureFuture.completeExceptionally(exception))
            for (CompletableFuture<? extends V> future : (Iterable<CompletableFuture<? extends V>>)futures)
              future.cancel(true);  
        }).applyToEither(failureFuture, (Function)Function.identity());
  }
  
  private static <V> CompletableFuture<List<V>> fallibleSequence(List<? extends CompletableFuture<? extends V>> futures, Consumer<Throwable> failureHandler) {
    ObjectArrayList<V> results = new ObjectArrayList();
    results.size(futures.size());
    CompletableFuture<?>[] decoratedFutures = new CompletableFuture[futures.size()];
    for (int i = 0; i < futures.size(); i++) {
      int index = i;
      decoratedFutures[i] = futures.get(i).whenComplete((result, exception) -> {
            if (exception != null) {
              failureHandler.accept(exception);
            } else {
              results.set(index, result);
            } 
          });
    } 
    return CompletableFuture.allOf(decoratedFutures).thenApply(nothing -> results);
  }
  
  public static <T> Optional<T> ifElse(Optional<T> input, Consumer<T> onTrue, Runnable onFalse) {
    if (input.isPresent()) {
      onTrue.accept(input.get());
    } else {
      onFalse.run();
    } 
    return input;
  }
  
  public static <T> Supplier<T> name(final Supplier<T> task, Supplier<String> nameGetter) {
    if (SharedConstants.DEBUG_NAMED_RUNNABLES) {
      final String name = nameGetter.get();
      return new Supplier<>() {
          public T get() {
            return task.get();
          }
          
          public String toString() {
            return name;
          }
        };
    } 
    return task;
  }
  
  public static Runnable name(final Runnable task, Supplier<String> nameGetter) {
    if (SharedConstants.DEBUG_NAMED_RUNNABLES) {
      final String name = nameGetter.get();
      return new Runnable() {
          public void run() {
            task.run();
          }
          
          public String toString() {
            return name;
          }
        };
    } 
    return task;
  }
  
  public static void logAndPauseIfInIde(String message) {
    LOGGER.error(message);
    if (SharedConstants.IS_RUNNING_IN_IDE)
      doPause(message); 
  }
  
  public static void logAndPauseIfInIde(String message, Throwable throwable) {
    LOGGER.error(message, throwable);
    if (SharedConstants.IS_RUNNING_IN_IDE)
      doPause(message); 
  }
  
  public static <T extends Throwable> T pauseInIde(T t) {
    if (SharedConstants.IS_RUNNING_IN_IDE) {
      LOGGER.error("Trying to throw a fatal exception, pausing in IDE", t);
      doPause(t.getMessage());
    } 
    return t;
  }
  
  public static void setPause(Consumer<String> pauseFunction) {
    thePauser = pauseFunction;
  }
  
  private static void doPause(String message) {
    Instant preLog = Instant.now();
    LOGGER.warn("Did you remember to set a breakpoint here?");
    boolean dontBotherWithPause = (Duration.between(preLog, Instant.now()).toMillis() > 500L);
    if (!dontBotherWithPause)
      thePauser.accept(message); 
  }
  
  public static String describeError(Throwable err) {
    if (err.getCause() != null)
      return describeError(err.getCause()); 
    if (err.getMessage() != null)
      return err.getMessage(); 
    return err.toString();
  }
  
  public static <T> T getRandom(T[] array, RandomSource random) {
    return array[random.nextInt(array.length)];
  }
  
  public static int getRandom(int[] array, RandomSource random) {
    return array[random.nextInt(array.length)];
  }
  
  public static <T> T getRandom(List<T> list, RandomSource random) {
    return list.get(random.nextInt(list.size()));
  }
  
  public static <T> Optional<T> getRandomSafe(List<T> list, RandomSource random) {
    if (list.isEmpty())
      return Optional.empty(); 
    return Optional.of(getRandom(list, random));
  }
  
  private static BooleanSupplier createRenamer(final Path from, final Path to, final CopyOption... options) {
    return new BooleanSupplier() {
        public boolean getAsBoolean() {
          try {
            Files.move(from, to, options);
            return true;
          } catch (IOException e) {
            Util.LOGGER.error("Failed to rename", (Throwable)e);
            return false;
          } 
        }
        
        public String toString() {
          return "rename " + String.valueOf(from) + " to " + String.valueOf(to);
        }
      };
  }
  
  private static BooleanSupplier createDeleter(final Path target) {
    return new BooleanSupplier() {
        public boolean getAsBoolean() {
          try {
            Files.deleteIfExists(target);
            return true;
          } catch (IOException e) {
            Util.LOGGER.warn("Failed to delete", (Throwable)e);
            return false;
          } 
        }
        
        public String toString() {
          return "delete old " + String.valueOf(target);
        }
      };
  }
  
  private static BooleanSupplier createFileDeletedCheck(final Path target) {
    return new BooleanSupplier() {
        public boolean getAsBoolean() {
          return !Files.exists(target);
        }
        
        public String toString() {
          return "verify that " + String.valueOf(target) + " is deleted";
        }
      };
  }
  
  private static BooleanSupplier createFileCreatedCheck(final Path target) {
    return new BooleanSupplier() {
        public boolean getAsBoolean() {
          return Files.isRegularFile(target);
        }
        
        public String toString() {
          return "verify that " + String.valueOf(target) + " is present";
        }
      };
  }
  
  private static boolean executeInSequence(BooleanSupplier... operations) {
    for (BooleanSupplier operation : operations) {
      if (!operation.getAsBoolean()) {
        LOGGER.warn("Failed to execute {}", operation);
        return false;
      } 
    } 
    return true;
  }
  
  private static boolean runWithRetries(int numberOfRetries, String description, BooleanSupplier... operations) {
    for (int retry = 0; retry < numberOfRetries; retry++) {
      if (executeInSequence(operations))
        return true; 
      LOGGER.error("Failed to {}, retrying {}/{}", description, retry, numberOfRetries);
    } 
    LOGGER.error("Failed to {}, aborting, progress might be lost", description);
    return false;
  }
  
  public static boolean safeMoveFile(Path fromPath, Path toPath, CopyOption... options) {
    return runWithRetries(10, "move from  " + String.valueOf(fromPath) + " to " + String.valueOf(toPath), new BooleanSupplier[] { createRenamer(fromPath, toPath, options), 
          createFileCreatedCheck(toPath) });
  }
  
  public static void safeReplaceFile(Path targetPath, Path newPath, Path backupPath) {
    safeReplaceOrMoveFile(targetPath, newPath, backupPath, false);
  }
  
  public static boolean safeReplaceOrMoveFile(Path targetPath, Path newPath, Path backupPath, boolean noRollback) {
    if (Files.exists(targetPath) && 
      !runWithRetries(10, "create backup " + String.valueOf(backupPath), new BooleanSupplier[] { createDeleter(backupPath), 
          createRenamer(targetPath, backupPath, new CopyOption[0]), 
          createFileCreatedCheck(backupPath) }))
      return false; 
    if (!runWithRetries(10, "remove old " + String.valueOf(targetPath), new BooleanSupplier[] { createDeleter(targetPath), 
          createFileDeletedCheck(targetPath) }))
      return false; 
    if (!runWithRetries(10, "replace " + String.valueOf(targetPath) + " with " + String.valueOf(newPath), new BooleanSupplier[] { createRenamer(newPath, targetPath, new CopyOption[0]), 
          createFileCreatedCheck(targetPath) }) && !noRollback) {
      runWithRetries(10, "restore " + String.valueOf(targetPath) + " from " + String.valueOf(backupPath), new BooleanSupplier[] { createRenamer(backupPath, targetPath, new CopyOption[0]), 
            createFileCreatedCheck(targetPath) });
      return false;
    } 
    return true;
  }
  
  public static int offsetByCodepoints(String input, int pos, int offset) {
    int length = input.length();
    if (offset >= 0) {
      for (int i = 0; pos < length && i < offset; i++) {
        if (Character.isHighSurrogate(input.charAt(pos++)) && pos < length && 
          Character.isLowSurrogate(input.charAt(pos)))
          pos++; 
      } 
    } else {
      for (int i = offset; pos > 0 && i < 0; i++) {
        if (Character.isLowSurrogate(input.charAt(--pos)) && pos > 0 && 
          Character.isHighSurrogate(input.charAt(pos - 1)))
          pos--; 
      } 
    } 
    return pos;
  }
  
  public static Consumer<String> prefix(String prefix, Consumer<String> consumer) {
    return s -> consumer.accept(prefix + prefix);
  }
  
  public static DataResult<int[]> fixedSize(IntStream stream, int size) {
    int[] ints = stream.limit((long)(size + 1)).toArray();
    if (ints.length != size) {
      Supplier<String> message = () -> "Input is not a list of " + size + " ints";
      if (ints.length >= size)
        return DataResult.error(message, Arrays.copyOf(ints, size)); 
      return DataResult.error(message);
    } 
    return DataResult.success(ints);
  }
  
  public static DataResult<long[]> fixedSize(LongStream stream, int size) {
    long[] longs = stream.limit((long)(size + 1)).toArray();
    if (longs.length != size) {
      Supplier<String> message = () -> "Input is not a list of " + size + " longs";
      if (longs.length >= size)
        return DataResult.error(message, Arrays.copyOf(longs, size)); 
      return DataResult.error(message);
    } 
    return DataResult.success(longs);
  }
  
  public static <T> DataResult<List<T>> fixedSize(List<T> list, int size) {
    if (list.size() != size) {
      Supplier<String> message = () -> "Input is not a list of " + size + " elements";
      if (list.size() >= size)
        return DataResult.error(message, list.subList(0, size)); 
      return DataResult.error(message);
    } 
    return DataResult.success(list);
  }
  
  public static void startTimerHackThread() {
    Thread timerThread = new Thread("Timer hack thread") {
        public void run() {
          try {
            while (true)
              Thread.sleep(Integer.MAX_VALUE); 
          } catch (InterruptedException e) {
            Util.LOGGER.warn("Timer hack thread interrupted, that really should not happen");
            return;
          } 
        }
      };
    timerThread.setDaemon(true);
    timerThread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(LOGGER));
    timerThread.start();
  }
  
  public static void copyBetweenDirs(Path sourceDir, Path targetDir, Path sourcePath) throws IOException {
    Path relative = sourceDir.relativize(sourcePath);
    Path target = targetDir.resolve(relative);
    Files.copy(sourcePath, target);
  }
  
  public static String sanitizeName(String value, CharPredicate isAllowedChar) {
    return (String)value.toLowerCase(Locale.ROOT).chars().mapToObj(c -> isAllowedChar.test((char)c) ? Character.toString((char)c) : "_").collect(Collectors.joining());
  }
  
  public static <K, V> SingleKeyCache<K, V> singleKeyCache(Function<K, V> computeValueFunction) {
    return new SingleKeyCache<>(computeValueFunction);
  }
  
  public static <T, R> Function<T, R> memoize(final Function<T, R> function) {
    return new Function<>() {
        ;
        private final Map<T, R> cache;
        
        {
          this.cache = new ConcurrentHashMap<>();
        }
        
        public R apply(T arg) {
          return this.cache.computeIfAbsent(arg, function);
        }
        
        public String toString() {
          return "memoize/1[function=" + String.valueOf(function) + ", size=" + this.cache.size() + "]";
        }
      };
  }
  
  public static <T, U, R> BiFunction<T, U, R> memoize(final BiFunction<T, U, R> function) {
    return new BiFunction<>() {
        private final Map<Pair<T, U>, R> cache;
        
        {
          this.cache = new ConcurrentHashMap<>();
        }
        
        public R apply(T a, U b) {
          return this.cache.computeIfAbsent(Pair.of(a, b), args -> function.apply(args.getFirst(), args.getSecond()));
        }
        
        public String toString() {
          return "memoize/2[function=" + String.valueOf(function) + ", size=" + this.cache.size() + "]";
        }
      };
  }
  
  public static <T> List<T> toShuffledList(Stream<T> stream, RandomSource random) {
    ObjectArrayList<T> result = stream.collect(ObjectArrayList.toList());
    shuffle((List<T>)result, random);
    return (List<T>)result;
  }
  
  public static IntArrayList toShuffledList(IntStream stream, RandomSource random) {
    IntArrayList result = IntArrayList.wrap(stream.toArray());
    int size = result.size();
    for (int i = size; i > 1; i--) {
      int swapTo = random.nextInt(i);
      result.set(i - 1, result.set(swapTo, result.getInt(i - 1)));
    } 
    return result;
  }
  
  public static <T> List<T> shuffledCopy(T[] array, RandomSource random) {
    ObjectArrayList<T> copy = new ObjectArrayList(array);
    shuffle((List<T>)copy, random);
    return (List<T>)copy;
  }
  
  public static <T> List<T> shuffledCopy(ObjectArrayList<T> list, RandomSource random) {
    ObjectArrayList<T> copy = new ObjectArrayList((ObjectList)list);
    shuffle((List<T>)copy, random);
    return (List<T>)copy;
  }
  
  public static <T> void shuffle(List<T> list, RandomSource random) {
    int size = list.size();
    for (int i = size; i > 1; i--) {
      int swapTo = random.nextInt(i);
      list.set(i - 1, list.set(swapTo, list.get(i - 1)));
    } 
  }
  
  public static <T> CompletableFuture<T> blockUntilDone(Function<Executor, CompletableFuture<T>> task) {
    return Util.<CompletableFuture<T>>blockUntilDone(task, CompletableFuture::isDone);
  }
  
  public static <T> T blockUntilDone(Function<Executor, T> task, Predicate<T> completionCheck) {
    BlockingQueue<Runnable> tasks = new LinkedBlockingQueue<>();
    Objects.requireNonNull(tasks);
    T result = task.apply(tasks::add);
    while (!completionCheck.test(result)) {
      try {
        Runnable runnable = tasks.poll(100L, TimeUnit.MILLISECONDS);
        if (runnable != null)
          runnable.run(); 
      } catch (InterruptedException e) {
        LOGGER.warn("Interrupted wait");
        break;
      } 
    } 
    int remainingSize = tasks.size();
    if (remainingSize > 0)
      LOGGER.warn("Tasks left in queue: {}", Integer.valueOf(remainingSize)); 
    return result;
  }
  
  public static <T> ToIntFunction<T> createIndexLookup(List<T> values) {
    int size = values.size();
    if (size < 8) {
      Objects.requireNonNull(values);
      return values::indexOf;
    } 
    Object2IntOpenHashMap object2IntOpenHashMap = new Object2IntOpenHashMap(size);
    object2IntOpenHashMap.defaultReturnValue(-1);
    for (int i = 0; i < size; i++)
      object2IntOpenHashMap.put(values.get(i), i); 
    return (ToIntFunction<T>)object2IntOpenHashMap;
  }
  
  public static <T> ToIntFunction<T> createIndexIdentityLookup(List<T> values) {
    int size = values.size();
    if (size < 8) {
      ReferenceImmutableList referenceImmutableList = new ReferenceImmutableList(values);
      Objects.requireNonNull(referenceImmutableList);
      return referenceImmutableList::indexOf;
    } 
    Reference2IntOpenHashMap reference2IntOpenHashMap = new Reference2IntOpenHashMap(size);
    reference2IntOpenHashMap.defaultReturnValue(-1);
    for (int i = 0; i < size; i++)
      reference2IntOpenHashMap.put(values.get(i), i); 
    return (ToIntFunction<T>)reference2IntOpenHashMap;
  }
  
  public static <A, B> Typed<B> writeAndReadTypedOrThrow(Typed<A> typed, Type<B> newType, UnaryOperator<Dynamic<?>> function) {
    Dynamic<?> dynamic = (Dynamic)typed.write().getOrThrow();
    return readTypedOrThrow(newType, function.apply(dynamic), true);
  }
  
  public static <T> Typed<T> readTypedOrThrow(Type<T> type, Dynamic<?> dynamic) {
    return readTypedOrThrow(type, dynamic, false);
  }
  
  public static <T> Typed<T> readTypedOrThrow(Type<T> type, Dynamic<?> dynamic, boolean acceptPartial) {
    DataResult<Typed<T>> result = type.readTyped(dynamic).map(Pair::getFirst);
    try {
      if (acceptPartial)
        return (Typed<T>)result.getPartialOrThrow(IllegalStateException::new); 
      return (Typed<T>)result.getOrThrow(IllegalStateException::new);
    } catch (IllegalStateException e) {
      CrashReport report = CrashReport.forThrowable(e, "Reading type");
      CrashReportCategory category = report.addCategory("Info");
      category.setDetail("Data", dynamic);
      category.setDetail("Type", type);
      throw new ReportedException(report);
    } 
  }
  
  public static <T> List<T> copyAndAdd(List<T> list, T element) {
    return (List<T>)ImmutableList.builderWithExpectedSize(list.size() + 1)
      .addAll(list)
      .add(element)
      .build();
  }
  
  public static <T> List<T> copyAndAdd(List<T> list, T... elements) {
    return (List<T>)ImmutableList.builderWithExpectedSize(list.size() + elements.length)
      .addAll(list)
      .add(elements)
      .build();
  }
  
  public static <T> List<T> copyAndAdd(T element, List<T> list) {
    return (List<T>)ImmutableList.builderWithExpectedSize(list.size() + 1)
      .add(element)
      .addAll(list)
      .build();
  }
  
  public static <T> List<T> join(List<T> first, List<T> second) {
    ImmutableList.Builder<T> builder = ImmutableList.builderWithExpectedSize(first.size() + second.size());
    builder.addAll(first);
    builder.addAll(second);
    return (List<T>)builder.build();
  }
  
  public static <T> List<T> join(List<T>... lists) {
    int size = 0;
    for (List<T> list : lists)
      size += list.size(); 
    ImmutableList.Builder<T> builder = ImmutableList.builderWithExpectedSize(size);
    for (List<T> list : lists)
      builder.addAll(list); 
    return (List<T>)builder.build();
  }
  
  public static <K, V> Map<K, V> copyAndPut(Map<K, V> map, K key, V value) {
    return (Map<K, V>)ImmutableMap.builderWithExpectedSize(map.size() + 1)
      .putAll(map)
      .put(key, value)
      .buildKeepingLast();
  }
}
