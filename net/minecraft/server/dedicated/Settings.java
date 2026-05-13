package net.minecraft.server.dedicated;

import com.google.common.base.MoreObjects;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.RegistryAccess;
import org.slf4j.Logger;

public abstract class Settings<T extends Settings<T>> {
  public class MutableValue<V> implements Supplier<V> {
    private final String key;
    
    private final V value;
    
    private final Function<V, String> serializer;
    
    private MutableValue(String key, V value, Function<V, String> serializer) {
      this.key = key;
      this.value = value;
      this.serializer = serializer;
    }
    
    public V get() {
      return this.value;
    }
    
    public T update(RegistryAccess registryAccess, V value) {
      Properties properties = Settings.this.cloneProperties();
      properties.put(this.key, this.serializer.apply(value));
      return Settings.this.reload(registryAccess, properties);
    }
  }
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  protected final Properties properties;
  
  public Settings(Properties properties) {
    this.properties = properties;
  }
  
  public static Properties loadFromFile(Path file) {
    try (InputStream is = Files.newInputStream(file)) {
      CharsetDecoder reportingUtf8Decoder = StandardCharsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT);
      Properties properties = new Properties();
      properties.load(new InputStreamReader(is, reportingUtf8Decoder));
      return properties;
    } catch (CharacterCodingException e) {
      LOGGER.info("Failed to load properties as UTF-8 from file {}, trying ISO_8859_1", file);
      try (Reader reader = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
        Properties properties = new Properties();
        properties.load(reader);
        return properties;
      } 
    } catch (IOException e) {
      LOGGER.error("Failed to load properties from file: {}", file, e);
      return new Properties();
    } 
  }
  
  public void store(Path output) {
    try (Writer os = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
      this.properties.store(os, "Minecraft server properties");
    } catch (IOException e) {
      LOGGER.error("Failed to store properties to file: {}", output);
    } 
  }
  
  private static <V extends Number> Function<String, V> wrapNumberDeserializer(Function<String, V> inner) {
    return s -> {
        try {
          return inner.apply(s);
        } catch (NumberFormatException e) {
          return null;
        } 
      };
  }
  
  protected static <V> Function<String, V> dispatchNumberOrString(IntFunction<V> intDeserializer, Function<String, V> stringDeserializer) {
    return s -> {
        try {
          return intDeserializer.apply(Integer.parseInt(s));
        } catch (NumberFormatException e) {
          return stringDeserializer.apply(s);
        } 
      };
  }
  
  private String getStringRaw(String key) {
    return (String)this.properties.get(key);
  }
  
  protected <V> V getLegacy(String key, Function<String, V> deserializer) {
    String value = getStringRaw(key);
    if (value == null)
      return null; 
    this.properties.remove(key);
    return deserializer.apply(value);
  }
  
  protected <V> V get(String key, Function<String, V> deserializer, Function<V, String> serializer, V defaultValue) {
    String value = getStringRaw(key);
    V result = (V)MoreObjects.firstNonNull((value != null) ? deserializer.apply(value) : null, defaultValue);
    this.properties.put(key, serializer.apply(result));
    return result;
  }
  
  protected <V> MutableValue<V> getMutable(String key, Function<String, V> deserializer, Function<V, String> serializer, V defaultValue) {
    String value = getStringRaw(key);
    V result = (V)MoreObjects.firstNonNull((value != null) ? deserializer.apply(value) : null, defaultValue);
    this.properties.put(key, serializer.apply(result));
    return new MutableValue<>(key, result, serializer);
  }
  
  protected <V> V get(String key, Function<String, V> deserializer, UnaryOperator<V> validator, Function<V, String> serializer, V defaultValue) {
    return get(key, s -> {
          V result = deserializer.apply(s);
          return (result != null) ? validator.apply(result) : null;
        }, serializer, defaultValue);
  }
  
  protected <V> V get(String key, Function<String, V> deserializer, V defaultValue) {
    return get(key, deserializer, Objects::toString, defaultValue);
  }
  
  protected <V> MutableValue<V> getMutable(String key, Function<String, V> deserializer, V defaultValue) {
    return getMutable(key, deserializer, Objects::toString, defaultValue);
  }
  
  protected String get(String key, String defaultValue) {
    return get(key, Function.identity(), Function.identity(), defaultValue);
  }
  
  protected String getLegacyString(String key) {
    return (String)getLegacy(key, Function.identity());
  }
  
  protected int get(String key, int defaultValue) {
    return (Integer)get(key, (Function)wrapNumberDeserializer(Integer::parseInt), Integer.valueOf(defaultValue));
  }
  
  protected MutableValue<Integer> getMutable(String key, int defaultValue) {
    return getMutable(key, wrapNumberDeserializer(Integer::parseInt), Integer.valueOf(defaultValue));
  }
  
  protected MutableValue<String> getMutable(String key, String defaultValue) {
    return getMutable(key, String::new, defaultValue);
  }
  
  protected int get(String key, UnaryOperator<Integer> validator, int defaultValue) {
    return (Integer)get(key, (Function)wrapNumberDeserializer(Integer::parseInt), validator, Objects::toString, Integer.valueOf(defaultValue));
  }
  
  protected long get(String key, long defaultValue) {
    return (Long)get(key, (Function)wrapNumberDeserializer(Long::parseLong), Long.valueOf(defaultValue));
  }
  
  protected boolean get(String key, boolean defaultValue) {
    return get(key, Boolean::valueOf, Boolean.valueOf(defaultValue));
  }
  
  protected MutableValue<Boolean> getMutable(String key, boolean defaultValue) {
    return getMutable(key, Boolean::valueOf, Boolean.valueOf(defaultValue));
  }
  
  protected Boolean getLegacyBoolean(String key) {
    return getLegacy(key, Boolean::valueOf);
  }
  
  protected Properties cloneProperties() {
    Properties result = new Properties();
    result.putAll(this.properties);
    return result;
  }
  
  protected abstract T reload(RegistryAccess paramRegistryAccess, Properties paramProperties);
}
